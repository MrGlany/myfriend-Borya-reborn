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
    static final int LIMIT = 512;
    static final int RADIUS = 12;
    static final int NOTICE_RADIUS = 25;
    private static final int CANOPY_SCAN = 32;
    record Cell(BlockPos pos, boolean surface, BlockState original) {
        Cell(BlockPos pos, boolean surface) { this(pos,surface,null); }
        boolean structure() { return original!=null; }
    }
    public record Snapshot(BlockPos center, List<Cell> cells, Map<UUID,List<Cell>> homes) {
        public Snapshot(BlockPos center,List<Cell> cells) { this(center,cells,Map.of()); }
    }
    final UUID id;
    final UUID owner;
    final String dimension;
    final BlockPos center;
    final List<Cell> cells;
    final long seen;
    boolean offered;
    boolean accepted;
    boolean manual;
    boolean inspected;
    boolean homeRepair;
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

    /** Join only adjacent, exact blast footprints before the owner is asked. */
    static List<Cell> mergeBlastCells(BlockPos center, List<Cell> first, List<Cell> second) {
        if (first.isEmpty() || second.isEmpty()) return List.of();
        Map<BlockPos, Cell> cells = new LinkedHashMap<>();
        for (Cell c : first) {
            if (c.structure()) return List.of();
            cells.put(c.pos(), c);
        }
        boolean adjacent = second.stream().anyMatch(c -> cells.containsKey(c.pos())
                || java.util.Arrays.stream(net.minecraft.util.math.Direction.values())
                .anyMatch(d -> cells.containsKey(c.pos().offset(d))));
        if (!adjacent) return List.of();
        for (Cell c : second) {
            if (c.structure() || c.pos().getSquaredDistance(center)>RADIUS*RADIUS) return List.of();
            cells.merge(c.pos(),c,(a,b)->new Cell(a.pos(),a.surface()||b.surface()));
            if (cells.size()>LIMIT) return List.of();
        }
        Map<Long,Integer> tops=new HashMap<>();
        for (Cell c:cells.values()) if(c.surface())
            tops.merge(BlockPos.asLong(c.pos().getX(),0,c.pos().getZ()),c.pos().getY(),Math::max);
        return cells.values().stream().map(c->new Cell(c.pos(),c.surface()
                && c.pos().getY()==tops.get(BlockPos.asLong(c.pos().getX(),0,c.pos().getZ())))).toList();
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
        Map<UUID,List<Cell>> homes=new LinkedHashMap<>();
        for(var who:world.getNonSpectatingEntities(BoryaEntity.class,new net.minecraft.util.math.Box(center).expand(NOTICE_RADIUS))) {
            if(!who.isAlive() || who.хозяин()==null || who.squaredDistanceTo(Vec3d.ofCenter(center))>NOTICE_RADIUS*NOTICE_RADIUS
                    || !net.donila.friend.build.BuildSkills.unlocked(who)) continue;
            var damage=HomeDamage.capture(who,world,center,affected);
            if(!damage.isEmpty()) homes.put(who.getUuid(),damage);
        }
        return new Snapshot(center.toImmutable(), List.copyOf(cells.values()),Map.copyOf(homes));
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
        Vec3d center = Vec3d.ofCenter(before.center());
        var nearby = world.getNonSpectatingEntities(BoryaEntity.class,
                new net.minecraft.util.math.Box(before.center()).expand(NOTICE_RADIUS))
                .stream().filter(b -> b.isAlive() && b.хозяин() != null
                        && b.squaredDistanceTo(center) <= NOTICE_RADIUS * NOTICE_RADIUS)
                .sorted(Comparator.comparingDouble(b -> b.squaredDistanceTo(center))).toList();
        for(BoryaEntity who:nearby) {
            List<Cell> home=before.homes().getOrDefault(who.getUuid(),List.of()).stream()
                    .filter(c->WorldAccess.available(world,c.pos()) && world.getBlockState(c.pos()).isAir()).toList();
            if(!home.isEmpty() && who.tasks().find(CraterRepair.class).rememberHome(who,world,before.center(),home)) {
                net.donila.friend.McFriend.LOGGER.info("Боря: запомнил повреждение дома {}, {} блоков",before.center(),home.size());
                return;
            }
        }
        if (lost.isEmpty() || lost.stream().noneMatch(Cell::surface)) return;
        // Hearing the blast is sufficient to remember the exact footprint. The
        // witness inspects it later, once combat or flight have released control.
        // Prefer a witness that already sees the opening; assign at most once.
        List<BoryaEntity> candidates = new ArrayList<>(nearby);
        candidates.sort(Comparator.comparing((BoryaEntity b) -> inspectionTarget(b, world, lost) == null)
                .thenComparingDouble(b -> b.squaredDistanceTo(center)));
        for (BoryaEntity who : candidates) {
            if (who.tasks().find(CraterRepair.class).rememberBlast(who, world, before.center(), lost)) {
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
        nbt.putBoolean("inspected", inspected);
        nbt.putBoolean("homeRepair",homeRepair);
        var exact=new net.minecraft.nbt.NbtList();
        for(Cell cell:cells) if(cell.structure()) {
            var entry=new NbtCompound();
            entry.putLong("pos",cell.pos().asLong());
            BlockState.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,cell.original()).result().ifPresent(state->{
                entry.put("state",state);exact.add(entry);
            });
        }
        nbt.put("exact",exact);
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
        if (!unique.containsAll(tops)) return null;
        var exact=nbt.getList("exact",NbtElement.COMPOUND_TYPE);
        boolean homeRepair=nbt.getBoolean("homeRepair");
        if(exact.size()>positions.length || !exact.isEmpty() && (!homeRepair || !nbt.getBoolean("accepted"))) return null;
        Map<BlockPos,BlockState> originals=new HashMap<>();
        for(int i=0;i<exact.size();i++) {
            var entry=exact.getCompound(i);
            if(!entry.contains("pos",NbtElement.LONG_TYPE) || !entry.contains("state")) return null;
            long pos=entry.getLong("pos");
            var state=BlockState.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,entry.get("state")).result().orElse(null);
            if(!unique.contains(pos) || tops.contains(pos) || state==null || !HomeDamage.restorable(state)
                    || originals.put(BlockPos.fromLong(pos),state)!=null) return null;
        }
        if(tops.isEmpty() && originals.isEmpty()) return null;
        cells=cells.stream().map(c->new Cell(c.pos(),c.surface(),originals.get(c.pos()))).toList();
        CraterSite site = new CraterSite(nbt.getUuid("id"), nbt.getUuid("owner"),
                nbt.getString("dimension"), center, cells, nbt.getLong("seen"));
        site.offered = nbt.getBoolean("offered");
        site.accepted = nbt.getBoolean("accepted") && site.offered;
        site.manual = nbt.getBoolean("manual") && site.accepted;
        site.inspected = site.manual && nbt.getBoolean("inspected");
        site.homeRepair=homeRepair && site.accepted;
        site.placed = Math.max(0, Math.min(cells.size(), nbt.getInt("placed")));
        return site;
    }
}
