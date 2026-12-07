package net.donila.friend.okno;

public final class VisibilityFloodRegression {
    public static void main(String[] args) {
        VisibilityFlood flood = new VisibilityFlood(80, 48);
        flood.seed(1, 1, 1);
        int total = 0;
        int slices = 0;
        while (!flood.done()) {
            int used = flood.advance(16384, (x, y, z) -> x != 40);
            if (used <= 0 || used > 16384 || ++slices > 19) throw new AssertionError("Invalid slice");
            total += used;
        }
        if (total != 40 * 48 * 80 || flood.visible().cardinality() != total)
            throw new AssertionError("Closed wall crossed or reachable region lost");
        VisibilityFlood open = new VisibilityFlood(80, 48);
        open.seed(0, 0, 0);
        total = 0;
        while (!open.done()) total += open.advance(16384, (x, y, z) -> true);
        if (total != 80 * 48 * 80) throw new AssertionError("Open volume incomplete");
        System.out.println("VisibilityFlood regression passed");
    }
}
