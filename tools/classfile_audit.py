"""Read class metadata and resolve dynamic linkage without loading or executing classes."""
from io import BytesIO
from struct import unpack


class ClassFile:
    def __init__(self, data):
        self.stream = BytesIO(data)
        self.pool = [None]
        if self.read(4) != b'\xca\xfe\xba\xbe':
            raise ValueError('Not a JVM class file')
        self.read(4)  # minor, major version
        count = self.u2()
        while len(self.pool) < count:
            tag = self.u1()
            if tag == 1:
                raw = self.read(self.u2()).replace(b'\xc0\x80', b'\0')
                value = raw.decode('utf-8', 'surrogatepass')
                value = value.encode('utf-16-le', 'surrogatepass').decode('utf-16-le', 'surrogatepass')
            elif tag in (3, 4, 5, 6):
                value = self.read(8 if tag in (5, 6) else 4).hex()
            elif tag in (7, 8, 16, 19, 20):
                value = self.u2()
            elif tag in (9, 10, 11, 12, 17, 18):
                value = (self.u2(), self.u2())
            elif tag == 15:
                value = (self.u1(), self.u2())
            else:
                raise ValueError(f'Unsupported constant pool tag {tag}')
            self.pool.append((tag, value))
            if tag in (5, 6):
                self.pool.append(None)
        flags, owner, parent = self.u2(), self.u2(), self.u2()
        interfaces = [self.u2() for _ in range(self.u2())]
        self.name = self.resolve(owner)[1][1].replace('/', '.')
        self.shape = (flags, self.resolve(parent) if parent else None,
                      tuple(self.resolve(i) for i in interfaces))
        self.fields = self.members()
        self.methods = self.members()
        attributes = self.attributes()
        self.bootstrap = []
        if 'BootstrapMethods' in attributes:
            data = BytesIO(attributes['BootstrapMethods'])
            previous = self.stream
            self.stream = data
            try:
                for _ in range(self.u2()):
                    method = self.u2()
                    args = tuple(self.u2() for _ in range(self.u2()))
                    self.bootstrap.append((method, args))
                if data.read(1):
                    raise ValueError('Trailing bootstrap data')
            finally:
                self.stream = previous
        self.shape += (self.attribute_constant(attributes, 'Signature'),)
        if self.stream.read(1):
            raise ValueError('Trailing class data')

    def read(self, size):
        value = self.stream.read(size)
        if len(value) != size:
            raise ValueError('Truncated class file')
        return value

    def u1(self):
        return self.read(1)[0]

    def u2(self):
        return unpack('>H', self.read(2))[0]

    def u4(self):
        return unpack('>I', self.read(4))[0]

    def utf(self, index):
        tag, value = self.pool[index]
        if tag != 1:
            raise ValueError('Expected UTF8 entry')
        return value

    def attributes(self):
        result = {}
        for _ in range(self.u2()):
            name = self.utf(self.u2())
            result[name] = self.read(self.u4())
        return result

    def attribute_constant(self, attrs, name):
        return self.resolve(unpack('>H', attrs[name])[0]) if name in attrs else None

    def members(self):
        result = {}
        for _ in range(self.u2()):
            flags, name, descriptor = self.u2(), self.utf(self.u2()), self.utf(self.u2())
            attrs = self.attributes()
            member = (name, descriptor)
            if member in result:
                raise ValueError(f'Duplicate member {member}')
            result[member] = (flags, self.attribute_constant(attrs, 'ConstantValue'),
                              self.attribute_constant(attrs, 'Signature'))
        return result

    def resolve(self, index, active=frozenset()):
        if index in active:
            raise ValueError('Cyclic dynamic constant linkage')
        tag, value = self.pool[index]
        nested = active | {index}
        def ref(i):
            return self.resolve(i, nested)
        if tag in (7, 8, 16, 19, 20):
            value = ref(value)
        elif tag in (9, 10, 11, 12):
            value = tuple(ref(i) for i in value)
        elif tag == 15:
            value = (value[0], ref(value[1]))
        elif tag in (17, 18):
            ordinal, name_type = value
            method, args = self.bootstrap[ordinal]
            value = (ref(name_type), ref(method), tuple(ref(i) for i in args))
        return (tag, value)

    def dynamic(self, index):
        entry = self.pool[index]
        return self.resolve(index) if entry and entry[0] in (17, 18) else None
