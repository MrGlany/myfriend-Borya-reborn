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
    private WoodPalette wood;
    private java.util.List<Чертёж.Элемент> adapted;
    private boolean legacyFarm,legacyTrade;

    public WoodPalette wood() { return wood==null?WoodPalette.OAK:wood; }
    public boolean woodSelected() { return wood!=null; }
    public boolean selectWood(WoodPalette choice) {
        if(choice==null)return false;
        if(wood!=null)return wood==choice;
        wood=choice;adapted=null;return true;
    }
    public java.util.List<Чертёж.Элемент> elements() {
        if(adapted==null)adapted=wood().elements(legacyFarm?Чертёж.legacyFarm():legacyTrade?Чертёж.legacyTrade():Чертёж.of(вид));
        return adapted;
    }
    private boolean готов;
    private int repairAttempts;
    private int routeFailures;
    private int unavailableAttempts;
    private boolean storageAuthorized;
    private UUID storageIdentity;
    private BlockPos storageOther;
    private UUID storageOtherIdentity;
    private static final int MAX_ATTEMPTS = 4;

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
        int next = Math.max(0, Math.min(n, elements().size()));
        if (next != шаг) { routeFailures = 0; unavailableAttempts = 0; }
        this.шаг = next;
    }

    /** Bind the authorized material container once; never silently accept a replacement. */
    boolean authorizeStorage(net.minecraft.server.world.ServerWorld world) {
        storageAuthorized = true;
        if (bindStorage(world)) return true;
        storageAuthorized = false;
        return false;
    }

    public boolean bindStorage(net.minecraft.server.world.ServerWorld world) {
        if (!storageAuthorized || сундук == null || !inDimension(world.getRegistryKey().getValue().toString())
                || net.donila.friend.box.Box.authorizedAt(world, сундук, хозяин) == null) return false;
        var marks = net.donila.friend.home.Placed.of(world);
        BlockPos other = net.donila.friend.box.Box.otherHalf(world, сундук);
        if (storageIdentity == null) {
            storageIdentity = marks.trackIdentity(сундук);
            storageOther = other;
            storageOtherIdentity = other == null ? null : marks.trackIdentity(other);
        }
        return marks.matchesIdentity(сундук, storageIdentity)
                && java.util.Objects.equals(storageOther, other)
                && (other == null || marks.matchesIdentity(other, storageOtherIdentity));
    }

    public net.minecraft.inventory.Inventory storage(net.minecraft.server.world.ServerWorld world) {
        return bindStorage(world) ? net.donila.friend.box.Box.authorizedAt(world, сундук, хозяин) : null;
    }

    /** Missing materials in an intact storage are not a failure; unavailable storage/site is. */
    public boolean retryUnavailable() {
        if (unavailableAttempts >= 12) return false;
        return ++unavailableAttempts < 12;
    }

    public boolean hasAuthorizedStorage() { return storageAuthorized; }

    public boolean tryRepair() {
        if (repairAttempts >= MAX_ATTEMPTS) return false;
        repairAttempts++;
        return true;
    }

    public boolean retryRoute() {
        if (routeFailures >= MAX_ATTEMPTS) return false;
        routeFailures++;
        return routeFailures < MAX_ATTEMPTS;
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
        if(wood!=null)nbt.putString("wood",wood.name());
        nbt.putInt("blueprintOrder", legacyFarm?3:legacyTrade?4:Чертёж.ORDER_VERSION);
        nbt.putBoolean("готов", this.готов);
        nbt.putInt("repairAttempts", repairAttempts);
        nbt.putInt("routeFailures", routeFailures);
        nbt.putInt("unavailableAttempts", unavailableAttempts);
        nbt.putBoolean("storageAuthorized", storageAuthorized);
        if (storageIdentity != null) nbt.putUuid("storageIdentity", storageIdentity);
        if (storageOther != null && storageOtherIdentity != null) {
            nbt.putLong("storageOther", storageOther.asLong());
            nbt.putUuid("storageOtherIdentity", storageOtherIdentity);
        }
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
        if(nbt.contains("wood",NbtElement.STRING_TYPE)) {
            try { проект.selectWood(WoodPalette.valueOf(nbt.getString("wood"))); }
            catch(IllegalArgumentException invalid) { проект.selectWood(WoodPalette.OAK); }
        } else if(nbt.getInt("шаг")>0) проект.selectWood(WoodPalette.OAK);
        // A started old order keeps its original footprint and protected fence.
        int version=nbt.getInt("blueprintOrder");
        boolean started=nbt.getInt("шаг")>0||nbt.getBoolean("готов");
        проект.legacyFarm=вид==Чертёж.Вид.ФАРМА&&version<4&&started;
        проект.legacyTrade=вид==Чертёж.Вид.ТОРГ&&version<5&&started;
        проект.adapted=null;
        // v4 raised the farm fence; v5 raises the trade fence. Older cursors
        // before v3 are rescanned without changing the saved footprint.
        boolean sameOrder=version==Чертёж.ORDER_VERSION
                ||version==4&&(вид!=Чертёж.Вид.ТОРГ||проект.legacyTrade)
                ||version==3&&(вид!=Чертёж.Вид.ФАРМА||проект.legacyFarm)
                    &&(вид!=Чертёж.Вид.ТОРГ||проект.legacyTrade);
        проект.шаг(sameOrder?nbt.getInt("шаг"):0);
        проект.готов(nbt.getBoolean("готов"));
        проект.repairAttempts = Math.max(0, Math.min(MAX_ATTEMPTS, nbt.getInt("repairAttempts")));
        проект.routeFailures = Math.max(0, Math.min(MAX_ATTEMPTS, nbt.getInt("routeFailures")));
        проект.unavailableAttempts = Math.max(0, Math.min(12, nbt.getInt("unavailableAttempts")));
        проект.storageAuthorized = nbt.getBoolean("storageAuthorized") && nbt.containsUuid("storageIdentity");
        if (nbt.containsUuid("storageIdentity")) проект.storageIdentity = nbt.getUuid("storageIdentity");
        if (nbt.contains("storageOther", NbtElement.LONG_TYPE) && nbt.containsUuid("storageOtherIdentity")) {
            проект.storageOther = BlockPos.fromLong(nbt.getLong("storageOther"));
            проект.storageOtherIdentity = nbt.getUuid("storageOtherIdentity");
        }
        return проект;
    }

    private static boolean coordinates(NbtCompound nbt, String x, String y, String z) {
        return nbt.contains(x, NbtElement.INT_TYPE) && nbt.contains(y, NbtElement.INT_TYPE)
                && nbt.contains(z, NbtElement.INT_TYPE);
    }
}
