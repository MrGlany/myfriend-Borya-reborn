package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/** Exact pre-blast terrain footprint, not an estimate of a crater from nearby air. */
public final class CraterSite {
    static final int LIMIT = 256;
    static final int RADIUS = 10;
    static final int NOTICE_RADIUS = 25;
    private static final int CANOPY_SCAN = 32;
    record Cell(BlockPos pos, boolean surface) {}
    public record Snapshot(BlockPos center, List<Cell> cells) {}
    final UUID id;
    final UUID owner;
    final String dimension;
    final BlockPos center;
    final List<Cell> cells;
    final long seen;
    boolean offered;
    boolean accepted;
    boolean manual;
    int placed;

    CraterSite(UUID id, UUID owner, String dimension, BlockPos center, List<Cell> cells, long seen) {
        this.id = id;
        this.owner = owner;
        this.dimension = dimension;
        this.center = center.toImmutable();
        this.cells = cells.stream().sorted(Comparator.comparingInt((Cell c) -> c.pos().getY())
                .thenComparingLong(c -> c.pos().asLong())).toList();
        this.seen = seen;
    }

    static boolean terrain(BlockState s) {
        return s.isOf(Blocks.DIRT) || s.isOf(Blocks.GRASS_BLOCK) || s.isOf(Blocks.COARSE_DIRT)
                || s.isOf(Blocks.PODZOL) || s.isOf(Blocks.STONE) || s.isOf(Blocks.COBBLESTONE)
                || s.isOf(Blocks.DEEPSLATE) || s.isOf(Blocks.TUFF) || s.isOf(Blocks.ANDESITE)
                || s.isOf(Blocks.DIORITE) || s.isOf(Blocks.GRANITE);
    }

    public static Snapshot capture(ServerWorld world, BlockPos center, List<BlockPos> affected) {
        if (affected.size() > 4096) return null;
        Map<BlockPos, Cell> cells = new LinkedHashMap<>();
        Map<Long, Integer> heights = new HashMap<>();
        for (BlockPos pos : affected) {
            if (pos.getSquaredDistance(center) > RADIUS * RADIUS || !WorldAccess.available(world, pos)) continue;
            BlockState old = world.getBlockState(pos);
            if (!terrain(old) || Placed.of(world).есть(pos) || old.hasBlockEntity()) continue;
            long column = BlockPos.asLong(pos.getX(), 0, pos.getZ());
            int top = heights.computeIfAbsent(column, key -> terrainSurface(world, pos.getX(), pos.getZ()));
            // Do not turn underground cavities into a new construction. Only damaged terrain
            // close to its original exposed surface is part of this introductory repair.
            if (top == Integer.MIN_VALUE || pos.getY() > top || top - pos.getY() > 8) continue;
            cells.put(pos.toImmutable(), new Cell(pos.toImmutable(), pos.getY() == top));
            if (cells.size() > LIMIT) return null;
        }
        return new Snapshot(center.toImmutable(), List.copyOf(cells.values()));
    }

    /** Ignore natural tree canopies and vegetation, but never classify a roof as soil. */
    static int terrainSurface(ServerWorld world, int x, int z) {
        int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
        BlockPos.Mutable at = new BlockPos.Mutable(x, top, z);
        Placed placed = Placed.of(world);
        for (int i=0; i<CANOPY_SCAN && at.getY()>=world.getBottomY(); i++,at.move(0,-1,0)) {
            BlockState state = world.getBlockState(at);
            if (terrain(state)) return at.getY();
            if (placed.есть(at) || state.hasBlockEntity() || !state.getFluidState().isEmpty()) break;
            if (state.isIn(BlockTags.LOGS) || state.isIn(BlockTags.LEAVES)
                    || state.isAir() || state.getCollisionShape(world,at).isEmpty()) continue;
            break;
        }
        return Integer.MIN_VALUE;
    }

