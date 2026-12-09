/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.diary;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.structure.Structure;

public final class Where {
    static final int ПОД_ЗЕМЛЁЙ = 4;
    static final int ПЕЩЕРА = 150;
    static final int УЩЕЛЬЕ = 8;
    static final int ВОЗДУХ_ДАЛЬ = 8;
    static final int ВОЗДУХА_НЕ_БОЛЬШЕ = 2000;
    static final int ЯМА_ВЫШЕ = 2;
    static final int ЯМА_ДАЛЬ = 3;
    static final int ЯМА_СТОРОН = 7;
    static final int ВОДА_ДАЛЬ = 4;
    static final int ОТКРЫТАЯ_ДАЛЬ = 8;
    static final int ОТКРЫТАЯ_ВНИЗ = 20;
    static final int ЛУЖА = 12;
    static final int ПРУД = 250;
    static final int ВОДЫ_НЕ_БОЛЬШЕ = 400;
    static final int ШАХТА_ГЛУБЖЕ = 5;
    static final int ШАХТА_КРЫША = 3;
    private static final Map<ServerWorld, EnumMap<Heightmap.Type, Long2IntOpenHashMap>> РЕЛЬЕФ = new WeakHashMap<ServerWorld, EnumMap<Heightmap.Type, Long2IntOpenHashMap>>();
    static final int КРЫША_ДАЛЬ = 64;

    private Where() {
    }

    public static String словами(ServerWorld мир, BlockPos ноги) {
        return Where.разобрать(мир, ноги).словами();
    }

    public static Место разобрать(ServerWorld мир, BlockPos ноги) {
        int крыша = Where.крыша(мир, ноги);
        int рельеф = Where.рельеф(мир, ноги.getX(), ноги.getZ(), Heightmap.Type.WORLD_SURFACE_WG);
        int ниже = рельеф - ноги.getY();
        RegistryEntry<Biome> биом = мир.getBiome(ноги);
        String имяБиома = биом.getKey().map(к -> к.getValue().getPath()).orElse("?");
        String вВоде = Where.вВоде(мир, ноги);
        if (Where.постройка(мир, ноги, (TagKey<Structure>)StructureTags.MINESHAFT)) {
            return new Место((String)(вВоде.isEmpty() ? "в заброшенной шахте" : вВоде + ", в заброшенной шахте"), имяБиома, крыша, ниже, 0, 0, 0);
        }
        if (крыша > 0) {
            if (ниже >= 4) {
                int воздуха = Where.залить(мир, ноги, 2000, клетка -> Math.abs(клетка.getX() - ноги.getX()) <= 8 && Math.abs(клетка.getY() - ноги.getY()) <= 8 && Math.abs(клетка.getZ() - ноги.getZ()) <= 8 && мир.getBlockState(клетка).isAir());
                String подЗемлёй = Where.подземный((RegistryEntry<Biome>)биом) || воздуха >= 150 ? "в пещере" : "под землёй";
                return new Место((String)(вВоде.isEmpty() ? подЗемлёй : вВоде + ", " + подЗемлёй), имяБиома, крыша, ниже, воздуха, 0, 0);
            }
            ArrayList<String> части = new ArrayList<String>();
            части.add("под крышей");
            if (!вВоде.isEmpty()) {
                части.add(вВоде);
            }
            Where.сверху(мир, ноги, (RegistryEntry<Biome>)биом, части, !вВоде.isEmpty());
            return new Место(String.join((CharSequence)", ", части), имяБиома, крыша, ниже, 0, 0, 0);
        }
        ArrayList<String> части = new ArrayList<String>();
        if (!вВоде.isEmpty()) {
            части.add(вВоде);
            Where.сверху(мир, ноги, (RegistryEntry<Biome>)биом, части, true);
            return new Место(String.join((CharSequence)", ", части), имяБиома, крыша, ниже, 0, 0, 0);
        }
        int яма = Where.яма(мир, ноги);
        if (яма >= 7) {
            части.add("в яме");
        } else if (ниже >= 8) {
            части.add("в ущелье");
        }
        int воды = Where.сверху(мир, ноги, (RegistryEntry<Biome>)биом, части, false);
        return new Место(String.join((CharSequence)", ", части), имяБиома, крыша, ниже, 0, воды, яма);
    }

    private static String вВоде(ServerWorld мир, BlockPos ноги) {
        if (!мир.getFluidState(ноги).isIn(FluidTags.WATER)) {
            return "";
        }
        int воды = Where.залить(мир, ноги, 400, где -> мир.getFluidState(где).isIn(FluidTags.WATER));
        RegistryEntry<net.minecraft.world.biome.Biome> чья = мир.getBiome(ноги);
        String где2 = воды < 12 ? "в луже" : (воды < 250 ? "в пруду" : (чья.isIn(BiomeTags.IS_OCEAN) || чья.isIn(BiomeTags.IS_BEACH) || чья.matchesKey(BiomeKeys.STONY_SHORE) ? "в море" : (чья.isIn(BiomeTags.IS_RIVER) ? "в реке" : "в озере")));
        return мир.getFluidState(ноги.up()).isIn(FluidTags.WATER) ? "под водой, " + где2 : где2;
    }

