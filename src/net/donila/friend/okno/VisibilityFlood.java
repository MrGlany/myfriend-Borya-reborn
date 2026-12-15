package net.donila.friend.okno;

import java.util.BitSet;

/** Incremental six-neighbour flood. Positions are visited once; no world references are retained. */
final class VisibilityFlood {
    @FunctionalInterface interface OpenCell { boolean test(int x, int y, int z); }
    private final int width, height, plane;
    private final BitSet checked, visible;
    private final int[] queue;
    private int read, written;

    VisibilityFlood(int width, int height) {
        this.width = width;
        this.height = height;
        this.plane = width * height;
        int volume = width * plane;
        checked = new BitSet(volume);
        visible = new BitSet(volume);
        queue = new int[volume];
    }

    /** Discard a completed or interrupted traversal without allocating another queue.
     * Queue entries beyond written are never read, so clearing the array is unnecessary. */
    void reset() {
        checked.clear();
        visible.clear();
        read = written = 0;
    }

    private int index(int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= width || y >= height || z >= width
                ? -1 : x * plane + y * width + z;
    }

    void seed(int x, int y, int z) {
        int i = index(x, y, z);
        if (i < 0 || checked.get(i)) return;
        checked.set(i);
        visible.set(i);
        queue[written++] = i;
    }

    private void visit(int x, int y, int z, OpenCell open) {
        int i = index(x, y, z);
        if (i < 0 || checked.get(i)) return;
        checked.set(i);
        if (!open.test(x, y, z)) return;
        visible.set(i);
        queue[written++] = i;
    }

    int advance(int budget, OpenCell open) {
        int count = 0;
        while (read < written && count < budget) {
            int i = queue[read++];
            int x = i / plane, y = i / width % height, z = i % width;
            visit(x + 1, y, z, open);
            visit(x - 1, y, z, open);
            visit(x, y + 1, z, open);
            visit(x, y - 1, z, open);
            visit(x, y, z + 1, open);
            visit(x, y, z - 1, open);
            count++;
        }
        return count;
    }

    boolean done() { return read == written; }
    boolean sameVisible(BitSet other) { return visible.equals(other); }

    /** Publish into a separately owned mask; a later reset cannot change it. */
    void copyVisibleTo(BitSet destination) {
        destination.clear();
        destination.or(visible);
    }
}
