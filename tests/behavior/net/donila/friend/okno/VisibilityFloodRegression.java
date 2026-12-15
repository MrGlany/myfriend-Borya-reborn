package net.donila.friend.okno;

import java.util.BitSet;

public final class VisibilityFloodRegression {
    private static int finish(VisibilityFlood flood, VisibilityFlood.OpenCell open) {
        int total = 0, slices = 0;
        while (!flood.done()) {
            int used = flood.advance(16384, open);
            if (used <= 0 || used > 16384 || ++slices > 19) throw new AssertionError("Invalid slice");
            total += used;
        }
        return total;
    }

    public static void main(String[] args) {
        VisibilityFlood flood = new VisibilityFlood(80, 48);
        flood.seed(1, 1, 1);
        int total = finish(flood, (x, y, z) -> x != 40);
        BitSet first = new BitSet();
        flood.copyVisibleTo(first);
        if (total != 40 * 48 * 80 || first.cardinality() != total)
            throw new AssertionError("Closed wall crossed or reachable region lost");

        flood.reset();
        if (!flood.done() || !flood.sameVisible(new BitSet())) throw new AssertionError("Reset left traversal state");
        flood.seed(79, 47, 79);
        total = finish(flood, (x, y, z) -> x != 40);
        BitSet second = new BitSet();
        flood.copyVisibleTo(second);
        if (total != 39 * 48 * 80 || second.cardinality() != total || first.intersects(second)
                || first.cardinality() != 40 * 48 * 80)
            throw new AssertionError("Reused traversal leaked previous visibility");

        // Abort a partially completed scan, then reuse the same scratch on an open volume.
        flood.reset();
        flood.seed(0, 0, 0);
        flood.advance(100, (x, y, z) -> true);
        flood.reset();
        flood.seed(0, 0, 0);
        total = finish(flood, (x, y, z) -> true);
        flood.copyVisibleTo(second);
        if (total != 80 * 48 * 80 || second.cardinality() != total)
            throw new AssertionError("Open volume incomplete after cancellation");

        VisibilityFlood local = new VisibilityFlood(13, 13);
        VisibilityFlood other = new VisibilityFlood(13, 13);
        local.seed(0, 0, 0);
        other.seed(12, 12, 12);
        local.advance(1, (x, y, z) -> false);
        local.reset();
        if (finish(other, (x, y, z) -> true) != 13 * 13 * 13)
            throw new AssertionError("Independent traversal state shared");
        local.seed(0, 0, 0);
        if (finish(local, (x, y, z) -> false) != 1)
            throw new AssertionError("Local scratch retained previous scan");
        local.copyVisibleTo(second);
        if (second.cardinality() != 1 || !second.get(0) || !local.sameVisible(second))
            throw new AssertionError("Snapshot destination not replaced");
        System.out.println("VisibilityFlood regression passed (reuse, cancellation, snapshot isolation)");
    }
}
