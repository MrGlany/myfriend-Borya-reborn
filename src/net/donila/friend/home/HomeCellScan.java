package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.util.math.BlockPos;

/** Initial placement snapshot and connected border expansion. Server-thread only. */
final class HomeCellScan {
    static final int INITIAL_LIMIT = 16384, TOTAL_LIMIT = 32768, SLICE = 512;
    private final BlockPos center;
    private final int radius, minZ, maxZ, maxX;
    private int chunkX, chunkZ, cursor;
    private long[] snapshot;
    private final LongOpenHashSet cells = new LongOpenHashSet();
    private final LongArrayList frontier = new LongArrayList();
    private boolean collecting = true, done;

    HomeCellScan(BlockPos center, int radius) {
        this.center = center.toImmutable();
        this.radius = radius;
        chunkX = (center.getX()-radius) >> 4;
        maxX = (center.getX()+radius) >> 4;
        minZ = (center.getZ()-radius) >> 4;
        maxZ = (center.getZ()+radius) >> 4;
        chunkZ = minZ;
    }

    boolean advance(Placed marks) {
        if (done) return true;
        if (collecting) {
            if (radius < 0 || chunkX > maxX || cells.size() >= INITIAL_LIMIT) {
                collecting = false;
                snapshot = null;
                return false;
            }
            if (snapshot == null) { snapshot = marks.snapshotChunk(chunkX, chunkZ); cursor = 0; }
            int limit = Math.min(snapshot.length, cursor + SLICE);
            for (; cursor < limit && cells.size() < INITIAL_LIMIT; cursor++) {
                long key = snapshot[cursor];
                int x = Math.abs(BlockPos.unpackLongX(key)-center.getX());
                int y = Math.abs(BlockPos.unpackLongY(key)-center.getY());
                int z = Math.abs(BlockPos.unpackLongZ(key)-center.getZ());
                if (x > radius || y > radius || z > radius || !marks.есть(BlockPos.fromLong(key))) continue;
                if (cells.add(key) && (x == radius || y == radius || z == radius)) frontier.add(key);
            }
            if (cursor >= snapshot.length) {
                snapshot = null;
                if (++chunkZ > maxZ) { chunkZ = minZ; chunkX++; }
            }
            return false;
        }
        BlockPos.Mutable neighbor = new BlockPos.Mutable();
        for (int n=0; n<SLICE && !frontier.isEmpty() && cells.size()<TOTAL_LIMIT; n++) {
            long key = frontier.removeLong(frontier.size()-1);
            int x = BlockPos.unpackLongX(key), y = BlockPos.unpackLongY(key), z = BlockPos.unpackLongZ(key);
            for (int dx=-1; dx<=1; dx++) for (int dy=-1; dy<=1; dy++) for (int dz=-1; dz<=1; dz++) {
                if (cells.size() >= TOTAL_LIMIT) break;
                neighbor.set(x+dx,y+dy,z+dz);
                long next = neighbor.asLong();
                if (!cells.contains(next) && marks.есть(neighbor)) { cells.add(next); frontier.add(next); }
            }
        }
        done = frontier.isEmpty() || cells.size() >= TOTAL_LIMIT;
        return done;
    }

    LongOpenHashSet result() {
        if (!done) throw new IllegalStateException("Placement snapshot incomplete");
        return cells;
    }
}
