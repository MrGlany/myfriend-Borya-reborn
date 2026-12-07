package net.donila.friend.build;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Один заказ на постройку: что, где, откуда брать ресурсы и на каком шаге. */
public final class Проект {
    private final Чертёж.Вид вид;
    private final BlockPos место;
    private final BlockPos сундук;
    private final UUID хозяин;
    private String dimension;
    private int шаг;
    private boolean готов;

    public Проект(Чертёж.Вид вид, BlockPos место, BlockPos сундук, UUID хозяин) {
        this.вид = вид;
        this.место = место.toImmutable();
        this.сундук = сундук == null ? null : сундук.toImmutable();
        this.хозяин = хозяин;
    }

    public Проект(Чертёж.Вид вид, BlockPos место, BlockPos сундук, UUID хозяин, String dimension) {
        this(вид, место, сундук, хозяин);
        this.dimension = dimension;
    }

    /** Legacy orders bind once to the dimension of their loaded companion. */
    public void bindDimension(String current) {
        if (dimension == null) dimension = current;
    }

    public boolean inDimension(String current) {
        return dimension != null && dimension.equals(current);
    }

    public Чертёж.Вид вид() {
        return this.вид;
    }

    public BlockPos место() {
        return this.место;
    }

    public BlockPos сундук() {
        return this.сундук;
    }

    public UUID хозяин() {
        return this.хозяин;
    }

    public int шаг() {
        return this.шаг;
    }

    public void шаг(int n) {
        this.шаг = Math.max(0, Math.min(n, Чертёж.of(вид).элементы().size()));
    }

    public boolean готов() {
        return this.готов;
    }

    public void готов(boolean да) {
        this.готов = да;
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("вид", this.вид.name());
        nbt.putInt("x", this.место.getX());
        nbt.putInt("y", this.место.getY());
        nbt.putInt("z", this.место.getZ());
        if (this.сундук != null) {
            nbt.putInt("sx", this.сундук.getX());
            nbt.putInt("sy", this.сундук.getY());
            nbt.putInt("sz", this.сундук.getZ());
        }
        if (this.хозяин != null) {
            nbt.putString("хозяин", this.хозяин.toString());
        }
        if (dimension != null) nbt.putString("dimension", dimension);
        nbt.putInt("шаг", this.шаг);
        nbt.putBoolean("готов", this.готов);
        return nbt;
    }

    public static Проект readNbt(NbtCompound nbt) {
        Чертёж.Вид вид;
        try {
            вид = Чертёж.Вид.valueOf(nbt.getString("вид"));
        }
        catch (RuntimeException fault) {
            return null;
        }
        if (!coordinates(nbt, "x", "y", "z")) return null;
        BlockPos место = new BlockPos(nbt.getInt("x"), nbt.getInt("y"), nbt.getInt("z"));
        BlockPos сундук = coordinates(nbt, "sx", "sy", "sz")
                ? new BlockPos(nbt.getInt("sx"), nbt.getInt("sy"), nbt.getInt("sz")) : null;
        UUID хозяин = null;
        if (nbt.contains("хозяин")) {
            try {
                хозяин = UUID.fromString(nbt.getString("хозяин"));
            }
            catch (IllegalArgumentException fault) {
                хозяин = null;
            }
        }
        if (хозяин == null) return null;
        String dimension = null;
        if (nbt.contains("dimension")) {
            if (!nbt.contains("dimension", NbtElement.STRING_TYPE)
                    || Identifier.tryParse(nbt.getString("dimension")) == null) return null;
            dimension = nbt.getString("dimension");
        }
        Проект проект = new Проект(вид, место, сундук, хозяин, dimension);
        проект.шаг(Math.min(nbt.getInt("шаг"), Чертёж.of(вид).элементы().size()));
        проект.готов(nbt.getBoolean("готов"));
        return проект;
    }

    private static boolean coordinates(NbtCompound nbt, String x, String y, String z) {
        return nbt.contains(x, NbtElement.INT_TYPE) && nbt.contains(y, NbtElement.INT_TYPE)
                && nbt.contains(z, NbtElement.INT_TYPE);
    }
}