    private static int сверху(ServerWorld мир, BlockPos ноги, RegistryEntry<Biome> биом, List<String> части, boolean вВоде) {
        String край;
        if (Where.постройка(мир, ноги, (TagKey<Structure>)StructureTags.VILLAGE)) {
            части.add("в деревне");
        }
        if (!((край = Where.край(биом)).isEmpty() || вВоде && Where.водный(биом))) {
            части.add(край);
        }
        if (вВоде || Where.водный(биом)) {
            return 0;
        }
        BlockPos вода = Where.вода(мир, ноги);
        if (вода == null) {
            return 0;
        }
        int воды = Where.залить(мир, вода, 400, где -> мир.getFluidState(где).isIn(FluidTags.WATER));
        if (воды < 12) {
            части.add("у лужи");
        } else if (воды < 250) {
            части.add("у пруда");
        } else {
            RegistryEntry<net.minecraft.world.biome.Biome> чья = мир.getBiome(вода);
            части.add(чья.isIn(BiomeTags.IS_OCEAN) || чья.isIn(BiomeTags.IS_BEACH) ? "у моря" : (чья.isIn(BiomeTags.IS_RIVER) ? "у реки" : "у озера"));
        }
        return воды;
    }

    static String край(RegistryEntry<Biome> биом) {
        if (биом.isIn(BiomeTags.IS_RIVER)) {
            return "у реки";
        }
        if (биом.isIn(BiomeTags.IS_BEACH) || биом.matchesKey(BiomeKeys.STONY_SHORE)) {
            return "на берегу";
        }
        if (биом.isIn(BiomeTags.IS_OCEAN)) {
            return "у моря";
        }
        if (биом.matchesKey(BiomeKeys.SWAMP) || биом.matchesKey(BiomeKeys.MANGROVE_SWAMP)) {
            return "на болоте";
        }
        if (Where.подземный(биом)) {
            return "в пещере";
        }
        if (биом.matchesKey(BiomeKeys.MUSHROOM_FIELDS)) {
            return "на грибном острове";
        }
        if (биом.matchesKey(BiomeKeys.DESERT)) {
            return "в пустыне";
        }
        if (биом.isIn(BiomeTags.IS_BADLANDS)) {
            return "в пустоши";
        }
        if (биом.isIn(BiomeTags.IS_JUNGLE)) {
            return "в джунглях";
        }
        if (биом.isIn(BiomeTags.IS_SAVANNA)) {
            return "в саванне";
        }
        if (биом.matchesKey(BiomeKeys.CHERRY_GROVE)) {
            return "в вишнёвой роще";
        }
        if (биом.matchesKey(BiomeKeys.MEADOW)) {
            return "на лугу";
        }
        if (биом.isIn(BiomeTags.IS_MOUNTAIN)) {
            return "в горах";
        }
        if (биом.isIn(BiomeTags.IS_TAIGA)) {
            return "в тайге";
        }
        if (биом.isIn(BiomeTags.IS_FOREST)) {
            return "в лесу";
        }
        if (биом.isIn(BiomeTags.IS_HILL)) {
            return "на холмах";
        }
        if (биом.matchesKey(BiomeKeys.SNOWY_PLAINS) || биом.matchesKey(BiomeKeys.ICE_SPIKES)) {
            return "на снежной равнине";
        }
        if (биом.matchesKey(BiomeKeys.PLAINS) || биом.matchesKey(BiomeKeys.SUNFLOWER_PLAINS)) {
            return "в поле";
        }
        return "";
    }

    private static boolean водный(RegistryEntry<Biome> биом) {
        return биом.isIn(BiomeTags.IS_RIVER) || биом.isIn(BiomeTags.IS_BEACH) || биом.matchesKey(BiomeKeys.STONY_SHORE) || биом.isIn(BiomeTags.IS_OCEAN);
    }

    private static boolean подземный(RegistryEntry<Biome> биом) {
        return биом.matchesKey(BiomeKeys.DRIPSTONE_CAVES) || биом.matchesKey(BiomeKeys.LUSH_CAVES) || биом.matchesKey(BiomeKeys.DEEP_DARK);
    }

    private static boolean постройка(ServerWorld мир, BlockPos ноги, TagKey<Structure> род) {
        return мир.getStructureAccessor().getStructureContaining(ноги, род).hasChildren();
    }

    public static boolean вШахте(ServerWorld мир, BlockPos ноги) {
        return Where.подЗемлёй(мир, ноги) || мир.getDimension().hasSkyLight() && Where.постройка(мир, ноги, (TagKey<Structure>)StructureTags.MINESHAFT);
    }

    public static boolean подЗемлёй(ServerWorld мир, BlockPos ноги) {
        if (!мир.getDimension().hasSkyLight()) {
            return false;
        }
        int ниже = Where.нижеРельефа(мир, ноги);
        return ниже >= 8 || ниже >= 5 && Where.крыша(мир, ноги) >= 3;
    }

