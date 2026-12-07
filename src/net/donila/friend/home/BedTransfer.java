package net.donila.friend.home;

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
        return pos != null && world.canSetBlock(pos) && world.getWorldBorder().contains(pos)
                && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static boolean replaceable(ServerWorld world, BlockPos pos) {
        if (!available(world, pos) || !available(world, pos.down())) return false;
        BlockState state = world.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.isReplaceable()
                && world.getBlockEntity(pos) == null
                && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    public static boolean remove(ServerWorld world, BlockPos head) {
        if (!available(world, head)) return false;
        BlockState h = world.getBlockState(head);
        if (!(h.getBlock() instanceof BedBlock) || h.get(BedBlock.PART) != BedPart.HEAD
                || h.get(BedBlock.OCCUPIED)) return false;
        BlockPos foot = head.offset(h.get(BedBlock.FACING).getOpposite());
        if (!available(world, foot)) return false;
        BlockState f = world.getBlockState(foot);
        if (f.getBlock() != h.getBlock() || f.get(BedBlock.PART) != BedPart.FOOT
                || f.get(BedBlock.FACING) != h.get(BedBlock.FACING) || f.get(BedBlock.OCCUPIED)) return false;
        BlockState air = Blocks.AIR.getDefaultState();
        if (!changePair(world, head, h, air, foot, f, air)) return false;
        world.syncWorldEvent(2001, head, Block.getRawIdFromState(h));
        world.syncWorldEvent(2001, foot, Block.getRawIdFromState(f));
        return true;
    }

    public static boolean place(ServerWorld world, Block block, BlockPos head, Direction facing) {
        if (!(block instanceof BedBlock) || head == null || facing == null || !facing.getAxis().isHorizontal()) return false;
        BlockPos foot = head.offset(facing.getOpposite());
        if (!replaceable(world, head) || !replaceable(world, foot)) return false;
        BlockState base = block.getDefaultState().with(BedBlock.FACING, facing);
        return changePair(world, foot, world.getBlockState(foot), base.with(BedBlock.PART, BedPart.FOOT),
                head, world.getBlockState(head), base.with(BedBlock.PART, BedPart.HEAD));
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
