/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Presence;
import net.donila.friend.home.Structures;
import net.donila.friend.home.Zones;
import net.donila.friend.move.Terrain;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AbstractSkullBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.WorldChunk;

public final class HomeGuess {
    public static final double ОСНОВА = -2.74;
    public static final double ЗАПАС = 0.05;
    private static final int НУЖНО_КЛЕТОК = 2;
    private static final int ТЕСНО_ДО = 3;
    private static final int ОКРЕСТ = 5;
    private static final int ВЫХОД_ЗА = 3;
    private static final int ПОТОЛОК = 3;
    public static final double ПРИРОДНЫЕ = -0.33;
    public static final double ОБЖИТО_ВЕС = 1.2;
    public static final double ОБЖИТО_ЗА = 1200.0;
    private static final int ОБЖИТО_ЗАПАС = 2;
    private static final int ДОРАСТИТЬ_ДО = 32768;
    private static final int МЕСТ_ДО = 16384;
    private static final int ОБХОД_ДО = 4096;
    private static final int ПРЫЖОК = 3;

    private HomeGuess() {
    }

    public static Ступень ступень(double p) {
        Ступень итог = Ступень.ПОСТРОЙКА;
        for (Ступень с : Ступень.values()) {
            if (!(p >= с.от)) continue;
            итог = с;
        }
        return итог;
    }

    public static Ступень ступень(double p, Ступень было) {
        if (было == null) {
            return HomeGuess.ступень(p);
        }
        Ступень[] все = Ступень.values();
        int i = было.ordinal();
        while (i + 1 < все.length && p >= все[i + 1].от + 0.05) {
            ++i;
        }
        while (i > 0 && p < все[i].от - 0.05) {
            --i;
        }
        return все[i];
    }

    public static String словами(int улики) {
        StringBuilder s = new StringBuilder();
        for (Улика у : Улика.values()) {
            if ((улики & у.бит()) == 0) continue;
            s.append(s.isEmpty() ? "" : ", ").append(у.слово);
        }
        return s.toString();
    }

    public static String материалом(float[] доли) {
        ArrayList<Материал> порядок = new ArrayList<Материал>(List.of(Материал.values()));
        порядок.sort(Comparator.comparingDouble((Материал м) -> доли[м.ordinal()]).reversed());
        StringBuilder s = new StringBuilder();
        for (Материал м2 : порядок) {
            if (!(доли[м2.ordinal()] >= 0.05f)) continue;
            s.append(s.isEmpty() ? "" : ", ").append(String.format(Locale.ROOT, "%s %.0f%%", м2.слово, Float.valueOf(доли[м2.ordinal()] * 100.0f)));
        }
        return s.toString();
    }

    public static double вероятность(Признаки п) {
        double сумма = -2.74;
        for (Улика улика : Улика.values()) {
            if (!п.есть(улика)) continue;
            сумма += улика.вес;
        }
        for (Материал material : Материал.values()) {
            сумма += material.вес * п.доля(material);
        }
        сумма += -0.33 * (double)п.природные();
        return 1.0 / (1.0 + Math.exp(-(сумма += 1.2 * (double)п.обжито())));
    }

    public static List<Оценка> оценить(ServerWorld level, BlockPos центр, int радиус) {
        return HomeGuess.оценить(level, центр, радиус, null);
    }

    public static List<Оценка> оценить(ServerWorld level, BlockPos центр, int радиус, ServerPlayerEntity игрок) {
        LongOpenHashSet клетки = HomeGuess.клетки(level, центр, радиус);
        ArrayList<Оценка> все = new ArrayList<Оценка>();
        for (Zones.Зона зона : Zones.зоны(клетки)) {
            Признаки п = HomeGuess.признаки(level, зона, клетки, игрок);
            все.add(new Оценка(зона, п, HomeGuess.вероятность(п)));
        }
        все.sort(Comparator.comparingDouble(Оценка::вероятность).reversed());
        return все;
    }

