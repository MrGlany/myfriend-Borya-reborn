package net.donila.friend.home;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.BedPart;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Two-cell bed changes. Only loaded, matching cells may be changed or rolled back. */
public final class BedTransfer {
    private static final int STAGE = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private BedTransfer() {}

    public static boolean available(ServerWorld world, BlockPos pos) {
        return WorldAccess.available(world, pos);
    }

    public static boolean replaceable(ServerWorld world, BlockPos pos) {
        if (!available(world, pos) || !available(world, pos.down())) return false;
        BlockState state = world.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.isReplaceable()
                && world.getBlockEntity(pos) == null && !Placed.of(world).есть(pos)
                && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    public static boolean remove(BoryaEntity who, ServerWorld world, BlockPos head) {
        if (!available(world, head)) return false;
        BlockState h = world.getBlockState(head);
        if (!(h.getBlock() instanceof BedBlock) || h.get(BedBlock.PART) != BedPart.HEAD
                || h.get(BedBlock.OCCUPIED)) return false;
        BlockPos foot = head.offset(h.get(BedBlock.FACING).getOpposite());
        if (!permitted(who, world, head, WorldAccess.Action.BREAK)
                || !permitted(who, world, foot, WorldAccess.Action.BREAK)) return false;
        BlockState f = world.getBlockState(foot);
        if (f.getBlock() != h.getBlock() || f.get(BedBlock.PART) != BedPart.FOOT
                || f.get(BedBlock.FACING) != h.get(BedBlock.FACING) || f.get(BedBlock.OCCUPIED)) return false;
        BlockState air = Blocks.AIR.getDefaultState();
        if (!changePair(world, head, h, air, foot, f, air)) return false;
        world.syncWorldEvent(2001, head, Block.getRawIdFromState(h));
        world.syncWorldEvent(2001, foot, Block.getRawIdFromState(f));
        return true;
    }

    public static boolean place(BoryaEntity who, ServerWorld world, Block block, BlockPos head, Direction facing) {
        if (!(block instanceof BedBlock) || head == null || facing == null || !facing.getAxis().isHorizontal()) return false;
        BlockPos foot = head.offset(facing.getOpposite());
        if (!replaceable(world, head) || !replaceable(world, foot)
                || !permitted(who, world, head, WorldAccess.Action.PLACE)
                || !permitted(who, world, foot, WorldAccess.Action.PLACE)) return false;
        BlockState base = block.getDefaultState().with(BedBlock.FACING, facing);
        return changePair(world, foot, world.getBlockState(foot), base.with(BedBlock.PART, BedPart.FOOT),
                head, world.getBlockState(head), base.with(BedBlock.PART, BedPart.HEAD));
    }

    private static boolean permitted(BoryaEntity who, ServerWorld world, BlockPos pos, WorldAccess.Action action) {
        if (!WorldAccess.autonomous(who, world, pos, action)) return false;
        var owner = Placed.of(world).containerOwner(pos);
        return owner == null || owner.equals(who.хозяин());
    }

    /** Physical access to either half, not merely distance through a wall. */
    public static boolean reachable(BoryaEntity who, ServerWorld world, BlockPos head, net.minecraft.util.math.Vec3d feet) {
        if (who.getWorld()!=world || !available(world,head)) return false;
        var state=world.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock) || state.get(BedBlock.PART)!=BedPart.HEAD) return false;
        BlockPos foot=head.offset(state.get(BedBlock.FACING).getOpposite());
        if (!available(world,foot)) return false;
        var other=world.getBlockState(foot);
        if (!other.isOf(state.getBlock()) || other.get(BedBlock.PART)!=BedPart.FOOT
                || other.get(BedBlock.FACING)!=state.get(BedBlock.FACING)) return false;
        for (BlockPos half : java.util.List.of(head,foot)) {
            var target=net.minecraft.util.math.Vec3d.ofBottomCenter(half).add(0,0.56,0);
            if (feet.subtract(target).horizontalLengthSquared()>1.4*1.4 || Math.abs(feet.y-half.getY())>0.8) continue;
            // Both the eye and the lower body must have clear access; looking over a
            // fence or through an opening above a wall is not sufficient to lie down.
            var eye=feet.add(0,who.getEyeY()-who.getY(),0);
            var low=feet.add(0,0.40,0);
            if (clearToBed(who,world,eye,target,head,foot) && clearToBed(who,world,low,target,head,foot)) return true;
        }
        return false;
    }

    private static boolean clearToBed(BoryaEntity who,ServerWorld world,net.minecraft.util.math.Vec3d from,
                                      net.minecraft.util.math.Vec3d to,BlockPos head,BlockPos foot) {
        var hit=world.raycast(new net.minecraft.world.RaycastContext(from,to,
                net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,who));
        return hit.getType()==net.minecraft.util.hit.HitResult.Type.MISS || head.equals(hit.getBlockPos()) || foot.equals(hit.getBlockPos());
    }

    public static boolean canSleep(BoryaEntity who, ServerWorld world, BlockPos head) {
        if (!world.getDimension().bedWorks() || !WorldAccess.available(world, head)) return false;
        var state = world.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock)) return false;
        BlockPos foot = state.get(BedBlock.PART) == BedPart.HEAD
                ? head.offset(state.get(BedBlock.FACING).getOpposite()) : head.offset(state.get(BedBlock.FACING));
        return reachable(who,world,head,who.getPos())
                && !state.get(BedBlock.OCCUPIED) && !world.getBlockState(foot).get(BedBlock.OCCUPIED)
                && WorldAccess.autonomous(who, world, head, WorldAccess.Action.INTERACT)
                && WorldAccess.autonomous(who, world, foot, WorldAccess.Action.INTERACT);
    }

    private static boolean changePair(ServerWorld world, BlockPos a, BlockState beforeA, BlockState afterA,
                                      BlockPos b, BlockState beforeB, BlockState afterB) {
        if (!world.getBlockState(a).equals(beforeA) || !world.getBlockState(b).equals(beforeB)) return false;
        boolean committed = false;
        try {
            if (!world.setBlockState(a, afterA, STAGE) || !world.getBlockState(a).equals(afterA)) return false;
            if (!world.getBlockState(b).equals(beforeB)
                    || !world.setBlockState(b, afterB, STAGE) || !world.getBlockState(b).equals(afterB)) return false;
            world.updateNeighbors(a, beforeA.getBlock());
            world.updateNeighbors(b, beforeB.getBlock());
            committed = world.getBlockState(a).equals(afterA) && world.getBlockState(b).equals(afterB);
            return committed;
        } finally {
            if (!committed) {
                if (world.getBlockState(a).equals(afterA)) world.setBlockState(a, beforeA, STAGE);
                if (world.getBlockState(b).equals(afterB)) world.setBlockState(b, beforeB, STAGE);
                world.updateNeighbors(a, beforeA.getBlock());
                world.updateNeighbors(b, beforeB.getBlock());
            }
        }
    }
}