    public static void publish(ServerWorld world, Snapshot before) {
        if (before == null) return;
        List<Cell> lost = before.cells().stream().filter(c -> WorldAccess.available(world, c.pos())
                && world.getBlockState(c.pos()).isAir()).toList();
        if (lost.isEmpty() || lost.stream().noneMatch(Cell::surface)) return;
        Vec3d center = Vec3d.ofCenter(before.center());
        var nearby = world.getNonSpectatingEntities(BoryaEntity.class,
                new net.minecraft.util.math.Box(before.center()).expand(NOTICE_RADIUS))
                .stream().filter(b -> b.isAlive() && b.хозяин() != null
                        && b.squaredDistanceTo(center) <= NOTICE_RADIUS * NOTICE_RADIUS)
                .sorted(Comparator.comparingDouble(b -> b.squaredDistanceTo(center))).toList();
        // Hearing the blast is sufficient to remember the exact footprint. The
        // witness inspects it later, once combat or flight have released control.
        // Prefer a witness that already sees the opening; assign at most once.
        List<BoryaEntity> candidates = new ArrayList<>(nearby);
        candidates.sort(Comparator.comparing((BoryaEntity b) -> inspectionTarget(b, world, lost) == null)
                .thenComparingDouble(b -> b.squaredDistanceTo(center)));
        for (BoryaEntity who : candidates) {
            if (who.tasks().find(CraterRepair.class).remember(who, world, before.center(), lost)) {
                net.donila.friend.McFriend.LOGGER.info("Боря: запомнил воронку от крипера {}, {} клеток",before.center(),lost.size());
                break;
            }
        }
    }

    /** Look at the open mouth, rather than the deepest invisible bottom cells. */
    static BlockPos inspectionTarget(BoryaEntity who, ServerWorld world, List<Cell> cells) {
        return cells.stream().filter(Cell::surface).map(Cell::pos)
                .filter(p -> WorldAccess.available(world,p) && world.getBlockState(p).isAir())
                .sorted(Comparator.comparingDouble(p -> who.squaredDistanceTo(Vec3d.ofCenter(p))))
                .limit(16).filter(p -> {
                    Vec3d point = Vec3d.ofCenter(p).add(0,0.65,0);
                    if (who.getEyePos().squaredDistanceTo(point)>NOTICE_RADIUS*NOTICE_RADIUS) return false;
                    var hit = world.raycast(new RaycastContext(who.getEyePos(),point,
                            RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,who));
                    return hit.getType()==HitResult.Type.MISS || hit.getBlockPos().equals(p);
                }).findFirst().orElse(null);
    }

    boolean matches(BoryaEntity who, ServerWorld world) {
        return owner.equals(who.хозяин()) && dimension.equals(world.getRegistryKey().getValue().toString());
    }

    boolean inDropArea(BlockPos pos) {
        // Only damaged columns, including drops resting on the bottom or rim of the hole.
        return cells.stream().anyMatch(c -> c.pos().getX() == pos.getX()
                && c.pos().getZ() == pos.getZ() && Math.abs(c.pos().getY()-pos.getY()) <= 1);
    }

    NbtCompound write() {
        NbtCompound nbt = new NbtCompound();
        nbt.putUuid("id", id);
        nbt.putUuid("owner", owner);
        nbt.putString("dimension", dimension);
        nbt.putLong("center", center.asLong());
        nbt.putLong("seen", seen);
        nbt.putBoolean("offered", offered);
        nbt.putBoolean("accepted", accepted);
        nbt.putBoolean("manual", manual);
        nbt.putInt("placed", placed);
        nbt.putLongArray("cells", cells.stream().mapToLong(c -> c.pos().asLong()).toArray());
        nbt.putLongArray("surface", cells.stream().filter(Cell::surface).mapToLong(c -> c.pos().asLong()).toArray());
        return nbt;
    }

    static CraterSite read(NbtCompound nbt) {
        if (!nbt.containsUuid("id") || !nbt.containsUuid("owner") || !nbt.contains("center", NbtElement.LONG_TYPE)
                || nbt.getString("dimension").isBlank()) return null;
        long[] positions = nbt.getLongArray("cells"), surface = nbt.getLongArray("surface");
        if (positions.length == 0 || positions.length > LIMIT || surface.length > positions.length) return null;
        BlockPos center = BlockPos.fromLong(nbt.getLong("center"));
        var tops = new java.util.HashSet<Long>();
        for (long p : surface) tops.add(p);
        var unique = new java.util.HashSet<Long>();
        List<Cell> cells = new ArrayList<>();
        for (long p : positions) {
            BlockPos pos = BlockPos.fromLong(p);
            if (!unique.add(p) || pos.getSquaredDistance(center) > RADIUS * RADIUS) return null;
            cells.add(new Cell(pos, tops.contains(p)));
        }
        if (!unique.containsAll(tops) || tops.isEmpty()) return null;
        CraterSite site = new CraterSite(nbt.getUuid("id"), nbt.getUuid("owner"),
                nbt.getString("dimension"), center, cells, nbt.getLong("seen"));
        site.offered = nbt.getBoolean("offered");
        site.accepted = nbt.getBoolean("accepted") && site.offered;
        site.manual = nbt.getBoolean("manual") && site.accepted;
        site.placed = Math.max(0, Math.min(cells.size(), nbt.getInt("placed")));
        return site;
    }
}