    public static int нижеРельефа(ServerWorld мир, BlockPos ноги) {
        return Where.рельеф(мир, ноги.getX(), ноги.getZ(), Heightmap.Type.OCEAN_FLOOR_WG) - ноги.getY();
    }

    public static synchronized int рельеф(ServerWorld мир, int x, int z, Heightmap.Type тип) {
        long клетка;
        Long2IntOpenHashMap карта = РЕЛЬЕФ.computeIfAbsent(мир, м -> new EnumMap<Heightmap.Type, Long2IntOpenHashMap>(Heightmap.Type.class)).computeIfAbsent(тип, т -> {
            Long2IntOpenHashMap к = new Long2IntOpenHashMap();
            к.defaultReturnValue(Integer.MIN_VALUE);
            return к;
        });
        int y = карта.get(клетка = (long)x << 32 | (long)z & 0xFFFFFFFFL);
        if (y == Integer.MIN_VALUE) {
            y = мир.getChunkManager().getChunkGenerator().getHeight(x, z, тип, (HeightLimitView)мир, мир.getChunkManager().getNoiseConfig());
            карта.put(клетка, y);
        }
        return y;
    }

    public static boolean подКрышей(ServerWorld мир, BlockPos ноги) {
        return Where.крыша(мир, ноги) > 0;
    }

    private static int крыша(ServerWorld мир, BlockPos ноги) {
        int верх = Math.min(мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ноги.getX(), ноги.getZ()), ноги.getY() + 2 + 64);
        int твёрдых = 0;
        BlockPos.Mutable клетка = new BlockPos.Mutable();
        for (int y = ноги.getY() + 2; y < верх; ++y) {
            BlockState блок = мир.getBlockState((BlockPos)клетка.set(ноги.getX(), y, ноги.getZ()));
            if (!Heightmap.Type.OCEAN_FLOOR.getBlockPredicate().test(блок) || блок.getBlock() instanceof LeavesBlock) continue;
            ++твёрдых;
        }
        return твёрдых;
    }

    private static int яма(ServerWorld мир, BlockPos ноги) {
        int выше = 0;
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                boolean рельеф;
                if (dx == 0 && dz == 0) continue;
                int x = ноги.getX() + dx * 3;
                int z = ноги.getZ() + dz * 3;
                if (!мир.isChunkLoaded(x >> 4, z >> 4)) continue;
                boolean стоит = мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) >= ноги.getY() + 2;
                boolean bl = рельеф = Where.рельеф(мир, x, z, Heightmap.Type.WORLD_SURFACE_WG) >= ноги.getY() + 2;
                if (!стоит || !рельеф) continue;
                ++выше;
            }
        }
        return выше;
    }

    private static BlockPos вода(ServerWorld мир, BlockPos ноги) {
        for (BlockPos клетка : BlockPos.iterateOutwards((BlockPos)ноги, (int)4, (int)2, (int)4)) {
            if (!мир.isChunkLoaded(клетка.getX() >> 4, клетка.getZ() >> 4) || !мир.getFluidState(клетка).isIn(FluidTags.WATER)) continue;
            return клетка.toImmutable();
        }
        return Where.открытаяВода(мир, ноги);
    }

    private static BlockPos открытаяВода(ServerWorld мир, BlockPos ноги) {
        BlockPos ближняя = null;
        double ближе = Double.MAX_VALUE;
        for (int dx = -8; dx <= 8; ++dx) {
            for (int dz = -8; dz <= 8; ++dz) {
                double даль;
                BlockPos верх;
                if (dx * dx + dz * dz > 64) continue;
                int x = ноги.getX() + dx;
                int z = ноги.getZ() + dz;
                if (!мир.isChunkLoaded(x >> 4, z >> 4) || (верх = new BlockPos(x, мир.getTopY(Heightmap.Type.WORLD_SURFACE, x, z) - 1, z)).getY() < ноги.getY() - 20 || верх.getY() > ноги.getY() + 2 || !мир.getFluidState(верх).isIn(FluidTags.WATER) || !((даль = верх.getSquaredDistance((Vec3i)ноги)) < ближе)) continue;
                ближняя = верх;
                ближе = даль;
            }
        }
        return ближняя;
    }

    private static int залить(ServerWorld мир, BlockPos начало, int предел, Predicate<BlockPos> годится) {
        HashSet<BlockPos> было = new HashSet<BlockPos>();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        очередь.add(начало);
        было.add(начало);
        int сколько = 0;
        while (!очередь.isEmpty() && сколько < предел) {
            BlockPos клетка = (BlockPos)очередь.poll();
            if (!мир.isChunkLoaded(клетка.getX() >> 4, клетка.getZ() >> 4) || !годится.test(клетка)) continue;
            ++сколько;
            for (Direction куда : Direction.values()) {
                BlockPos рядом = клетка.offset(куда);
                if (!было.add(рядом)) continue;
                очередь.add(рядом);
            }
        }
        return сколько;
    }

    public record Место(String словами, String биом, int крыша, int ниже, int воздуха, int воды, int яма) {
    }
}

