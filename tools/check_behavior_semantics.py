#!/usr/bin/env python3
"""Read-only bytecode inventory for AI-05. A matching listing is not a semantic proof."""
from collections import Counter
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile
from classfile_audit import ClassFile

from test_build_archive import find_archive

ROOT = Path(__file__).resolve().parents[1]
BASE = "e973c728c6c68c127592a8e7f00216921b02bc0f"
PACKAGE = "net/donila/friend/"
SUBSYSTEMS = {"task", "meter", "perception", "mind", "home", "food", "diary",
              "note", "place", "skills", "wood", "talk", "face", "entity",
              "move", "drop", "box", "item", "build", "nodes", "mixin", "net", "okno", "wheel"}
ROOT_CLASSES = {"McFriend.class"}
REPORT = ROOT / "reports/behavior-semantics.md"


def classes(jar):
    with zipfile.ZipFile(jar) as archive:
        return {name[:-6].replace("/", ".") for name in archive.namelist()
                if name.startswith(PACKAGE) and name.endswith(".class")
                and (name[len(PACKAGE):].split("/")[0] in SUBSYSTEMS
                     or name[len(PACKAGE):].split("$")[0] + ".class" in ROOT_CLASSES
                     or name[len(PACKAGE):] in ROOT_CLASSES)}


def metadata(jar, names):
    with zipfile.ZipFile(jar) as archive:
        result = {name: ClassFile(archive.read(name.replace(".", "/") + ".class"))
                  for name in sorted(names)}
    if any(name != item.name for name, item in result.items()):
        raise ValueError("Class path and internal name disagree")
    return result


def disassemble(jar, names, meta=None):
    """Match methods by binary owner, name and JVM descriptor, including overloads."""
    meta = metadata(jar, names) if meta is None else meta
    result = {}
    seen = set()
    for start in range(0, len(names), 32):
        batch = names[start:start + 32]
        output = subprocess.check_output(
            ["javap", "-J-Dfile.encoding=UTF-8", "-p", "-c", "-s",
             "-classpath", str(jar), *batch], encoding="utf-8")
        owner = header = descriptor = None
        body = []

        def flush():
            if header and descriptor and ("(" in header or header == "static {};"):
                if header == "static {};":
                    method = "<clinit>"
                else:
                    method = header.split("(", 1)[0].split()[-1]
                    if method == owner:
                        method = "<init>"
                key = (owner, method, descriptor)
                if key in result:
                    raise ValueError(f"Duplicate method: {key}")
                result[key] = (header, meta[owner].methods[(method, descriptor)], tuple(body))

        for line in output.splitlines():
            if line.endswith(" {") and not line.startswith(" "):
                flush()
                match = re.search(r"\b(?:class|interface|enum)\s+([^\s<{]+)", line)
                if not match:
                    raise ValueError(f"Unrecognized class declaration: {line}")
                owner = match.group(1)
                seen.add(owner)
                header = descriptor = None
                body = []
            elif line == "}" or re.match(r"^  \S", line):
                flush()
                header = None if line == "}" else line.strip()
                descriptor = None
                body = []
            elif header and line.strip().startswith("descriptor:"):
                descriptor = line.strip().split(":", 1)[1].strip()
            elif header and descriptor and line.strip():
                # Remove numeric constant-pool indexes only from instruction operands;
                # retain comments, literal contents, offsets and exception handlers.
                before, sep, after = line.strip().partition("//")
                if re.match(r"^\d+:", before):
                    operand = re.match(r"^\d+:\s*(?:invokedynamic|ldc(?:_w|2_w)?)\s+#(\d+)", before)
                    if operand:
                        linkage = meta[owner].dynamic(int(operand.group(1)))
                        if linkage is not None:
                            sep, after = "//", repr(linkage)
                    before = re.sub(r"#\d+", "#", before)
                body.append(before.rstrip() + (sep + after if sep else ""))
        flush()
    if seen != set(names):
        raise ValueError(f"javap class coverage mismatch: missing={set(names)-seen}, extra={seen-set(names)}")
    expected = {(owner, name, desc) for owner, info in meta.items() for name, desc in info.methods}
    if result.keys() != expected:
        raise ValueError(f"javap method coverage mismatch: missing={expected-result.keys()}, extra={result.keys()-expected}")
    return result


def compare(a, b):
    for key in sorted(a.keys() | b.keys()):
        if key not in b:
            status = "REMOVED"
        elif key not in a:
            status = "ADDED"
        elif a[key] != b[key]:
            status = "CHANGED"
        else:
            status = "MATCH"
        yield key, status


def package(owner):
    return owner.removeprefix("net.donila.friend.").split(".")[0].split("$")[0]


def inventory(a, b):
    counts = Counter()
    groups = {}
    rows = []
    for key, status in compare(a, b):
        counts[status] += 1
        groups.setdefault(package(key[0]), Counter())[status] += 1
        rows.append((key, status))
    return counts, groups, rows