    // Autonomous evaluation is sliced by zone. Oversized geometry is deferred, not treated as an absent home.
    static final class Scan {
        private final LongOpenHashSet cells;
        private final Zones.Scan geometry;
        private List<Zones.Зона> zones;
        private final List<Оценка> results = new ArrayList<>();
        private int index;
        private HomeEvidenceScan evidence;

        Scan(ServerWorld world, BlockPos center, int radius) {
            cells = клетки(world, center, radius);
            geometry = new Zones.Scan(cells);
        }

        boolean advance(ServerWorld world, ServerPlayerEntity player) {
            if (zones == null) {
                if (!geometry.advance()) return false;
                zones = geometry.result();
                return zones.isEmpty();
            }
            if (index >= zones.size()) return true;
            Zones.Зона zone = zones.get(index);
            if (evidence == null) evidence = new HomeEvidenceScan(zone, cells);
            if (!evidence.advance(world, player)) return false;
            Признаки value = evidence.result();
            results.add(new Оценка(zone, value, вероятность(value)));
            evidence = null;
            return ++index >= zones.size();
        }

        List<Оценка> result() {
            if (zones == null || index != zones.size()) throw new IllegalStateException("Home scan incomplete");
            results.sort(Comparator.comparingDouble(Оценка::вероятность).reversed());
            return List.copyOf(results);
        }
    }

    public static Optional<Оценка> дом(ServerWorld level, BlockPos центр, int радиус) {
        return HomeGuess.дом(level, центр, радиус, null);
    }

    public static Optional<Оценка> дом(ServerWorld level, BlockPos центр, int радиус, ServerPlayerEntity игрок) {
        List<Оценка> все = HomeGuess.оценить(level, центр, радиус, игрок);
        return все.isEmpty() || !все.get(0).дом() ? Optional.empty() : Optional.of(все.get(0));
    }

