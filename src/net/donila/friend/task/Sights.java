/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Threat;
import net.minecraft.block.AbstractChestBlock;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AbstractTorchBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Sights {
    private static final int LIMIT = 256;
    static final double ПОЛЕ = 60.0;
    private static final double НЕБО_ДАЛЬ = 96.0;
    private static final int ЯРКО = 10;
    private static final int ПРИМЕТ_ВИДА = 12;

    private Sights() {
    }

    static boolean живое(Entity кто) {
        return кто.isAlive() && (кто instanceof AnimalEntity || Lines.знаем(кто)) && !Threat.угроза(кто) && !Lines.боится(кто);
    }

    static boolean видно(Entity who, Entity кого) {
        return Sights.видно(who, who.getEyePos(), кого);
    }

    public static boolean видитТебя(Entity who, Entity ты) {
        return Sights.видно(who, ты);
    }

    static BlockPos откудаВидно(BoryaEntity who, Entity ты) {
        return Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), ты.getBlockPos(), 2, 4, 4, 3, who.getBlockPos(), who.getHeight(), место -> Sights.видноОттуда((Entity)who, место, ты));
    }

    public static boolean передГлазами(Entity who, Vec3d точка) {
        Vec3d до = точка.subtract(who.getEyePos());
        double длина = до.length();
        if (длина < 0.01) {
            return true;
        }
        return Vec3d.fromPolar(who.getPitch(),who.getHeadYaw()).dotProduct(до) / длина >= Math.cos(Math.toRadians(ПОЛЕ));
    }

    static boolean видит(Entity who, Entity кого) {
        return Sights.передГлазами(who, кого.getBoundingBox().getCenter()) && Sights.видно(who, кого);
    }

    static boolean видитЧасть(Entity who, Entity кого) {
        if (кого.getWorld() != who.getWorld()) {
            return false;
        }
        Vec3d глаза = who.getEyePos();
        for (Vec3d точка : Sights.точки(кого.getBoundingBox())) {
            if (!Sights.передГлазами(who, точка) || !Sights.видноТочку(who, глаза, точка)) continue;
            return true;
        }
        return false;
    }

    static boolean видноЧасть(Entity who, Entity кого) {
        if (кого.getWorld() != who.getWorld()) {
            return false;
        }
        Vec3d глаза = who.getEyePos();
        for (Vec3d точка : Sights.точки(кого.getBoundingBox())) {
            if (!Sights.видноТочку(who, глаза, точка)) continue;
            return true;
        }
        return false;
    }

    static boolean видитЧастьСпереди(Entity who, Entity кого) {
        if (кого.getWorld() != who.getWorld()) {
            return false;
        }
        Vec3d глаза = who.getEyePos();
        double смотритX = -Math.sin(Math.toRadians(who.getHeadYaw()));
        double смотритZ = Math.cos(Math.toRadians(who.getHeadYaw()));
        for (Vec3d точка : Sights.точки(кого.getBoundingBox())) {
            double dx = точка.x - глаза.x;
            double dz = точка.z - глаза.z;
            boolean спереди = dx * dx + dz * dz < 1.0E-4 || смотритX * dx + смотритZ * dz >= 0.0;
            if (!спереди || !Sights.видноТочку(who, глаза, точка)) continue;
            return true;
        }
        return false;
    }

    private static List<Vec3d> точки(Box коробка) {
        Box внутри = коробка.contract(0.1);
        Vec3d середина = коробка.getCenter();
        ArrayList<Vec3d> точки = new ArrayList<Vec3d>();
        точки.add(середина);
        точки.add(new Vec3d(середина.x, внутри.maxY, середина.z));
        for (double x : new double[]{внутри.minX, внутри.maxX}) {
            for (double y : new double[]{внутри.minY, внутри.maxY}) {
                for (double z : new double[]{внутри.minZ, внутри.maxZ}) {
                    точки.add(new Vec3d(x, y, z));
                }
            }
        }
        return точки;
    }

    static boolean видитТочку(Entity who, Vec3d точка) {
        return Sights.передГлазами(who, точка) && Sights.видноКлетку(who, BlockPos.ofFloored((Position)точка));
    }

    static boolean видноОттуда(Entity who, BlockPos стоять, Entity кого) {
        return Sights.видно(who, new Vec3d((double)стоять.getX() + 0.5, (double)((float)стоять.getY() + who.getStandingEyeHeight()), (double)стоять.getZ() + 0.5), кого);
    }

    private static boolean видно(Entity who, Vec3d от, Entity кого) {
        if (кого.getWorld() != who.getWorld()) {
            return false;
        }
        return Sights.видноТочку(who, от, кого.getEyePos());
    }

    static boolean видноТочку(Entity who, Vec3d от, Vec3d до) {
        if (от.squaredDistanceTo(до) > 16384.0) {
            return false;
        }
        World мир = who.getWorld();
        Boolean заслонило = (Boolean)BlockView.raycast((Vec3d)от, (Vec3d)до, ShapeContext.of((Entity)who), (тело, клетка) -> {
            if (мир.getChunkManager().getWorldChunk(клетка.getX() >> 4, клетка.getZ() >> 4, false) == null) return Boolean.TRUE;
            BlockState блок = мир.getBlockState(клетка);
            if (Sights.сквозной(блок)) {
                return null;
            }
            return блок.getCameraCollisionShape((BlockView)мир, клетка, тело).raycast(от, до, клетка) != null ? Boolean.TRUE : null;
        }, тело -> Boolean.FALSE);
        return заслонило == false;
    }

    static boolean небоВидно(Entity who, Vec3d куда) {
        return Sights.открыто(who, куда, НЕБО_ДАЛЬ);
    }

    static boolean открыто(Entity who, Vec3d куда, double даль) {
        World мир = who.getWorld();
        Vec3d от = who.getEyePos();
        Vec3d до = от.add(куда.normalize().multiply(даль));
        int верх = мир.getTopY();
        Boolean заслонило = (Boolean)BlockView.raycast((Vec3d)от, (Vec3d)до, ShapeContext.of((Entity)who), (тело, клетка) -> {
            if (клетка.getY() >= верх || !мир.canSetBlock(клетка)) {
                return Boolean.FALSE;
            }
            if (мир.getChunkManager().getWorldChunk(клетка.getX() >> 4, клетка.getZ() >> 4, false) == null) return Boolean.TRUE;
            BlockState блок = мир.getBlockState(клетка);
            if (Sights.сквозной(блок)) {
                return null;
            }
            return блок.getCameraCollisionShape((BlockView)мир, клетка, тело).raycast(от, до, клетка) != null ? Boolean.TRUE : null;
        }, тело -> Boolean.FALSE);
        return заслонило == false;
    }

    static double открытоНа(Entity who, Vec3d куда, double даль) {
        World мир = who.getWorld();
        Vec3d от = who.getEyePos();
        Vec3d до = от.add(куда.normalize().multiply(даль));
        int верх = мир.getTopY();
        return (Double)BlockView.raycast((Vec3d)от, (Vec3d)до, ShapeContext.of((Entity)who), (тело, клетка) -> {
            if (клетка.getY() >= верх || !мир.canSetBlock(клетка)) {
                return даль;
            }
            if (мир.getChunkManager().getWorldChunk(клетка.getX() >> 4, клетка.getZ() >> 4, false) == null) return от.distanceTo(Vec3d.ofCenter(клетка));
            BlockState блок = мир.getBlockState(клетка);
            if (Sights.сквозной(блок)) {
                return null;
            }
            BlockHitResult попал = блок.getCameraCollisionShape((BlockView)мир, клетка, тело).raycast(от, до, клетка);
            return попал != null ? Double.valueOf(попал.getPos().distanceTo(от)) : null;
        }, тело -> даль);
    }

    static boolean видноКлетку(Entity who, BlockPos где) {
        return Sights.видноДоКлетки(who, где, Vec3d.ofCenter((Vec3i)где));
    }

    public static boolean видноВКлетке(Entity who, BlockPos где) {
        Vec3d[] точки;
        Vec3d с = Vec3d.ofCenter((Vec3i)где);
        for (Vec3d точка : точки = new Vec3d[]{с, с.add(0.0, 0.45, 0.0), с.add(0.45, 0.2, 0.0), с.add(-0.45, 0.2, 0.0), с.add(0.0, 0.2, 0.45), с.add(0.0, 0.2, -0.45)}) {
            if (!Sights.видноДоКлетки(who, где, точка)) continue;
            return true;
        }
        return false;
    }

    private static boolean видноДоКлетки(Entity who, BlockPos где, Vec3d до) {
        World мир = who.getWorld();
        Vec3d от = who.getEyePos();
        if (от.squaredDistanceTo(до) > 2304.0) {
            return false;
        }
        Boolean заслонило = (Boolean)BlockView.raycast((Vec3d)от, (Vec3d)до, ShapeContext.of((Entity)who), (тело, клетка) -> {
            if (клетка.equals(где)) {
                return мир.getChunkManager().getWorldChunk(клетка.getX() >> 4, клетка.getZ() >> 4, false) == null;
            }
            if (мир.getChunkManager().getWorldChunk(клетка.getX() >> 4, клетка.getZ() >> 4, false) == null) return Boolean.TRUE;
            BlockState блок = мир.getBlockState(клетка);
            if (Sights.сквозной(блок)) {
                return null;
            }
            return блок.getCameraCollisionShape((BlockView)мир, клетка, тело).raycast(от, до, клетка) != null ? Boolean.TRUE : null;
        }, тело -> Boolean.FALSE);
        return заслонило == false;
    }

    static Примета примета(BlockState state) {
        if (state.isIn(BlockTags.LEAVES)) {
            return Примета.ЛИСТВА;
        }
        if (state.isOf(Blocks.WATER)) {
            return Примета.ВОДА;
        }
        if (state.getLuminance() >= ЯРКО) {
            return Примета.СВЕТ;
        }
        if (state.isIn(BlockTags.SMALL_FLOWERS) || state.isIn(BlockTags.TALL_FLOWERS) || state.isOf(Blocks.RED_MUSHROOM) || state.isOf(Blocks.BROWN_MUSHROOM)) {
            return Примета.ЦВЕТОК;
        }
        if (Sights.руда(state)) {
            return Примета.РУДА;
        }
        return Sights.curious(state) ? Примета.ВЕЩЬ : null;
    }

    private static boolean руда(BlockState state) {
        return state.isIn(BlockTags.COAL_ORES) || state.isIn(BlockTags.IRON_ORES) || state.isIn(BlockTags.COPPER_ORES) || state.isIn(BlockTags.GOLD_ORES) || state.isIn(BlockTags.REDSTONE_ORES) || state.isIn(BlockTags.LAPIS_ORES) || state.isIn(BlockTags.DIAMOND_ORES) || state.isIn(BlockTags.EMERALD_ORES) || state.isOf(Blocks.NETHER_QUARTZ_ORE) || state.isOf(Blocks.ANCIENT_DEBRIS);
    }

    static List<Приметное> приметное(World level, Entity who, int radius, int height, Random жребий) {
        Примета[] все = Примета.values();
        ArrayList<List<Приметное>> по = new ArrayList<List<Приметное>>();
        int[] всего = new int[все.length];
        for (int i = 0; i < все.length; ++i) {
            по.add(new ArrayList<>());
        }
        BlockPos centre = who.getBlockPos();
        int minX = centre.getX() - radius;
        int maxX = centre.getX() + radius;
        int minZ = centre.getZ() - radius;
        int maxZ = centre.getZ() + radius;
        int minY = Math.max(level.getBottomY(), centre.getY() - height);
        int maxY = Math.min(level.getTopY() - 1, centre.getY() + height);
        for (int cx = minX >> 4; cx <= maxX >> 4; ++cx) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; ++cz) {
                WorldChunk worldChunk = level.getChunkManager().getWorldChunk(cx, cz, false);
                if (worldChunk == null) continue;
                for (int sy = minY >> 4; sy <= maxY >> 4; ++sy) {
                    ChunkSection section;
                    int index = worldChunk.sectionCoordToIndex(sy);
                    if (index < 0 || index >= worldChunk.getSectionArray().length || (section = worldChunk.getSection(index)).isEmpty() || !section.hasAny(state -> Sights.примета(state) != null)) continue;
                    int x0 = Math.max(minX, ChunkSectionPos.getBlockCoord((int)cx));
                    int x1 = Math.min(maxX, ChunkSectionPos.getBlockCoord((int)cx) + 15);
                    int y0 = Math.max(minY, ChunkSectionPos.getBlockCoord((int)sy));
                    int y1 = Math.min(maxY, ChunkSectionPos.getBlockCoord((int)sy) + 15);
                    int z0 = Math.max(minZ, ChunkSectionPos.getBlockCoord((int)cz));
                    int z1 = Math.min(maxZ, ChunkSectionPos.getBlockCoord((int)cz) + 15);
                    for (int y = y0; y <= y1; ++y) {
                        for (int x = x0; x <= x1; ++x) {
                            for (int z = z0; z <= z1; ++z) {
                                Примета вид = Sights.примета(section.getBlockState(x & 0xF, y & 0xF, z & 0xF));
                                if (вид == null) continue;
                                int i = вид.ordinal();
                                List<Приметное> взяли = по.get(i);
                                Приметное это = new Приметное(вид, new BlockPos(x, y, z));
                                int n = i;
                                всего[n] = всего[n] + 1;
                                if (взяли.size() < ПРИМЕТ_ВИДА) {
                                    взяли.add(это);
                                    continue;
                                }
                                int куда = жребий.nextInt(всего[i]);
                                if (куда >= ПРИМЕТ_ВИДА) continue;
                                взяли.set(куда, это);
                            }
                        }
                    }
                }
            }
        }
        ArrayList<Приметное> вышло = new ArrayList<Приметное>();
        for (List<Приметное> list : по) {
            вышло.addAll(list);
        }
        return вышло;
    }

    static boolean сквозной(BlockState блок) {
        Block b = блок.getBlock();
        return b instanceof TransparentBlock || b instanceof PaneBlock || b instanceof FenceBlock || b instanceof FenceGateBlock || b instanceof WallBlock;
    }

    static List<Thing> around(World level, Entity who, int radius, int height) {
        ArrayList<Thing> found = new ArrayList<Thing>();
        BlockPos centre = who.getBlockPos();
        Box box = new Box(centre).expand((double)radius, (double)height, (double)radius);
        for (MobEntity живой : level.getEntitiesByClass(MobEntity.class, box, кто -> Sights.живое((Entity)кто) && !Lines.издалека((Entity)кто))) {
            found.add(new Thing(живой.getType().getName().getString(), null, (Entity)живой));
        }
        int minX = centre.getX() - radius;
        int maxX = centre.getX() + radius;
        int minZ = centre.getZ() - radius;
        int maxZ = centre.getZ() + radius;
        int minY = Math.max(level.getBottomY(), centre.getY() - height);
        int maxY = Math.min(level.getTopY() - 1, centre.getY() + height);
        for (int cx = minX >> 4; cx <= maxX >> 4; ++cx) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; ++cz) {
                WorldChunk chunk = level.getChunkManager().getWorldChunk(cx, cz, false);
                if (chunk == null) continue;
                for (int sy = minY >> 4; sy <= maxY >> 4; ++sy) {
                    ChunkSection section;
                    int index = chunk.sectionCoordToIndex(sy);
                    if (index < 0 || index >= chunk.getSectionArray().length || (section = chunk.getSection(index)).isEmpty() || !section.hasAny(Sights::curious) || !Sights.scan(section, found, Math.max(minX, ChunkSectionPos.getBlockCoord((int)cx)), Math.min(maxX, ChunkSectionPos.getBlockCoord((int)cx) + 15), Math.max(minY, ChunkSectionPos.getBlockCoord((int)sy)), Math.min(maxY, ChunkSectionPos.getBlockCoord((int)sy) + 15), Math.max(minZ, ChunkSectionPos.getBlockCoord((int)cz)), Math.min(maxZ, ChunkSectionPos.getBlockCoord((int)cz) + 15))) continue;
                    return found;
                }
            }
        }
        return found;
    }

    private static boolean scan(ChunkSection section, List<Thing> found, int x0, int x1, int y0, int y1, int z0, int z1) {
        for (int y = y0; y <= y1; ++y) {
            for (int x = x0; x <= x1; ++x) {
                for (int z = z0; z <= z1; ++z) {
                    BlockState state = section.getBlockState(x & 0xF, y & 0xF, z & 0xF);
                    if (!Sights.curious(state)) continue;
                    found.add(new Thing(state.getBlock().getName().getString(), new BlockPos(x, y, z), null));
                    if (found.size() < LIMIT) continue;
                    return true;
                }
            }
        }
        return false;
    }

    static boolean curious(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof net.minecraft.block.CropBlock) return true;
        if (block instanceof AbstractChestBlock || block instanceof AbstractFurnaceBlock || block instanceof CraftingTableBlock || block instanceof AbstractTorchBlock) {
            return true;
        }
        if (block instanceof BedBlock) {
            return state.get(BedBlock.PART) == BedPart.HEAD;
        }
        if (block instanceof DoorBlock) {
            return state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        }
        return false;
    }

    static enum Примета {
        СВЕТ("на свет"),
        ЦВЕТОК("на цветок"),
        РУДА("на руду"),
        ВЕЩЬ("на вещь"),
        ЛИСТВА("на листву"),
        ВОДА("на воду");

        final String словами;

        private Примета(String словами) {
            this.словами = словами;
        }
    }

    record Приметное(Примета вид, BlockPos где) {
    }

    record Thing(String what, BlockPos cell, Entity animal) {
        Vec3d point() {
            return this.animal != null ? this.animal.getEyePos() : Vec3d.ofCenter((Vec3i)this.cell);
        }

        BlockPos where() {
            return this.animal != null ? this.animal.getBlockPos() : this.cell;
        }

        Object key() {
            return this.animal != null ? this.animal.getUuid() : this.cell;
        }

        boolean still(Entity who, double reach) {
            if (animal != null) return animal.isAlive() && !animal.isRemoved()
                    && animal.getWorld() == who.getWorld() && animal.squaredDistanceTo(who) <= reach * reach;
            if (cell == null || who.getPos().squaredDistanceTo(Vec3d.ofCenter(cell)) > reach * reach) return false;
            var chunk = who.getWorld().getChunkManager().getWorldChunk(cell.getX() >> 4, cell.getZ() >> 4);
            return chunk != null && Sights.curious(chunk.getBlockState(cell));
        }
    }
}