def main():
    with tempfile.TemporaryDirectory(prefix="mcfriend-audit-") as tmp:
        old = Path(tmp) / "original.jar"
        old.write_bytes(subprocess.check_output(
            ["git", "show", f"{BASE}:original-mcfriend-1.0.0.jar"], cwd=ROOT))
        new = find_archive(ROOT)
        old_classes, new_classes = classes(old), classes(new)
        old_meta, new_meta = metadata(old, old_classes), metadata(new, new_classes)
        a = disassemble(old, sorted(old_classes), old_meta)
        b = disassemble(new, sorted(new_classes), new_meta)

    counts, groups, methods = inventory(a, b)
    old_fields = {(owner, name, desc): value for owner, info in old_meta.items()
                  for (name, desc), value in info.fields.items()}
    new_fields = {(owner, name, desc): value for owner, info in new_meta.items()
                  for (name, desc), value in info.fields.items()}
    fields, field_groups, field_rows = inventory(old_fields, new_fields)
    classes_a = {(name, "class", ""): info.shape for name, info in old_meta.items()}
    classes_b = {(name, "class", ""): info.shape for name, info in new_meta.items()}
    shapes, _, shape_rows = inventory(classes_a, classes_b)
    summary = [
        f"Original classes: {len(old_classes)}; current classes: {len(new_classes)}",
        f"Original methods: {len(a)}; current methods: {len(b)}",
        *[f"Methods {name}: {count}" for name, count in sorted(counts.items())],
        f"Original fields: {len(old_fields)}; current fields: {len(new_fields)}",
        *[f"Fields {name}: {count}" for name, count in sorted(fields.items())],
        *[f"Class shapes {name}: {count}" for name, count in sorted(shapes.items())],
    ]
    statuses = ("ADDED", "CHANGED", "MATCH", "REMOVED")
    grouped = ["| Package | Methods added | changed | match | removed | Fields added | changed | match | removed |",
               "|---|---:|---:|---:|---:|---:|---:|---:|---:|"]
    for name in sorted(groups.keys() | field_groups.keys()):
        values = [str(g.get(name, {}).get(status, 0))
                  for g in (groups, field_groups) for status in statuses]
        grouped.append(f"| {name} | " + " | ".join(values) + " |")
    def table(rows):
        return ["| Binary class | Member | JVM descriptor | Comparison |",
                "|---|---|---|---|",
                *[f"| {key[0]} | {key[1]} | `{key[2]}` | {status} |"
                  for key, status in rows]]
    REPORT.parent.mkdir(parents=True, exist_ok=True)
    REPORT.write_text("\n".join([
        "# AI-05 compiled behavior inventory", "", f"Historical archive: {BASE}", "",
        *summary, "", "Scope: " + ", ".join(sorted(SUBSYSTEMS)) + ", McFriend", "",
        "Read-only classfile metadata and javap comparison; neither archive is executed.",
        "Dynamic linkage includes symbolic bootstrap method handles, arguments and call-site type.",
        "Fields include access flags, descriptor, signature and ConstantValue; class shape includes",
        "access flags, superclass, interfaces and generic signature. Method metadata includes flags.",
        "MATCH is a local listing comparison, not equivalence of behavior. It excludes transitive",
        "call effects, annotations, resource effects, state and Minecraft runtime interactions.",
        "CHANGED/REMOVED/ADDED are review candidates, not automatically defects.", "",
        "## Package summary", *grouped, "",
        "## Class shapes", *table(shape_rows), "",
        "## Fields", *table(field_rows), "",
        "## Methods (including constructors and static initialization)", *table(methods), ""
    ]), encoding="utf-8")
    print("\n".join(summary))
    print("\n".join(grouped))
    # Log compact, actionable review keys even for temporary runs (no artifacts).
    # Never print historical constants or method bodies, which may contain secrets.
    for category, rows in (("FIELD", field_rows), ("SHAPE", shape_rows)):
        for key, status in rows:
            if status == "CHANGED" or (category == "SHAPE" and status == "REMOVED"):
                print(f"AUDIT {category} {status} {' '.join(key)}")
    for key, status in methods:
        if status == "REMOVED":
            flags = a[key][1][0]
            print(f"AUDIT METHOD REMOVED {'synthetic' if flags & 0x1000 else 'declared'} {key[0]} {key[1]} {key[2]}")
    for key, status in field_rows:
        if status == "REMOVED":
            flags = old_fields[key][0]
            print(f"AUDIT FIELD REMOVED {'synthetic' if flags & 0x1000 else 'declared'} {' '.join(key)}")

    # Actionable group index; avoid printing method bodies and constants from history.
    for category, data in (("FIELD", (old_fields, new_fields)), ("SHAPE", (classes_a, classes_b))):
        for key, status in compare(*data):
            if status == "CHANGED":
                old_value, new_value = data[0][key], data[1][key]
                # Flags and signature/supertype changes only; ConstantValue may contain secrets.
                if category == "FIELD":
                    detail = (old_value[0], new_value[0], old_value[2] != new_value[2],
                              old_value[1] != new_value[1])
                else:
                    detail = (old_value[0], new_value[0], old_value[1] != new_value[1],
                              old_value[2] != new_value[2], old_value[3] != new_value[3])
                print(f"AUDIT DETAIL {category} {' '.join(key)} {detail}")
    changed_groups = {}
    for key, status in methods:
        if status not in ("CHANGED", "ADDED"):
            continue
        entry = b[key]
        synthetic = bool(entry[1][0] & 0x1000)
        group = changed_groups.setdefault((key[0], status), (set(), 0))
        if synthetic:
            changed_groups[(key[0], status)] = (group[0], group[1] + 1)
        else:
            group[0].add(key[1])
    for (owner, status), (names, synthetic) in sorted(changed_groups.items()):
        print(f"AUDIT GROUP {status} {owner} synthetic={synthetic} declared={','.join(sorted(names))}")
    print("AI-05 method/field/linkage inventory written; manual semantic review still required.")


if __name__ == "__main__":
    main()
