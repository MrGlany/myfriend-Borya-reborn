package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.net.BoryaAccess;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Nearest shells first, no synchronous chunk loading, bounded per-tick work. */
final class OrderSearch {
    static final int RADIUS = 32;
    static final int MAX_POSITIONS = 1500;
    private static final long MAX_NANOS = 1_000_000L;
    private final BlockPos center;
    private final Iterator<BlockPos> positions;
    private int visitedLastSlice;
    int visitedLastSlice() { return visitedLastSlice; }

    OrderSearch(BlockPos center) {
        this.center = center.toImmutable();
        positions = BlockPos.iterateOutwards(this.center, RADIUS, RADIUS, RADIUS).iterator();
    }

    boolean moved(BlockPos current) { return center.getSquaredDistance(current) > 64; }
    boolean exhausted() { return !positions.hasNext(); }

    List<BlockPos> next(ServerWorld world, Block block, UUID owner, int count) {
        List<BlockPos> found = new ArrayList<>();
        visitedLastSlice = 0;
        if (count <= 0) return found;
        Placed placed = Placed.of(world);
        long started = System.nanoTime();
        for (int n = 0; n < MAX_POSITIONS && positions.hasNext() && found.size() < count; n++) {
            if (n > 0 && (n & 63) == 0 && System.nanoTime() - started >= MAX_NANOS) break;
            BlockPos pos = positions.next();
            visitedLastSlice++;
            if (pos.getSquaredDistance(center) > RADIUS * RADIUS || world.isOutOfHeightLimit(pos)
                    || !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4) || !world.getWorldBorder().contains(pos)) continue;
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() != block || !HarvestTransaction.singleBlock(state) || !Breaking.breakable(world, pos, state)
                    || placed.есть(pos) || !BoryaAccess.canModify(world, owner, pos)) continue;
            found.add(pos.toImmutable());
        }
        return found;
    }
}
