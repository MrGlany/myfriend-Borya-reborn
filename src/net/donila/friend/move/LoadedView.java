package net.donila.friend.move;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

/** Synchronous, loaded-only view. Workers must still use detached Snapshot instances. */
final class LoadedView implements BlockView {
    private static final BlockState UNKNOWN = Blocks.BARRIER.getDefaultState();
    private final World world;

    LoadedView(World world) {
        this.world = world;
    }

    static BlockView wrap(BlockView view) {
        return view instanceof World world ? new LoadedView(world) : view;
    }

    static boolean known(BlockView view, BlockPos pos) {
        if (view instanceof LoadedView loaded) return loaded.chunk(pos) != null;
        if (view instanceof Snapshot snapshot) return snapshot.available(pos);
        return pos.getY() >= view.getBottomY() && pos.getY() < view.getBottomY() + view.getHeight();
    }

    private WorldChunk chunk(BlockPos pos) {
        if (world.isOutOfHeightLimit(pos)) return null;
        return world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4, false);
    }

    /** Same heightmap convention as the detached snapshot; never load a chunk. */
    int top(int x,int z) {
        WorldChunk chunk=world.getChunkManager().getWorldChunk(x>>4,z>>4,false);
        return chunk==null ? Integer.MIN_VALUE
                : chunk.sampleHeightmap(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x&15,z&15)+1;
    }

    @Override public BlockState getBlockState(BlockPos pos) {
        WorldChunk chunk = chunk(pos);
        return chunk == null ? UNKNOWN : chunk.getBlockState(pos);
    }

    @Override public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override public BlockEntity getBlockEntity(BlockPos pos) {
        WorldChunk chunk = chunk(pos);
        return chunk == null ? null : chunk.getBlockEntity(pos);
    }

    @Override public int getHeight() { return world.getHeight(); }
    @Override public int getBottomY() { return world.getBottomY(); }
}
