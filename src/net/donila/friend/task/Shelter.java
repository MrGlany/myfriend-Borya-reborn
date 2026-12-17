/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Route;
import net.donila.friend.move.Terrain;
import net.donila.friend.move.Thinker;
import net.donila.friend.perception.Weather;
import net.donila.friend.task.Hide;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public final class Shelter {
    public static final double ДОМ = 24.0;
    public static final int ДАЛЬ = 100;
    static final int ЗА_ТИК = 400;
    static final int ВНИЗ = 12;
    static final int ПО_ВЫСОТЕ = 24;
    static final int ПУТЕЙ = 8;
    static final int ВЫХОД = 24;
    static final int ВЫХОД_КЛЕТОК = 1500;
    static final int РЯДОМ_С_НЕУДАЧЕЙ = 3;
    static final double ОТОШЁЛ = 8.0;
    static final int ЗАНОВО = 200;
    static final List<Block> ПЕЧКИ = List.of(Blocks.FURNACE, Blocks.SMOKER, Blocks.BLAST_FURNACE, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
    private Шаг шаг = Шаг.НЕ_ИЩЕТ;
    private BlockPos откуда;
    private long начат;
    private int кольцо;
    private int вКольце;
    private final List<Место> кандидаты = new ArrayList<Место>();
    private final List<BlockPos> неудачи = new ArrayList<BlockPos>();
    private final Set<BlockPos> безВыхода = new HashSet<BlockPos>();
    private final Map<BlockPos, Long> плохие = new HashMap<BlockPos, Long>();
    static final int ПЛОХОЕ = 1200;
    private BlockPos спрятался;
    private Thinker дорога;
    private Место пробуем;
    private Место вДоме;
    private Место нашёл;
    private int путей;
    private int столбов;
    private String итог = "";
    static final int ВГЛУБЬ = 2;

    public BlockPos спрятался() {
        return this.спрятался;
    }

    void спрятался(BlockPos где) {
        this.спрятался = где;
    }

    public Место место() {
        return this.шаг == Шаг.НАШЁЛ ? this.нашёл : null;
    }

    public boolean нет() {
        return this.шаг == Шаг.НЕТ;
    }

    public boolean ищет() {
        return this.шаг == Шаг.ДОМ || this.шаг == Шаг.КОЛЬЦА || this.шаг == Шаг.ПУТЬ;
    }

    public String словами() {
        return switch (this.шаг.ordinal()) {
            case 0 -> "не ищет";
            case 4 -> this.нашёл.словами();
            case 5 -> "укрытия нет — " + this.итог;
            default -> String.format(Locale.ROOT, "ищет: кольцо %d, путей %d", this.кольцо, this.путей);
        };
    }

    public int путей() {
        return this.путей;
    }

    public int столбов() {
        return this.столбов;
    }

    public void искать(BoryaEntity who) {
        this.бросить();
        this.откуда = who.getBlockPos();
        this.начат = who.getWorld().getTime();
        this.кольцо = 0;
        this.вКольце = 0;
        this.путей = 0;
        this.столбов = 0;
        this.кандидаты.clear();
        this.неудачи.clear();
        this.безВыхода.clear();
        this.нашёл = null;
        this.вДоме = null;
        long сейчас = who.getWorld().getTime();
        this.плохие.values().removeIf(до -> до <= сейчас);
        this.неудачи.addAll(this.плохие.keySet());
        if (Shelter.сухоТут(who)) {
            this.нашёл(who, new Место(who.getBlockPos(), Вид.ТУТ, 0.0, 0));
            return;
        }
        this.вДоме = Shelter.вДоме(who);
        if (this.вДоме != null && this.уНеудачи(this.вДоме.где())) {
            this.вДоме = null;
        }
        if (this.вДоме != null) {
            this.пробовать(who, this.вДоме);
            this.шаг = Шаг.ДОМ;
            return;
        }
        this.шаг = Шаг.КОЛЬЦА;
    }

    public void неудача(BoryaEntity who, BlockPos где) {
        this.плохие.put(где, who.getWorld().getTime() + 1200L);
        this.искать(who);
    }

    public void бросить() {
        if (this.дорога != null) {
            this.дорога.drop();
            this.дорога = null;
        }
        this.шаг = Шаг.НЕ_ИЩЕТ;
    }

    public void tick(BoryaEntity who) {
        boolean устарел;
        boolean нужно;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        Weather.Сводка погода = who.погода().сейчас();
        boolean дождь = погода.что() == Weather.Осадки.ДОЖДЬ || погода.что() == Weather.Осадки.ГРОЗА;
        boolean bl = нужно = дождь && (погода.где() == Weather.Где.НА_НЁМ || погода.где() == Weather.Где.УКРЫТ);
        if (!нужно) {
            if (this.шаг != Шаг.НЕ_ИЩЕТ) {
                this.бросить();
            }
            this.спрятался = null;
            return;
        }
        if (this.спрятался == null && who.погода().вУкрытии()) {
            this.спрятался = who.getBlockPos();
        }
        if (who.tasks().current() instanceof Hide) return;
        if (Shelter.сухоТут(who)) {
            if (this.шаг != Шаг.НАШЁЛ || this.нашёл == null || this.нашёл.вид() != Вид.ТУТ) {
                this.бросить();
                this.нашёл(who, new Место(who.getBlockPos(), Вид.ТУТ, 0.0, 0));
            }
            return;
        }
        long сейчас = мир.getTime();
        boolean вытолкнули = this.шаг == Шаг.НАШЁЛ && this.нашёл.вид() == Вид.ТУТ && погода.где() == Weather.Где.НА_НЁМ;
        boolean bl2 = устарел = this.шаг == Шаг.НЕ_ИЩЕТ || вытолкнули || (this.шаг == Шаг.НАШЁЛ || this.шаг == Шаг.НЕТ) && (сейчас - this.начат >= 200L || Math.sqrt(who.getBlockPos().getSquaredDistance((Vec3i)this.откуда)) > 8.0);
        if (устарел) {
            this.искать(who);
        }
        switch (this.шаг.ordinal()) {
            case 1: 
            case 3: {
                this.ждатьДорогу(who);
                break;
            }
            case 2: {
                this.кольца(who, мир);
                break;
            }
        }
    }

    static Место вДоме(BoryaEntity who) {
        BlockPos куда;
        World world;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !((world = who.getWorld()) instanceof ServerWorld)) {
            return null;
        }
        ServerWorld мир = (ServerWorld)world;
        double даль = Math.hypot(дом.x() - who.getX(), дом.z() - who.getZ());
        if (даль > 24.0) {
            return null;
        }
        Zones.Зона зона = new Zones.Зона(Shelter.вДвойные(дом.углыX()), Shelter.вДвойные(дом.углыZ()), дом.низ(), дом.верх(), 0);
        ArrayList<BlockPos> места = new ArrayList<BlockPos>();
        for (BlockPos м2 : HomeGuess.места(мир, зона, who.getHeight())) {
            if (!Shelter.сухо(мир, м2)) continue;
            места.add(м2);
        }
        if (места.isEmpty()) {
            return null;
        }
        BlockPos печка = Shelter.печка(мир, дом);
        if (печка != null) {
            куда = места.stream().min(Comparator.comparingDouble(м -> м.getSquaredDistance((Vec3i)печка))).orElseThrow();
        } else {
            double x = места.stream().mapToDouble(Vec3i::getX).average().orElse(0.0);
            double y = места.stream().mapToDouble(Vec3i::getY).average().orElse(0.0);
            double z = места.stream().mapToDouble(Vec3i::getZ).average().orElse(0.0);
            куда = места.stream().min(Comparator.comparingDouble(м -> м.getSquaredDistanceFromCenter(x, y, z))).orElseThrow();
        }
        return new Место(куда, печка != null ? Вид.ДОМ_У_ПЕЧКИ : Вид.ДОМ, Math.sqrt(who.getBlockPos().getSquaredDistance((Vec3i)куда)), 0);
    }

    private static double[] вДвойные(float[] из) {
        double[] в = new double[из.length];
        for (int i = 0; i < из.length; ++i) {
            в[i] = из[i];
        }
        return в;
    }

    public static boolean дома(BoryaEntity who) {
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || who.getY() < (double)(дом.низ() - 1) || who.getY() > (double)(дом.верх() + 1)) {
            return false;
        }
        Zones.Зона зона = new Zones.Зона(Shelter.вДвойные(дом.углыX()), Shelter.вДвойные(дом.углыZ()), дом.низ(), дом.верх(), 0);
        return HomeGuess.внутри(зона, who.getX(), who.getZ());
    }

    public static BlockPos печкаДома(BoryaEntity who) {
        BlockPos blockPos;
        World world;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !((world = who.getWorld()) instanceof ServerWorld)) {
            blockPos = null;
        } else {
            ServerWorld мир = (ServerWorld)world;
            blockPos = Shelter.печка(мир, дом);
        }
        return blockPos;
    }

    private static BlockPos печка(ServerWorld мир, HomeMemory.Дом дом) {
        double минX = Double.MAX_VALUE;
        double максX = -1.7976931348623157E308;
        double минZ = Double.MAX_VALUE;
        double максZ = -1.7976931348623157E308;
        for (int i = 0; i < дом.углыX().length; ++i) {
            минX = Math.min(минX, (double)дом.углыX()[i]);
            максX = Math.max(максX, (double)дом.углыX()[i]);
            минZ = Math.min(минZ, (double)дом.углыZ()[i]);
            максZ = Math.max(максZ, (double)дом.углыZ()[i]);
        }
        BlockPos лучшая = null;
        double лучше = Double.MAX_VALUE;
        BlockPos.Mutable где = new BlockPos.Mutable();
        for (int x = (int)Math.floor(минX); x <= (int)Math.ceil(максX); ++x) {
            for (int z = (int)Math.floor(минZ); z <= (int)Math.ceil(максZ); ++z) {
                for (int y = дом.низ(); y <= дом.верх(); ++y) {
                    double д;
                    BlockState блок = мир.getBlockState((BlockPos)где.set(x, y, z));
                    if (!ПЕЧКИ.contains(блок.getBlock()) || !((д = Math.hypot((double)x + 0.5 - дом.x(), (double)z + 0.5 - дом.z())) < лучше)) continue;
                    лучше = д;
                    лучшая = где.toImmutable();
                }
            }
        }
        return лучшая;
    }

    private void кольца(BoryaEntity who, ServerWorld мир) {
        int осталось = 400;
        while (осталось > 0) {
            int длина;
            if (this.кольцо > 100) {
                if (!this.кандидаты.isEmpty()) {
                    this.следующий(who);
                } else {
                    this.кончить(who, String.format(Locale.ROOT, "искал до %d бл, столбов %d, путей %d", 100, this.столбов, this.путей));
                }
                return;
            }
            int r = this.кольцо;
            int n = длина = r == 0 ? 1 : 8 * r;
            while (this.вКольце < длина && осталось > 0) {
                int[] dxz = Shelter.наКольце(r, this.вКольце);
                if (dxz[0] * dxz[0] + dxz[1] * dxz[1] <= 10000) {
                    ++this.столбов;
                    BlockPos сухая = Shelter.вСтолбе(мир, this.откуда, this.откуда.getX() + dxz[0], this.откуда.getZ() + dxz[1], who.getHeight());
                    if (сухая != null && !this.уНеудачи(сухая)) {
                        BlockPos глубже = Shelter.вглубь(мир, сухая, who.getHeight());
                        Вид вид = !Shelter.подКрышей(мир, глубже) ? Вид.СУХО : (Shelter.подЛиствой(мир, глубже) ? Вид.ЛИСТВА : Вид.КРЫША);
                        this.кандидаты.add(new Место(глубже, вид, Math.sqrt(this.откуда.getSquaredDistance((Vec3i)сухая)), 0));
                    }
                }
                ++this.вКольце;
                --осталось;
            }
            if (this.вКольце < длина) {
                return;
            }
            ++this.кольцо;
            this.вКольце = 0;
            if (!this.кандидаты.stream().anyMatch(м -> м.даль() <= (double)this.кольцо)) continue;
            this.следующий(who);
            return;
        }
    }

    private static int[] наКольце(int r, int i) {
        int[] nArray;
        if (r == 0) {
            return new int[]{0, 0};
        }
        int сторона = 2 * r;
        int грань = i / сторона;
        int шаг = i % сторона;
        switch (грань) {
            case 0: {
                int[] nArray2 = new int[2];
                nArray2[0] = -r + шаг;
                nArray = nArray2;
                nArray2[1] = -r;
                break;
            }
            case 1: {
                int[] nArray3 = new int[2];
                nArray3[0] = r;
                nArray = nArray3;
                nArray3[1] = -r + шаг;
                break;
            }
            case 2: {
                int[] nArray4 = new int[2];
                nArray4[0] = r - шаг;
                nArray = nArray4;
                nArray4[1] = r;
                break;
            }
            default: {
                int[] nArray5 = new int[2];
                nArray5[0] = -r;
                nArray = nArray5;
                nArray5[1] = r - шаг;
            }
        }
        return nArray;
    }

    static BlockPos вСтолбе(ServerWorld мир, BlockPos откуда, int x, int z, double рост) {
        if (!мир.isChunkLoaded(x >> 4, z >> 4)) {
            return null;
        }
        int верх = мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        int низ = Math.max(верх - 12, откуда.getY() - 24);
        BlockPos.Mutable где = new BlockPos.Mutable();
        for (int y = Math.min(верх, откуда.getY() + 24); y >= низ; --y) {
            где.set(x, y, z);
            if (!мир.getFluidState((BlockPos)где).isEmpty() || !Terrain.standable((BlockView)мир, (BlockPos)где, рост) || !Shelter.сухо(мир, (BlockPos)где)) continue;
            return где.toImmutable();
        }
        return null;
    }

    static BlockPos вглубь(ServerWorld мир, BlockPos клетка, double рост) {
        BlockPos лучшая = клетка;
        int больше = Shelter.сухихВокруг(мир, клетка, рост);
        double ближе = 0.0;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                for (int dy = -1; dy <= 1; ++dy) {
                    BlockPos та = клетка.add(dx, dy, dz);
                    if (та.equals(клетка) || !мир.getFluidState(та).isEmpty() || !Terrain.standable((BlockView)мир, та, рост) || !Shelter.сухо(мир, та)) continue;
                    int сухих = Shelter.сухихВокруг(мир, та, рост);
                    double даль = Math.sqrt(та.getSquaredDistance((Vec3i)клетка));
                    if (сухих <= больше && (сухих != больше || !(даль < ближе))) continue;
                    лучшая = та;
                    больше = сухих;
                    ближе = даль;
                }
            }
        }
        return лучшая;
    }

    private static int сухихВокруг(ServerWorld мир, BlockPos клетка, double рост) {
        int сухих = 0;
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                BlockPos сосед = клетка.add(dx, 0, dz);
                if (dx == 0 && dz == 0 || !Terrain.standable((BlockView)мир, сосед, рост) || !Shelter.сухо(мир, сосед)) continue;
                ++сухих;
            }
        }
        return сухих;
    }

    static boolean сухо(ServerWorld мир, BlockPos ноги) {
        return Weather.падает((World)мир, ноги) == Biome.Precipitation.NONE && Weather.падает((World)мир, ноги.up()) == Biome.Precipitation.NONE && (Shelter.подКрышей(мир, ноги) || мир.isRaining());
    }

    static boolean подКрышей(ServerWorld мир, BlockPos ноги) {
        return мир.getTopPosition(Heightmap.Type.MOTION_BLOCKING, ноги).getY() > ноги.getY() + 1;
    }

    private static boolean сухоТут(BoryaEntity who) {
        ServerWorld мир;
        World world = who.getWorld();
        return world instanceof ServerWorld && Shelter.сухо(мир = (ServerWorld)world, who.getBlockPos());
    }

    private static boolean подЛиствой(ServerWorld мир, BlockPos ноги) {
        BlockPos.Mutable где = new BlockPos.Mutable();
        int верх = мир.getTopPosition(Heightmap.Type.MOTION_BLOCKING, ноги).getY();
        for (int y = ноги.getY() + 2; y < верх; ++y) {
            BlockState блок = мир.getBlockState((BlockPos)где.set(ноги.getX(), y, ноги.getZ()));
            if (блок.getBlock() instanceof LeavesBlock) {
                return true;
            }
            if (!Heightmap.Type.MOTION_BLOCKING.getBlockPredicate().test(блок)) continue;
            return false;
        }
        return false;
    }

    private boolean уНеудачи(BlockPos где) {
        for (BlockPos н : this.неудачи) {
            if (н.getManhattanDistance((Vec3i)где) > 3) continue;
            return true;
        }
        return false;
    }

    private void следующий(BoryaEntity who) {
        while (true) {
            ServerWorld мир;
            boolean кольцаЕщё;
            this.кандидаты.removeIf(м -> this.уНеудачи(м.где()));
            this.кандидаты.sort(Comparator.comparingDouble(Место::даль));
            boolean bl = кольцаЕщё = this.кольцо <= 100;
            if (this.кандидаты.isEmpty() || кольцаЕщё && this.кандидаты.get(0).даль() > (double)this.кольцо) {
                if (кольцаЕщё) {
                    this.шаг = Шаг.КОЛЬЦА;
                } else {
                    this.кончить(who, String.format(Locale.ROOT, "искал до %d бл, столбов %d, путей %d", 100, this.столбов, this.путей));
                }
                return;
            }
            Место м2 = this.кандидаты.get(0);
            boolean знаю = this.безВыхода.contains(м2.где());
            World world = who.getWorld();
            if (!(world instanceof ServerWorld) || this.выход(мир = (ServerWorld)world, м2.где(), who.getHeight())) break;
            this.кандидаты.remove(0);
            if (знаю) continue;
            McFriend.LOGGER.info("Боря: укрытие {} в {} — выхода на улицу нет", м2.вид().слово, м2.где().toShortString());
        }
        if (this.путей >= 8) {
            this.кончить(who, String.format(Locale.ROOT, "до %d ближних не дойти, столбов %d", this.путей, this.столбов));
            return;
        }
        this.пробовать(who, this.кандидаты.remove(0));
        this.шаг = Шаг.ПУТЬ;
    }

    private boolean выход(ServerWorld мир, BlockPos откуда, double рост) {
        if (this.безВыхода.contains(откуда)) {
            return false;
        }
        if (!Shelter.подКрышей(мир, откуда)) {
            return true;
        }
        HashMap<BlockPos, Integer> шагов = new HashMap<BlockPos, Integer>();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        шагов.put(откуда, 0);
        очередь.add(откуда);
        boolean упёрся = false;
        ArrayList<BlockPos> куда = new ArrayList<BlockPos>(6);
        while (!очередь.isEmpty()) {
            BlockPos тут = (BlockPos)очередь.poll();
            int ш = (Integer)шагов.get(тут);
            if (ш >= 24) {
                упёрся = true;
                continue;
            }
            куда.clear();
            for (Direction к : Direction.Type.HORIZONTAL) {
                for (int dy = 1; dy >= -3; --dy) {
                    куда.add(тут.add(к.getOffsetX(), dy, к.getOffsetZ()));
                }
            }
            куда.add(тут.up());
            куда.add(тут.down());
            for (BlockPos та : куда) {
                if (шагов.containsKey(та)) continue;
                if (!мир.isChunkLoaded(та.getX() >> 4, та.getZ() >> 4)) {
                    упёрся = true;
                    continue;
                }
                if (!Shelter.шагнуть(мир, тут, та, рост)) continue;
                if (!Shelter.подКрышей(мир, та)) {
                    return true;
                }
                if (шагов.size() >= 1500) {
                    this.безВыхода.add(откуда);
                    return false;
                }
                шагов.put(та, ш + 1);
                очередь.add(та);
            }
        }
        if (упёрся) {
            this.безВыхода.add(откуда);
        } else {
            this.безВыхода.addAll(шагов.keySet());
        }
        return false;
    }

    private static boolean шагнуть(ServerWorld мир, BlockPos тут, BlockPos та, double рост) {
        if (!Terrain.standable((BlockView)мир, та, рост)) {
            return false;
        }
        int клеток = Math.max(1, (int)Math.ceil(рост));
        int dy = та.getY() - тут.getY();
        if (та.getX() == тут.getX() && та.getZ() == тут.getZ()) {
            return Shelter.лазалка(мир, та) || dy > 0 && Shelter.лазалка(мир, тут);
        }
        if (dy > 0) {
            for (int k = 1; k <= клеток; ++k) {
                if (Terrain.passable((BlockView)мир, тут.up(k))) continue;
                return false;
            }
            return true;
        }
        for (int y = та.getY() + клеток; y <= тут.getY() + клеток - 1; ++y) {
            if (Terrain.passable((BlockView)мир, new BlockPos(та.getX(), y, та.getZ()))) continue;
            return false;
        }
        return true;
    }

    private static boolean лазалка(ServerWorld мир, BlockPos где) {
        return мир.getBlockState(где).isIn(BlockTags.CLIMBABLE);
    }

    private void пробовать(BoryaEntity who, Место место) {
        this.пробуем = место;
        ++this.путей;
        this.дорога = Thinker.start(who.getWorld(), who.getBlockPos(), место.где(), who.body(), 0.0, false);
    }

    private void ждатьДорогу(BoryaEntity who) {
        if (this.дорога == null || !this.дорога.ready()) {
            return;
        }
        Route ответ = this.дорога.answer();
        this.дорога = null;
        if (ответ.reached()) {
            this.нашёл(who, new Место(this.пробуем.где(), this.пробуем.вид(), this.пробуем.даль(), ответ.size()));
            return;
        }
        McFriend.LOGGER.info("Боря: укрытие {} в {} — не дойти: {}", new Object[]{this.пробуем.вид().слово, this.пробуем.где().toShortString(), ответ.why()});
        this.неудачи.add(this.пробуем.где());
        if (this.шаг == Шаг.ДОМ) {
            if (Shelter.сухоТут(who)) {
                this.нашёл(who, new Место(who.getBlockPos(), Вид.ТУТ, 0.0, 0));
            } else {
                this.шаг = Шаг.КОЛЬЦА;
            }
            return;
        }
        this.следующий(who);
    }

    private void нашёл(BoryaEntity who, Место место) {
        this.нашёл = место;
        this.шаг = Шаг.НАШЁЛ;
        this.итог = "";
        McFriend.LOGGER.info("Боря: укрытие — {} ({}; столбов {}, путей {})", new Object[]{место.словами(), место.где().toShortString(), this.столбов, this.путей});
    }

    private void кончить(BoryaEntity who, String почему) {
        this.шаг = Шаг.НЕТ;
        this.итог = почему;
        McFriend.LOGGER.info("Боря: укрытия нет — {}", почему);
    }

    private static enum Шаг {
        НЕ_ИЩЕТ,
        ДОМ,
        КОЛЬЦА,
        ПУТЬ,
        НАШЁЛ,
        НЕТ;

    }

    public record Место(BlockPos где, Вид вид, double даль, int ходов) {
        public String словами() {
            return this.вид == Вид.ТУТ ? this.вид.слово : String.format(Locale.ROOT, "%s, %.0f бл, ходов %d", this.вид.слово, this.даль, this.ходов);
        }
    }

    public static enum Вид {
        ТУТ("уже в укрытии"),
        ДОМ("дом"),
        ДОМ_У_ПЕЧКИ("дом, у печки"),
        КРЫША("под крышей"),
        ЛИСТВА("под листвой"),
        СУХО("на сухом, где дождя нет");

        public final String слово;

        private Вид(String слово) {
            this.слово = слово;
        }
    }
}


