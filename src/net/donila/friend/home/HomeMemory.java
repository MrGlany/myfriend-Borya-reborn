/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Presence;
import net.donila.friend.home.Zones;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class HomeMemory {
    public static final int КАЖДЫЕ = 200;
    private static final int РАДИУС = 48;
    private static final int ВИДНО = 44;
    private static final double ИГРОК_ДАЛЬШЕ = 128.0;
    private static final double ТОТ_ЖЕ = 3.0;
    public static final String НАШЁЛ = "дом нашёл";
    public static final String ПЕРЕЕЗД = "дом переезд";
    public static final String СТУПЕНЬ = "дом ступень";
    private Дом дом;
    private Дом ждёт;
    private int тиков;
    private List<HomeGuess.Оценка> последние = List.of();
    private ServerPlayerEntity игрок;
    static final double ДРУГИЕ_ЗА = 0.5;
    static final int НОЧЕЙ_ПОДРЯД = 2;
    static final long НЕ_БЫЛ = 72000L;
    static final double БЫЛ_У = 16.0;
    private int ночей;
    private double другойX;
    private double другойZ;
    private long день = -1L;
    private boolean scanPhaseSet;
    private static final java.util.Map<net.minecraft.server.MinecraftServer, HomeScanBudget<HomeMemory>> SCAN_BUDGETS = new java.util.WeakHashMap<>();
    private static final int SCAN_MOVE_LIMIT = 24;
    private HomeGuess.Scan pendingScan;
    private UUID scanOwner;
    private BlockPos scanCenter;
    private ServerWorld scanWorld;

    public Дом дом() {
        return this.дом;
    }

    public void поставить(Дом дом) {
        clearScan();
        this.дом = дом;
        this.ждёт = null;
    }

    public void забыть() {
        clearScan();
        this.дом = null;
        this.ждёт = null;
        this.ночей = 0;
    }

    public List<HomeGuess.Оценка> последние() {
        return this.последние;
    }

    public ServerPlayerEntity игрок() {
        return this.игрок;
    }

    /** Home assessments and directed home remarks belong to the bound owner,
     * even if general social interactions with other players are enabled. */
    public static ServerPlayerEntity recipient(BoryaEntity who, double radius) {
        if (!(who.getWorld() instanceof ServerWorld world)) return null;
        ServerPlayerEntity closest = null;
        double best = radius * radius;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (!who.мой(player) || !player.isAlive() || player.isSpectator()) continue;
            double distance = who.squaredDistanceTo(player);
            if (distance <= best) { closest = player; best = distance; }
        }
        return closest;
    }

    public boolean tick(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld world)) return false;
        if (!scanPhaseSet) { this.тиков = Math.floorMod(who.getId(), 20); scanPhaseSet = true; }
        if (scanWorld != null) {
            if (world != scanWorld) { clearScan(); return false; }
            ServerPlayerEntity player = recipient(who, ИГРОК_ДАЛЬШЕ);
            if (player == null
                    || player.getServerWorld() != scanWorld || !player.getUuid().equals(scanOwner)
                    || player.getBlockPos().getSquaredDistance(scanCenter) > SCAN_MOVE_LIMIT * SCAN_MOVE_LIMIT) {
                clearScan();
                return false;
            }
            var server = world.getServer();
            if (!SCAN_BUDGETS.computeIfAbsent(server, ignored -> new HomeScanBudget<>()).allow(this, server.getTicks())) return false;
            if (pendingScan == null) { pendingScan = new HomeGuess.Scan(world, scanCenter, РАДИУС); return false; }
            if (!pendingScan.advance(world, player)) return false;
            List<HomeGuess.Оценка> result = pendingScan.result();
            clearScan();
            applyAssessment(who, player, result);
            return true;
        }
        if (++this.тиков < КАЖДЫЕ) return false;
        this.тиков = 0;
        ServerPlayerEntity player = recipient(who, ИГРОК_ДАЛЬШЕ);
        if (player != null) {
            scanOwner = player.getUuid();
            scanCenter = player.getBlockPos().toImmutable();
            scanWorld = world;
            return false;
        }
        this.игрок = null;
        this.последние = List.of();
        this.ждёт = null;
        return false;
    }

    public void releaseScan() { clearScan(); }

    /** Retain the known home, but discard observations tied to a previous owner. */
    public void invalidateObservation() {
        clearScan();
        this.игрок = null;
        this.последние = List.of();
        this.ждёт = null;
        this.ночей = 0;
        this.день = -1L;
    }

    private void clearScan() {
        if (scanWorld != null) {
            HomeScanBudget<HomeMemory> budget = SCAN_BUDGETS.get(scanWorld.getServer());
            if (budget != null) budget.release(this);
        }
        pendingScan = null;
        scanOwner = null;
        scanCenter = null;
        scanWorld = null;
    }

    public void проверить(BoryaEntity who, ServerPlayerEntity игрок) {
        if (игрок == null || !who.мой(игрок) || !игрок.isAlive() || игрок.isSpectator() || игрок.getWorld() != who.getWorld()) return;
        ServerWorld мир = игрок.getServerWorld();
        clearScan();
        applyAssessment(who, игрок, HomeGuess.оценить(мир, игрок.getBlockPos(), РАДИУС, игрок));
    }

    void applyAssessment(BoryaEntity who, ServerPlayerEntity игрок, List<HomeGuess.Оценка> рядом) {
        long сейчас = игрок.getServerWorld().getTime();
        this.последние = рядом;
        this.игрок = игрок;
        this.ночи(игрок, рядом);
        Дом предложено = this.предложить(игрок, рядом, сейчас);
        if (HomeMemory.одно(предложено, this.дом)) {
            this.дом = предложено;
            this.ждёт = null;
            return;
        }
        if (this.ждёт != null && HomeMemory.одно(предложено, this.ждёт)) {
            this.записать(who, this.дом, предложено, сейчас);
            if (this.дом != null && предложено != null && !this.дом.тамЖе(предложено)) {
                this.ночей = 0;
            }
            this.дом = предложено;
            this.ждёт = null;
            return;
        }
        this.ждёт = предложено;
    }

    private Дом предложить(ServerPlayerEntity игрок, List<HomeGuess.Оценка> рядом, long сейчас) {
        HomeGuess.Оценка лучший;
        BlockPos кровать;
        // A real respawn bed in a different plausible house, with the owner
        // physically there, outweighs the old house's accumulated score.
        // applyAssessment still requires two consecutive matching assessments.
        if(this.дом!=null && игрок.getSpawnPointDimension().equals(игрок.getServerWorld().getRegistryKey())){
            BlockPos bed=игрок.getSpawnPointPosition();
            ServerWorld world=игрок.getServerWorld();
            if(bed!=null && world.isChunkLoaded(bed.getX()>>4,bed.getZ()>>4)
                    && world.getBlockState(bed).getBlock() instanceof net.minecraft.block.BedBlock){
                for(HomeGuess.Оценка candidate:рядом){
                    var zone=candidate.зона();
                    if(candidate.есть(HomeGuess.Улика.НОЧУЕТ)
                            && candidate.ступень().ordinal()>=HomeGuess.Ступень.ПОЧТИ_ДОМ.ordinal()
                            && !this.тот(this.дом,candidate)
                            && bed.getY()>=zone.низ()-1 && bed.getY()<=zone.верх()
                            && HomeGuess.рядом(zone,bed.getX()+.5,bed.getZ()+.5,1)
                            && игрок.getY()>=zone.низ()-1 && игрок.getY()<=zone.верх()
                            && HomeGuess.рядом(zone,игрок.getX(),игрок.getZ(),2))
                        return this.какДом(candidate,игрок,сейчас);
                }
            }
        }
        if (this.дом != null && this.ночей >= 2 && this.неБыл(игрок, сейчас)) {
            HomeGuess.Оценка новый = рядом.isEmpty() ? null : рядом.get(0);
            if (новый != null && новый.ступень().ordinal() >= HomeGuess.Ступень.ПОЧТИ_ДОМ.ordinal() && !this.тот(this.дом, новый)) {
                return this.какДом(новый, игрок, сейчас);
            }
        }
        if (this.дом == null) {
            for (HomeGuess.Оценка о : рядом) {
                if (!о.есть(HomeGuess.Улика.НОЧУЕТ)) continue;
                return this.какДом(о, игрок, сейчас);
            }
        }
        boolean видно = this.дом != null && this.видно(this.дом, игрок);
        кровать = игрок.getSpawnPointDimension().equals(игрок.getServerWorld().getRegistryKey()) ? игрок.getSpawnPointPosition() : null;
        if (this.дом != null && !видно && кровать != null && Math.hypot((double)кровать.getX() + 0.5 - this.дом.x(), (double)кровать.getZ() + 0.5 - this.дом.z()) <= 9.0) {
            return this.дом;
        }
        Дом нынешний = this.дом;
        if (видно) {
            HomeGuess.Оценка найден = null;
            for (HomeGuess.Оценка о : рядом) {
                if (!this.тот(this.дом, о)) continue;
                найден = о;
                break;
            }
            нынешний = найден != null ? this.какДом(найден, игрок, сейчас) : new Дом(this.дом.x(), this.дом.z(), this.дом.низ(), this.дом.верх(), this.дом.углыX(), this.дом.углыZ(), HomeGuess.Ступень.ПОСТРОЙКА, 0.0, false, this.дом.с(), this.дом.чей());
        }
        лучший = рядом.isEmpty() ? null : рядом.get(0);
        if (лучший != null && лучший.ступень().ordinal() >= HomeGuess.Ступень.ПОЧТИ_ДОМ.ordinal() && (нынешний == null || !this.тот(нынешний, лучший) && лучший.вероятность() * 0.5 > нынешний.вероятность() + 0.05)) {
            return this.какДом(лучший, игрок, сейчас);
        }
        return нынешний;
    }

    private void ночи(ServerPlayerEntity игрок, List<HomeGuess.Оценка> рядом) {
        long день = игрок.getServerWorld().getTimeOfDay() / 24000L;
        if (this.день < 0L || день < this.день) {
            this.день = день;
            return;
        }
        if (день == this.день) {
            return;
        }
        HomeGuess.Оценка там = null;
        if (this.дом != null && день - this.день == 1L) {
            for (HomeGuess.Оценка о : рядом) {
                if (!о.есть(HomeGuess.Улика.НОЧУЕТ) || о.ступень().ordinal() < HomeGuess.Ступень.ПОЧТИ_ДОМ.ordinal() || this.тот(this.дом, о)) continue;
                там = о;
                break;
            }
        }
        if (там == null) {
            this.ночей = 0;
        } else {
            double cx = 0.0;
            double cz = 0.0;
            int n = там.зона().x().length;
            for (int i = 0; i < n; ++i) {
                cx += там.зона().x()[i] / (double)n;
                cz += там.зона().z()[i] / (double)n;
            }
            this.ночей = this.ночей > 0 && Math.hypot(cx - this.другойX, cz - this.другойZ) <= 9.0 ? this.ночей + 1 : 1;
            this.другойX = cx;
            this.другойZ = cz;
        }
        this.день = день;
    }

    private boolean неБыл(ServerPlayerEntity игрок, long сейчас) {
        long был = Presence.of(игрок.getServerWorld()).последний(игрок.getUuid(), this.дом.x(), this.дом.z(), this.дом.низ(), this.дом.верх(), 16.0);
        return был == Long.MIN_VALUE || сейчас - был >= 72000L;
    }

    private Дом какДом(HomeGuess.Оценка о, ServerPlayerEntity игрок, long сейчас) {
        Zones.Зона з = о.зона();
        double cx = 0.0;
        double cz = 0.0;
        float[] ux = new float[з.x().length];
        float[] uz = new float[з.z().length];
        for (int i = 0; i < ux.length; ++i) {
            cx += з.x()[i] / (double)ux.length;
            cz += з.z()[i] / (double)uz.length;
            ux[i] = (float)з.x()[i];
            uz[i] = (float)з.z()[i];
        }
        boolean тотЖе = this.дом != null && this.тот(this.дом, о);
        HomeGuess.Ступень ступень = тотЖе ? HomeGuess.ступень(о.вероятность(), this.дом.ступень()) : о.ступень();
        return new Дом(тотЖе ? this.дом.x() : cx, тотЖе ? this.дом.z() : cz, з.низ(), з.верх(), ux, uz, ступень, о.вероятность(), о.есть(HomeGuess.Улика.НОЧУЕТ), тотЖе ? this.дом.с() : сейчас, игрок.getUuid());
    }

    private boolean тот(Дом дом, HomeGuess.Оценка о) {
        if (дом == null) {
            return false;
        }
        if (HomeGuess.внутри(о.зона(), дом.x(), дом.z())) {
            return true;
        }
        double cx = 0.0;
        double cz = 0.0;
        int n = о.зона().x().length;
        for (int i = 0; i < n; ++i) {
            cx += о.зона().x()[i] / (double)n;
            cz += о.зона().z()[i] / (double)n;
        }
        return Math.hypot(cx - дом.x(), cz - дом.z()) <= 3.0;
    }

    private boolean видно(Дом дом, ServerPlayerEntity игрок) {
        return Math.abs(дом.x() - игрок.getX()) <= 44.0 && Math.abs(дом.z() - игрок.getZ()) <= 44.0 && Math.abs((double)дом.низ() - игрок.getY()) <= 44.0 && игрок.getServerWorld().getChunkManager().getWorldChunk((int)Math.floor(дом.x()) >> 4, (int)Math.floor(дом.z()) >> 4) != null;
    }

    private static boolean одно(Дом а, Дом б) {
        if (а == null || б == null) {
            return а == б;
        }
        return а.тамЖе(б) && а.ступень() == б.ступень();
    }

    private void записать(BoryaEntity who, Дом было, Дом стало, long сейчас) {
        if (стало == null) {
            return;
        }
        String где = String.format(Locale.ROOT, "%.0f %.0f", стало.x(), стало.z());
        if (было == null) {
            who.diary().write(сейчас, НАШЁЛ, стало.ступень().слово, "", 1, "", String.format(Locale.ROOT, "%.0f%%%s, у %s", стало.вероятность() * 100.0, стало.ночует() ? ", ты тут ночуешь" : "", где));
        } else if (!было.тамЖе(стало)) {
            who.diary().write(сейчас, ПЕРЕЕЗД, стало.ступень().слово, "", 1, "", String.format(Locale.ROOT, "%.0f%%%s, у %s", стало.вероятность() * 100.0, стало.ночует() ? ", ты тут ночуешь" : "", где));
        } else {
            who.diary().write(сейчас, СТУПЕНЬ, было.ступень().слово + " → " + стало.ступень().слово, "", 1, "", String.format(Locale.ROOT, "%.0f%%, у %s", стало.вероятность() * 100.0, где));
        }
    }

    public void save(NbtCompound tag) {
        tag.putInt("ДомНочей", this.ночей);
        tag.putDouble("ДомДругойX", this.другойX);
        tag.putDouble("ДомДругойZ", this.другойZ);
        tag.putLong("ДомДень", this.день);
        if (this.дом == null) {
            return;
        }
        NbtCompound д = new NbtCompound();
        д.putDouble("x", this.дом.x());
        д.putDouble("z", this.дом.z());
        д.putInt("низ", this.дом.низ());
        д.putInt("верх", this.дом.верх());
        д.put("углыX", (NbtElement)new NbtIntArray(HomeMemory.биты(this.дом.углыX())));
        д.put("углыZ", (NbtElement)new NbtIntArray(HomeMemory.биты(this.дом.углыZ())));
        д.putString("ступень", this.дом.ступень().name());
        д.putDouble("вероятность", this.дом.вероятность());
        д.putBoolean("ночует", this.дом.ночует());
        д.putLong("с", this.дом.с());
        if (this.дом.чей() != null) {
            д.putUuid("чей", this.дом.чей());
        }
        tag.put("Дом", (NbtElement)д);
    }

    public void load(NbtCompound tag) {
        clearScan();
        scanPhaseSet = false;
        HomeGuess.Ступень ступень;
        this.дом = null;
        this.ждёт = null;
        this.игрок = null;
        this.последние = List.of();
        this.тиков = 0;
        this.ночей = Math.max(0, tag.getInt("ДомНочей"));
        this.другойX = tag.getDouble("ДомДругойX");
        this.другойZ = tag.getDouble("ДомДругойZ");
        if (!Double.isFinite(this.другойX) || !Double.isFinite(this.другойZ)) {
            this.другойX = 0;
            this.другойZ = 0;
            this.ночей = 0;
        }
        long l = this.день = tag.contains("ДомДень") ? tag.getLong("ДомДень") : -1L;
        if (!tag.contains("Дом")) {
            return;
        }
        NbtCompound д = tag.getCompound("Дом");
        try {
            ступень = HomeGuess.Ступень.valueOf(д.getString("ступень"));
        }
        catch (IllegalArgumentException беда) {
            ступень = HomeGuess.Ступень.ПОСТРОЙКА;
        }
        double x = д.getDouble("x"), z = д.getDouble("z"), probability = д.getDouble("вероятность");
        int bottom = д.getInt("низ"), top = д.getInt("верх");
        float[] xs = числа(д.getIntArray("углыX")), zs = числа(д.getIntArray("углыZ"));
        if (!д.contains("x", NbtElement.NUMBER_TYPE) || !д.contains("z", NbtElement.NUMBER_TYPE)
                || !Double.isFinite(x) || !Double.isFinite(z) || bottom > top
                || !Double.isFinite(probability) || xs.length != zs.length) return;
        for (int i = 0; i < xs.length; i++) {
            if (!Float.isFinite(xs[i]) || !Float.isFinite(zs[i])) return;
        }
        this.дом = new Дом(x, z, bottom, top, xs, zs, ступень, Math.max(0.0, Math.min(1.0, probability)),
                д.getBoolean("ночует"), д.getLong("с"), д.containsUuid("чей") ? д.getUuid("чей") : null);
    }

    private static int[] биты(float[] a) {
        int[] b = new int[a.length];
        for (int i = 0; i < a.length; ++i) {
            b[i] = Float.floatToIntBits(a[i]);
        }
        return b;
    }

    private static float[] числа(int[] b) {
        float[] a = new float[b.length];
        for (int i = 0; i < b.length; ++i) {
            a[i] = Float.intBitsToFloat(b[i]);
        }
        return a;
    }

    static {
        Diary.класс(НАШЁЛ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(ПЕРЕЕЗД, Diary.Класс.ВПЕЧАТЛЕНИЯ);
        Diary.класс(СТУПЕНЬ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
    }

    public record Дом(double x, double z, int низ, int верх, float[] углыX, float[] углыZ, HomeGuess.Ступень ступень, double вероятность, boolean ночует, long с, UUID чей) {
        boolean тамЖе(Дом другой) {
            return другой != null && Math.hypot(this.x - другой.x, this.z - другой.z) <= 3.0;
        }
    }
}

