package net.donila.friend.move;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.PalettedContainer;
import net.minecraft.world.chunk.WorldChunk;

/** A detached block/heightmap view. Only Builder accesses the live world, on its owning thread. */
public final class Snapshot implements BlockView {
    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState UNKNOWN = Blocks.BARRIER.getDefaultState();
    private record Column(List<PalettedContainer<BlockState>> sections, int[] tops) {}
    private final Map<Long, Column> columns;
    private final int minY, height;
    private final boolean ultraWarm;
    private int unknown;
    private long recentKey;
    private boolean cached;
    private Column recent;

    private Snapshot(Map<Long, Column> columns, int minY, int height, boolean ultraWarm) {
        this.columns = Map.copyOf(columns);
        this.minY = minY;
        this.height = height;
        this.ultraWarm = ultraWarm;
    }

    public boolean ultraWarm() { return ultraWarm; }
    public int unknown() { return unknown; }
    public int size() { return columns.size(); }
    public int getBottomY() { return minY; }
    public int getHeight() { return height; }

    private Column column(int x, int z) {
        long key = ChunkPos.toLong(x, z);
        if (!cached || recentKey != key) {
            recentKey = key;
            recent = columns.get(key);
            cached = true;
        }
        return recent;
    }

    private int index(int sectionY) { return sectionY - (minY >> 4); }

    // Package-private: Heat uses the copied palette for read-only hazard scans.
    PalettedContainer<BlockState> section(int x, int y, int z) {
        Column c = column(x, z);
        int i = index(y);
        return c == null || i < 0 || i >= c.sections.size() ? null : c.sections.get(i);
    }

    boolean available(BlockPos pos) {
        return pos.getY() >= minY && pos.getY() < minY + height
                && column(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    @Override public BlockState getBlockState(BlockPos pos) {
        if (pos.getY() < minY || pos.getY() >= minY + height) return AIR;
        Column c = column(pos.getX() >> 4, pos.getZ() >> 4);
        if (c == null) { unknown++; return UNKNOWN; }
        var palette = section(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
        return palette == null ? AIR : palette.get(pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
    }
    @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
    @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }

    public int top(int x, int z) {
        Column c = column(x >> 4, z >> 4);
        return c == null ? Integer.MIN_VALUE : c.tops[(z & 15) * 16 + (x & 15)];
    }

    /** Check the beginning of a returned path before applying it to the live world. */
    boolean matches(World live, BlockPos pos) {
        return live.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                && column(pos.getX() >> 4, pos.getZ() >> 4) != null
                && getBlockState(pos) == live.getBlockState(pos);
    }

    /** Compatibility entry point for synchronous diagnostic callers. Navigation uses incremental Builder. */
    public static Snapshot around(World level, BlockPos centre, int radius) {
        Builder builder = new Builder(level, centre, radius, NavigationProfile.MAXIMUM.sections);
        while (!builder.done()) builder.captureOne();
        return builder.finish();
    }

    static final class Builder {
        private final World level;
        private final List<ChunkPos> candidates = new ArrayList<>();
        private final Map<Long, Column> columns = new HashMap<>();
        private final int sectionLimit;
        private int cursor, usedSections;

        Builder(World level, BlockPos centre, int radius, int sectionLimit) {
            this.level = level;
            this.sectionLimit = sectionLimit;
            radius = Math.max(16, Math.min(160, radius));
            int cx = centre.getX() >> 4, cz = centre.getZ() >> 4;
            for (int x = (centre.getX() - radius) >> 4; x <= (centre.getX() + radius) >> 4; x++)
                for (int z = (centre.getZ() - radius) >> 4; z <= (centre.getZ() + radius) >> 4; z++)
                    candidates.add(new ChunkPos(x, z));
            candidates.sort(Comparator.comparingLong(p -> (long)(p.x-cx)*(p.x-cx) + (long)(p.z-cz)*(p.z-cz)));
        }

        boolean done() { return cursor >= candidates.size() || usedSections >= sectionLimit; }

        void captureOne() {
            if (done()) return;
            ChunkPos pos = candidates.get(cursor++);
            WorldChunk chunk = level.getChunkManager().getWorldChunk(pos.x, pos.z, false);
            if (chunk == null) return; // never generate or synchronously load a chunk
            ChunkSection[] source = chunk.getSectionArray();
            int nonEmpty = 0;
            for (ChunkSection section : source) if (section != null && !section.isEmpty()) nonEmpty++;
            if (usedSections + nonEmpty > sectionLimit) { cursor = candidates.size(); return; }
            List<PalettedContainer<BlockState>> copied = new ArrayList<>(source.length);
            for (ChunkSection section : source)
                copied.add(section == null || section.isEmpty() ? null : section.getBlockStateContainer().copy());
            int[] tops = new int[256];
            for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++)
                tops[z * 16 + x] = chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
            columns.put(pos.toLong(), new Column(java.util.Collections.unmodifiableList(copied), tops));
            usedSections += nonEmpty;
        }

        Snapshot finish() { return new Snapshot(columns, level.getBottomY(), level.getHeight(), level.getDimension().ultrawarm()); }
    }
}