    private static LongOpenHashSet клетки(ServerWorld level, BlockPos центр, int радиус) {
        long к;
        Placed отметки = Placed.of(level);
        LongOpenHashSet клетки = new LongOpenHashSet(отметки.рядом(центр, радиус));
        LongArrayList очередь = new LongArrayList();
        LongIterator longIterator = клетки.iterator();
        while (longIterator.hasNext()) {
            к = longIterator.nextLong();
            if (Math.abs(BlockPos.unpackLongX((long)к) - центр.getX()) != радиус && Math.abs(BlockPos.unpackLongY((long)к) - центр.getY()) != радиус && Math.abs(BlockPos.unpackLongZ((long)к) - центр.getZ()) != радиус) continue;
            очередь.add(к);
        }
        BlockPos.Mutable сосед = new BlockPos.Mutable();
        while (!очередь.isEmpty() && клетки.size() < 32768) {
            к = очередь.removeLong(очередь.size() - 1);
            int x = BlockPos.unpackLongX((long)к);
            int y = BlockPos.unpackLongY((long)к);
            int z = BlockPos.unpackLongZ((long)к);
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dy = -1; dy <= 1; ++dy) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        long с = BlockPos.asLong((int)(x + dx), (int)(y + dy), (int)(z + dz));
                        if (клетки.contains(с) || !отметки.есть((BlockPos)сосед.set(x + dx, y + dy, z + dz))) continue;
                        клетки.add(с);
                        очередь.add(с);
                    }
                }
            }
        }
        return клетки;
    }

    public static Признаки признаки(ServerWorld level, Zones.Зона зона, LongOpenHashSet клетки) {
        return HomeGuess.признаки(level, зона, клетки, null);
    }

    public static Признаки признаки(ServerWorld level, Zones.Зона зона, LongOpenHashSet клетки, ServerPlayerEntity игрок) {
        HomeEvidenceScan scan = new HomeEvidenceScan(зона, клетки);
        while (!scan.advance(level, игрок)) { /* explicit synchronous/debug API */ }
        return scan.result();
    }

    public static Материал материал(BlockState state) {
        if (state.isIn(BlockTags.SHOVEL_MINEABLE) || state.isOf(Blocks.NETHERRACK)) {
            return Материал.ПОДРУЧНОЕ;
        }
        if (state.isIn(BlockTags.BASE_STONE_OVERWORLD) || state.isIn(BlockTags.BASE_STONE_NETHER) || state.isOf(Blocks.COBBLESTONE) || state.isOf(Blocks.MOSSY_COBBLESTONE) || state.isOf(Blocks.COBBLED_DEEPSLATE)) {
            return Материал.КАМЕНЬ;
        }
        if (state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.PLANKS) || state.isIn(BlockTags.WOODEN_SLABS) || state.isIn(BlockTags.WOODEN_STAIRS) || state.isIn(BlockTags.WOODEN_FENCES)) {
            return Материал.ДЕРЕВО;
        }
        return Материал.ОБРАБОТАННОЕ;
    }

    public static boolean мебель(BlockState state) {
        Block блок = state.getBlock();
        return блок instanceof BedBlock || блок instanceof ChestBlock || блок instanceof BarrelBlock || HomeGuess.рабочий(state) || HomeGuess.декор(state);
    }

    static boolean декор(BlockState state) {
        return state.isIn(BlockTags.WOOL_CARPETS) || state.isIn(BlockTags.FLOWER_POTS) || state.isIn(BlockTags.BANNERS) || state.isIn(BlockTags.CANDLES) || state.isIn(BlockTags.ALL_SIGNS) || state.isOf(Blocks.BOOKSHELF) || state.isOf(Blocks.CHISELED_BOOKSHELF) || state.isOf(Blocks.DECORATED_POT) || state.isOf(Blocks.LECTERN) || state.isOf(Blocks.JUKEBOX) || state.isOf(Blocks.CAKE) || state.getBlock() instanceof AbstractSkullBlock;
    }

    public static List<BlockPos> места(ServerWorld level, Zones.Зона зона, double рост) {
        int x0 = (int)Math.floor(HomeGuess.мин(зона.x()));
        int x1 = (int)Math.ceil(HomeGuess.макс(зона.x())) - 1;
        int z0 = (int)Math.floor(HomeGuess.мин(зона.z()));
        int z1 = (int)Math.ceil(HomeGuess.макс(зона.z())) - 1;
        int верхНог = Math.max(зона.верх() - 2, зона.низ());
        double середX = 0.0;
        double середZ = 0.0;
        for (int i = 0; i < зона.x().length; ++i) {
            середX += зона.x()[i] / (double)зона.x().length;
            середZ += зона.z()[i] / (double)зона.z().length;
        }
        boolean дырявая = Structures.естьЧасть(level, BlockPos.ofFloored((double)середX, (double)зона.низ(), (double)середZ));
        LongOpenHashSet ничьи = new LongOpenHashSet();
        LongOpenHashSet смотрели = new LongOpenHashSet();
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        ArrayList<BlockPos> места = new ArrayList<BlockPos>();
        ArrayList<BlockPos> проходы = new ArrayList<BlockPos>();
        BlockPos.Mutable голова = new BlockPos.Mutable();
        for (int y = зона.низ(); y <= верхНог; ++y) {
            for (int x = x0; x <= x1; ++x) {
                for (int z = z0; z <= z1; ++z) {
                    if (!HomeGuess.внутри(зона, (double)x + 0.5, (double)z + 0.5)) continue;
                    long к = BlockPos.asLong((int)x, (int)y, (int)z);
                    смотрели.add(к);
                    очередь.enqueue(к);
                }
            }
        }
        while (!очередь.isEmpty() && смотрели.size() < 16384) {
            long к = очередь.dequeueLong();
            int x = BlockPos.unpackLongX((long)к);
            int y = BlockPos.unpackLongY((long)к);
            int z = BlockPos.unpackLongZ((long)к);
            if (level.getChunkManager().getWorldChunk(x >> 4, z >> 4) == null) continue;
            голова.set(x, y + 1, z);
            if (!HomeGuess.форма(level, (BlockPos)голова).isEmpty()) continue;
            boolean подСводом = HomeGuess.свод(level, (BlockPos)голова);
            int удары = HomeGuess.окружена(level, зона, (BlockPos)голова, ничьи, дырявая && подСводом ? 1 : 0);
            if (удары < 0 && !подСводом) continue;
            for (Direction вбок : Direction.Type.HORIZONTAL) {
                int nz;
                int nx = x + вбок.getOffsetX();
                if (!HomeGuess.рядом(зона, (double)nx + 0.5, (double)(nz = z + вбок.getOffsetZ()) + 0.5, 5)) continue;
                for (int ny = Math.max(зона.низ(), y - 1); ny <= Math.min(верхНог, y + 1); ++ny) {
                    long сосед = BlockPos.asLong((int)nx, (int)ny, (int)nz);
                    if (!смотрели.add(сосед)) continue;
                    очередь.enqueue(сосед);
                }
            }
            BlockPos ноги = new BlockPos(x, y, z);
            BlockState state = HomeGuess.блок(level, ноги);
            if (!HomeGuess.встать(level, ноги) || Terrain.wet(state) || !Terrain.standable((BlockView)level, ноги, рост, state)) continue;
            (удары < 0 ? проходы : места).add(ноги);
        }
        if (места.isEmpty() || проходы.isEmpty()) {
            return места;
        }
        int мx0 = Integer.MAX_VALUE;
        int мx1 = Integer.MIN_VALUE;
        int мy0 = Integer.MAX_VALUE;
        int мy1 = Integer.MIN_VALUE;
        int мz0 = Integer.MAX_VALUE;
        int мz1 = Integer.MIN_VALUE;
        for (BlockPos p : места) {
            мx0 = Math.min(мx0, p.getX());
            мx1 = Math.max(мx1, p.getX());
            мy0 = Math.min(мy0, p.getY());
            мy1 = Math.max(мy1, p.getY());
            мz0 = Math.min(мz0, p.getZ());
            мz1 = Math.max(мz1, p.getZ());
        }
        for (BlockPos p : проходы) {
            if (p.getX() < мx0 || p.getX() > мx1 || p.getY() < мy0 || p.getY() > мy1 || p.getZ() < мz0 || p.getZ() > мz1) continue;
            места.add(p);
        }
        return места;
    }

    static boolean пройти(ServerWorld level, BlockPos ноги, BlockPos голова) {
        boolean головаДа;
        Block н = HomeGuess.блок(level, ноги).getBlock();
        Block г = HomeGuess.блок(level, голова).getBlock();
        boolean bl = головаДа = г instanceof DoorBlock || HomeGuess.форма(level, голова).isEmpty();
        if (н instanceof DoorBlock || н instanceof FenceGateBlock) {
            return головаДа;
        }
        VoxelShape низ = HomeGuess.форма(level, ноги);
        if (!низ.isEmpty()) {
            return низ.getMax(Direction.Axis.Y) <= 0.5 && головаДа;
        }
        return !HomeGuess.форма(level, ноги.down()).isEmpty() && головаДа;
    }

    static boolean встать(ServerWorld level, BlockPos ноги) {
        VoxelShape низ = HomeGuess.форма(level, ноги);
        return низ.isEmpty() || низ.getMax(Direction.Axis.Y) <= 0.5;
    }

    static int окружена(ServerWorld level, Zones.Зона зона, BlockPos клетка, LongOpenHashSet клетки, int допуск) {
        int природных = 0;
        int чужих = 0;
        int мимо = 0;
        for (Direction сторона : Direction.Type.HORIZONTAL) {
            BlockPos.Mutable луч = клетка.mutableCopy();
            boolean упёрся = false;
            for (int шаг = 0; шаг < 256; ++шаг) {
                луч.move(сторона);
                if (!HomeGuess.рядом(зона, (double)луч.getX() + 0.5, (double)луч.getZ() + 0.5, 5)) break;
                if (!HomeGuess.твёрдое(level, (BlockPos)луч)) continue;
                упёрся = true;
                if (клетки.contains(луч.asLong())) break;
                ++природных;
                if (HomeGuess.природа(HomeGuess.блок(level, (BlockPos)луч))) break;
                ++чужих;
                break;
            }
            if (упёрся || ++мимо <= допуск) continue;
            return -1;
        }
        return природных + 8 * чужих;
    }

    public static boolean природа(BlockState state) {
        return state.isIn(BlockTags.BASE_STONE_OVERWORLD) || state.isIn(BlockTags.BASE_STONE_NETHER) || state.isIn(BlockTags.SHOVEL_MINEABLE) || state.isIn(BlockTags.COAL_ORES) || state.isIn(BlockTags.IRON_ORES) || state.isIn(BlockTags.COPPER_ORES) || state.isIn(BlockTags.GOLD_ORES) || state.isIn(BlockTags.REDSTONE_ORES) || state.isIn(BlockTags.LAPIS_ORES) || state.isIn(BlockTags.DIAMOND_ORES) || state.isIn(BlockTags.EMERALD_ORES) || state.isOf(Blocks.SANDSTONE) || state.isOf(Blocks.RED_SANDSTONE) || state.isOf(Blocks.OBSIDIAN) || state.isOf(Blocks.BEDROCK) || state.isOf(Blocks.CALCITE) || state.isOf(Blocks.DRIPSTONE_BLOCK) || state.isOf(Blocks.AMETHYST_BLOCK) || state.isOf(Blocks.MOSS_BLOCK) || state.isOf(Blocks.ICE) || state.isOf(Blocks.PACKED_ICE) || state.isOf(Blocks.BLUE_ICE);
    }

    static boolean крыша(ServerWorld level, Zones.Зона зона, BlockPos голова, LongOpenHashSet клетки) {
        BlockPos.Mutable луч = голова.mutableCopy();
        int доСвода = голова.getY() + 3;
        for (int y = голова.getY() + 1; y <= Math.max(зона.верх(), доСвода); ++y) {
            луч.setY(y);
            if (!HomeGuess.твёрдое(level, (BlockPos)луч) || y > зона.верх() && (клетки.contains(луч.asLong()) || y > доСвода)) continue;
            return true;
        }
        return false;
    }

    static boolean рядом(Zones.Зона зона, double px, double pz, int радиус) {
        if (HomeGuess.внутри(зона, px, pz)) {
            return true;
        }
        double[] x = зона.x();
        double[] z = зона.z();
        int n = x.length;
        double ближе = Double.MAX_VALUE;
        for (int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            double dx = x[j] - x[i];
            double dz = z[j] - z[i];
            double длина = dx * dx + dz * dz;
            double t = длина == 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, ((px - x[i]) * dx + (pz - z[i]) * dz) / длина));
            double qx = x[i] + t * dx - px;
            double qz = z[i] + t * dz - pz;
            ближе = Math.min(ближе, qx * qx + qz * qz);
        }
        return ближе <= (double)(радиус * радиус);
    }

    static BlockState блок(ServerWorld level, BlockPos pos) {
        WorldChunk кусок = level.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
        return кусок == null ? Blocks.AIR.getDefaultState() : кусок.getBlockState(pos);
    }

    static VoxelShape форма(ServerWorld level, BlockPos pos) {
        return HomeGuess.блок(level, pos).getCollisionShape((BlockView)level, pos);
    }

    private static boolean твёрдое(ServerWorld level, BlockPos pos) {
        return !HomeGuess.форма(level, pos).isEmpty();
    }

    static boolean свод(ServerWorld level, BlockPos голова) {
        BlockPos.Mutable луч = голова.mutableCopy();
        for (int i = 1; i <= 3; ++i) {
            луч.setY(голова.getY() + i);
            if (!HomeGuess.твёрдое(level, (BlockPos)луч)) continue;
            return true;
        }
        return false;
    }

    static boolean печь(BlockState state) {
        return state.getBlock() instanceof AbstractFurnaceBlock;
    }

    static boolean рабочий(BlockState state) {
        return state.isOf(Blocks.CRAFTING_TABLE) || state.getBlock() instanceof AbstractFurnaceBlock || state.isOf(Blocks.ANVIL) || state.isOf(Blocks.CHIPPED_ANVIL) || state.isOf(Blocks.DAMAGED_ANVIL) || state.isOf(Blocks.SMITHING_TABLE) || state.isOf(Blocks.STONECUTTER) || state.isOf(Blocks.LOOM) || state.isOf(Blocks.CARTOGRAPHY_TABLE) || state.isOf(Blocks.FLETCHING_TABLE) || state.isOf(Blocks.BREWING_STAND) || state.isOf(Blocks.ENCHANTING_TABLE) || state.isOf(Blocks.GRINDSTONE);
    }

    public static boolean внутри(Zones.Зона зона, double px, double pz) {
        double[] x = зона.x();
        double[] z = зона.z();
        int n = x.length;
        for (int i = 0; i < n; ++i) {
            int j = (i + 1) % n;
            if (!((x[j] - x[i]) * (pz - z[i]) - (z[j] - z[i]) * (px - x[i]) < -1.0E-9)) continue;
            return false;
        }
        return true;
    }

    static double мин(double[] a) {
        double m = Double.MAX_VALUE;
        for (double v : a) {
            m = Math.min(m, v);
        }
        return m;
    }

    static double макс(double[] a) {
        double m = -1.7976931348623157E308;
        for (double v : a) {
            m = Math.max(m, v);
        }
        return m;
    }

    public static enum Ступень {
        ПОСТРОЙКА("просто постройка", 0.0),
        ВРЕМЯНКА("времянка", 0.2),
        ПОЧТИ_ДОМ("почти дом", 0.5),
        ДОМ("дом", 0.8);

        public final String слово;
        public final double от;

        private Ступень(String слово, double от) {
            this.слово = слово;
            this.от = от;
        }
    }

    public static enum Улика {
        СТЕНЫ("стены", 0.0),
        КОРОБКА("коробка", 0.69),
        КРЫША("крыша", 0.62),
        ДВЕРЬ("дверь", 0.45),
        ОКНА("окна", 0.52),
        КРОВАТЬ("кровать", 1.0),
        СУНДУКИ("сундуки", 0.79),
        ВЕЩИ("вещи в сундуках", 0.06),
        ВЕРСТАК("верстак", 0.515),
        ПЕЧЬ("печь", 0.515),
        СВЕТ("свет", 0.26),
        ДЕКОР("декор", 0.72),
        ТЕСНО("тесно", -0.31),
        ЗАМУРОВАНО("замуровано", -0.83),
        НОЧУЕТ("ночует тут", 1.5);

        public final String слово;
        public final double вес;

        private Улика(String слово, double вес) {
            this.слово = слово;
            this.вес = вес;
        }

        public int бит() {
            return 1 << this.ordinal();
        }
    }

    public static enum Материал {
        ПОДРУЧНОЕ("подручное", -0.74),
        КАМЕНЬ("камень", -0.08),
        ДЕРЕВО("дерево", 0.0),
        ОБРАБОТАННОЕ("обработанное", 0.53);

        public final String слово;
        public final double вес;

        private Материал(String слово, double вес) {
            this.слово = слово;
            this.вес = вес;
        }
    }

    public record Признаки(int улики, float[] доли, int площадь, float природные, float обжито, float чужие) {
        public boolean есть(Улика у) {
            return (this.улики & у.бит()) != 0;
        }

        public float доля(Материал м) {
            return this.доли[м.ordinal()];
        }
    }

    public record Оценка(Zones.Зона зона, Признаки признаки, double вероятность) {
        public int улики() {
            return this.признаки.улики();
        }

        public Ступень ступень() {
            return HomeGuess.ступень(this.вероятность);
        }

        public boolean дом() {
            return this.ступень() == Ступень.ДОМ;
        }

        public boolean есть(Улика у) {
            return this.признаки.есть(у);
        }

        public String словами() {
            return HomeGuess.словами(this.улики());
        }

        public String материалом() {
            return HomeGuess.материалом(this.признаки.доли());
        }
    }
}

