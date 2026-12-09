/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.perception;

import java.util.HashMap;
import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

public final class Weather {
    public static volatile Biome.Precipitation навязано;
    public static final int ДАЛЬ = 32;
    static final int ОСМОТР = 20;
    private Сводка сейчас = Сводка.ЯСНО;
    private Столб вокруг;
    private int доОсмотра;

    public void tick(BoryaEntity who) {
        World мир = who.getWorld();
        BlockPos ноги = who.getBlockPos();
        if (--this.доОсмотра <= 0) {
            this.доОсмотра = 20;
            this.вокруг = Weather.ближний(мир, ноги);
        }
        this.сейчас = Weather.оценить(мир, ноги, Weather.голова(who), this.вокруг);
    }

    public Сводка сейчас() {
        return this.сейчас;
    }

    public boolean снаружиДождь() {
        Осадки что = this.сейчас.что();
        Где где = this.сейчас.где();
        return !(что != Осадки.ДОЖДЬ && что != Осадки.ГРОЗА || где != Где.НА_НЁМ && где != Где.УКРЫТ);
    }

    public boolean вУкрытии() {
        return this.снаружиДождь() && this.сейчас.где() == Где.УКРЫТ;
    }

    public boolean вСухомУДождя() {
        Осадки что = this.сейчас.что();
        return this.вУкрытии() || (что == Осадки.ДОЖДЬ || что == Осадки.ГРОЗА) && this.сейчас.где() == Где.РЯДОМ;
    }

