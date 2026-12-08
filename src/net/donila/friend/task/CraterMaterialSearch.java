package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

/** Incremental survey of exposed raised banks. Never excavates a hole in a flat field. */
final class CraterMaterialSearch {
    static final int MIN_DISTANCE = 24;
    private static final int MAX_DISTANCE = 56;
    private static final int CELLS_PER_TICK = 48;
    private static final int BANK_RADIUS = 3;
    private static final int BANK_DEPTH = 3;
    private int radius = MIN_DISTANCE;
    private int index;
    private BlockPos bank;
    private int topLayer, layer;
    private final BlockPos center;
    private final Item material;

    CraterMaterialSearch(BlockPos center, Item material) { this.center = center; this.material = material; }
    boolean done() { return radius > MAX_DISTANCE && bank == null; }

    BlockPos step(BoryaEntity who, ServerWorld world, java.util.Set<BlockPos> failed) {
        if (bank != null) {
            BlockPos local = localBank(who,world,failed);
            if (local != null) {
                layer = local.getY();
                return local;
            }
            bank = null;
        }
        for (int count = 0; count < CELLS_PER_TICK && radius <= MAX_DISTANCE; count++) {
            int side = 2 * radius;
            int edge = index / side, along = index % side;
            int dx = switch (edge) { case 0 -> -radius + along; case 1 -> radius; case 2 -> radius - along; default -> -radius; };
            int dz = switch (edge) { case 0 -> -radius; case 1 -> -radius + along; case 2 -> radius; default -> radius - along; };
            if (++index >= side * 4) { radius++; index = 0; }
            int x = center.getX() + dx, z = center.getZ() + dz;
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            BlockPos pos = new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z)-1, z);
            if (!failed.contains(pos) && safe(who, world, center, pos, material)) {
                bank = pos;
                topLayer = pos.getY();
                layer = pos.getY()+3;
                BlockPos local = localBank(who,world,failed);
                if (local != null) { topLayer = layer = local.getY(); return local; }
                bank = null;
                return pos;
            }
        }
        return null;
    }

    private BlockPos localBank(BoryaEntity who, ServerWorld world, java.util.Set<BlockPos> failed) {
        BlockPos best = null;
        double distance = Double.MAX_VALUE;
        for (int dx=-BANK_RADIUS;dx<=BANK_RADIUS;dx++) for (int dz=-BANK_RADIUS;dz<=BANK_RADIUS;dz++) {
            int x=bank.getX()+dx,z=bank.getZ()+dz;
            if (!world.isChunkLoaded(x>>4,z>>4)) continue;
            BlockPos pos=new BlockPos(x,world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z)-1,z);
            if (pos.getY()>layer || pos.getY()<topLayer-BANK_DEPTH || failed.contains(pos)
                    || !safe(who,world,center,pos,material)) continue;
            double d=who.squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(pos));
            if (best==null || pos.getY()>best.getY() || pos.getY()==best.getY() && d<distance) {
                best=pos;distance=d;
            }
        }
        return best;
    }

    static boolean safe(BoryaEntity who, ServerWorld world, BlockPos center, BlockPos pos, Item material) {
        long dx = (long)pos.getX()-center.getX(), dz = (long)pos.getZ()-center.getZ();
        if (dx*dx+dz*dz < MIN_DISTANCE*MIN_DISTANCE || !WorldAccess.available(world, pos)
                || !WorldAccess.available(world,pos.up()) || !WorldAccess.available(world,pos.down())
                || !world.getBlockState(pos.up()).isAir() || Placed.of(world).есть(pos)
                || !WorldAccess.autonomous(who, world, pos, WorldAccess.Action.BREAK)) return false;
        var home = who.дом().дом();
        if (home != null && Math.hypot(pos.getX()-home.x(), pos.getZ()-home.z()) < 32) return false;
        var owner = who.свойРядом(64);
        if (owner != null && owner.squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(pos)) < 16*16) return false;
        var state = world.getBlockState(pos);
        boolean wanted = material == Items.DIRT
                ? state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK)
                : state.isOf(Blocks.STONE) || state.isOf(Blocks.COBBLESTONE);
        if (!wanted || !world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) return false;
        int lower = 0;
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos neighbor = pos.offset(side);
            if (!WorldAccess.available(world, neighbor) || Placed.of(world).есть(neighbor)
                    || Placed.of(world).есть(neighbor.up())) return false;
            if (!world.getBlockState(neighbor).getFluidState().isEmpty()) return false;
            int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, neighbor.getX(), neighbor.getZ());
            if (top <= pos.getY()) lower++;
        }
        // At least one exit at the new level: cutting an exposed step instead of making a pit.
        return lower > 0;
    }
}