    /**
     * Live local rain, even when the companion has already found a roof.
     * Outdoor jobs must not start again merely because he is currently dry.
     * No nearby-column scan, and no global ban in snowy/dry biomes or dimensions.
     */
    public static boolean rainInArea(BoryaEntity who) {
        World world = who.getWorld();
        if (!бываетПогода(world) || !world.isRaining()) return false;
        BlockPos feet = who.getBlockPos();
        BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, feet);
        BlockPos exposed = top.getY() > feet.getY() ? top : feet;
        return world.getBiome(exposed).value().getPrecipitation(exposed) == Biome.Precipitation.RAIN;
    }

    public static BlockPos голова(BoryaEntity who) {
        BlockPos ноги = who.getBlockPos();
        return BlockPos.ofFloored((double)ноги.getX(), (double)who.getBoundingBox().maxY, (double)ноги.getZ());
    }

    public static Сводка оценить(World мир, BlockPos ноги, BlockPos голова) {
        return Weather.оценить(мир, ноги, голова, Weather.ближний(мир, ноги));
    }

    private static Сводка оценить(World мир, BlockPos ноги, BlockPos голова, Столб вокруг) {
        if (!Weather.бываетПогода(мир) || !мир.isRaining()) {
            return Сводка.ЯСНО;
        }
        Biome.Precipitation наНогах = Weather.падает(мир, ноги);
        Biome.Precipitation наГолове = Weather.падает(мир, голова);
        Biome.Precipitation наНём = наНогах == Biome.Precipitation.RAIN || наГолове == Biome.Precipitation.RAIN ? Biome.Precipitation.RAIN : (наНогах != Biome.Precipitation.NONE ? наНогах : наГолове);
        if (наНём != Biome.Precipitation.NONE) {
            return new Сводка(Weather.осадки(мир, наНём), Где.НА_НЁМ, Крыша.НЕТ, 0.0);
        }
        BlockPos верх = мир.getTopPosition(Heightmap.Type.MOTION_BLOCKING, ноги);
        Biome.Precipitation тут = верх.getY() > ноги.getY() ? ((Biome)мир.getBiome(верх).value()).getPrecipitation(верх) : Biome.Precipitation.NONE;
        double доВерха = верх.getY() - ноги.getY();
        if (тут != Biome.Precipitation.NONE && (доВерха <= 32.0 || вокруг != null)) {
            return new Сводка(Weather.осадки(мир, тут), Где.УКРЫТ, Weather.крыша(мир, ноги, голова, верх), доВерха);
        }
        if (тут == Biome.Precipitation.NONE && вокруг != null) {
            return new Сводка(Weather.осадки(мир, вокруг.осадки()), Где.РЯДОМ, Крыша.НЕТ, вокруг.даль());
        }
        return Сводка.ЯСНО;
    }

    private static boolean бываетПогода(World мир) {
        return мир.getDimension().hasSkyLight() && !мир.getDimension().hasCeiling();
    }

    public static Biome.Precipitation падает(World мир, BlockPos где) {
        if (!мир.isRaining() || !мир.isSkyVisible(где) || мир.getTopPosition(Heightmap.Type.MOTION_BLOCKING, где).getY() > где.getY()) {
            return Biome.Precipitation.NONE;
        }
        return ((Biome)мир.getBiome(где).value()).getPrecipitation(где);
    }

    private static Осадки осадки(World мир, Biome.Precipitation что) {
        if (что == Biome.Precipitation.SNOW) {
            return Осадки.СНЕГ;
        }
        return мир.isThundering() ? Осадки.ГРОЗА : Осадки.ДОЖДЬ;
    }

    private static Крыша крыша(World мир, BlockPos ноги, BlockPos голова, BlockPos верх) {
        BlockPos.Mutable где = new BlockPos.Mutable();
        for (int y = Math.max(ноги.getY() + 1, голова.getY()); y < верх.getY(); ++y) {
            BlockState блок = мир.getBlockState((BlockPos)где.set(ноги.getX(), y, ноги.getZ()));
            if (блок.getBlock() instanceof LeavesBlock) {
                return Крыша.ЛИСТВА;
            }
            if (!блок.getFluidState().isEmpty()) {
                return Крыша.ВОДА;
            }
            if (!Heightmap.Type.OCEAN_FLOOR.getBlockPredicate().test(блок)) continue;
            return Крыша.КРЫША;
        }
        return Крыша.КРЫША;
    }

    static Столб ближний(World мир, BlockPos ноги) {
        if (!Weather.бываетПогода(мир) || !мир.isRaining()) {
            return null;
        }
        Столб лучший = null;
        BlockPos.Mutable где = new BlockPos.Mutable();
        HashMap<Long, Biome.Precipitation> кусочки = new HashMap<Long, Biome.Precipitation>();
        for (int dx = -32; dx <= 32; ++dx) {
            for (int dz = -32; dz <= 32; ++dz) {
                int y;
                int dy;
                double даль;
                int z;
                int x;
                if (dx * dx + dz * dz > 1024 || !мир.isChunkLoaded((x = ноги.getX() + dx) >> 4, (z = ноги.getZ() + dz) >> 4) || (даль = Math.sqrt(dx * dx + dz * dz + (dy = (y = мир.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z)) - ноги.getY()) * dy)) > 32.0 || лучший != null && даль >= лучший.даль()) continue;
                где.set(x, y, z);
                Biome.Precipitation что = кусочки.computeIfAbsent(BlockPos.asLong((int)(x >> 2), (int)(y >> 2), (int)(z >> 2)), к -> ((Biome)мир.getBiomeForNoiseGen(x >> 2, y >> 2, z >> 2).value()).getPrecipitation((BlockPos)где));
                if (что == Biome.Precipitation.NONE) continue;
                лучший = new Столб(где.toImmutable(), что, даль);
            }
        }
        return лучший;
    }

    public record Сводка(Осадки что, Где где, Крыша чем, double даль) {
        public static final Сводка ЯСНО = new Сводка(Осадки.ЯСНО, Где.НЕТ, Крыша.НЕТ, -1.0);

        public String словами() {
            return switch (this.где.ordinal()) {
                default -> throw new MatchException(null, null);
                case 0 -> this.что.слово;
                case 1 -> this.что.слово + ", " + this.где.слово;
                case 2 -> this.что.слово + ", " + this.где.слово + " " + this.чем.слово;
                case 3 -> String.format(Locale.ROOT, "%s рядом, %.0f бл", this.что.слово, this.даль);
            };
        }

        public boolean тоЖе(Сводка другая) {
            return this.что == другая.что && this.где == другая.где && this.чем == другая.чем;
        }
    }

    record Столб(BlockPos верх, Biome.Precipitation осадки, double даль) {
    }

    public static enum Осадки {
        ЯСНО("ясно"),
        ДОЖДЬ("дождь"),
        ГРОЗА("гроза"),
        СНЕГ("снег");

        public final String слово;

        private Осадки(String слово) {
            this.слово = слово;
        }
    }

    public static enum Где {
        НЕТ(""),
        НА_НЁМ("льёт на меня"),
        УКРЫТ("в укрытии"),
        РЯДОМ("рядом");

        public final String слово;

        private Где(String слово) {
            this.слово = слово;
        }
    }

    public static enum Крыша {
        НЕТ(""),
        КРЫША("крышей"),
        ЛИСТВА("листвой"),
        ВОДА("водой");

        public final String слово;

        private Крыша(String слово) {
            this.слово = слово;
        }
    }
}

