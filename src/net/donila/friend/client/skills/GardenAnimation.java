package net.donila.friend.client.skills;

/** Time-based presentation only; never changes the skill profile. */
final class GardenAnimation {
    static final long OPEN_MS = 840;
    private static final long WINDOW_MS = 300;
    private static final long NODE_MS = 280;
    private static final long PURCHASE_MS = 700;
    private final long[] boughtAt = {-1, -1, -1, -1, -1};
    private long openedAt = -1;

    void start(long now) {
        if (openedAt < 0) openedAt = now;
    }

    private long elapsed(long now) {
        return openedAt < 0 ? 0 : Math.max(0, now - openedAt);
    }

    private static double smooth(double value) {
        double t = Math.max(0, Math.min(1, value));
        return t * t * (3 - 2 * t);
    }

    boolean ready(long now) {
        return openedAt >= 0 && elapsed(now) >= OPEN_MS;
    }

    float windowScale(long now) {
        return (float)(0.86 + 0.14 * smooth(elapsed(now) / (double)WINDOW_MS));
    }

    float nodeScale(int column, long now) {
        long delay = 160 + 90L * (column - 1);
        return (float)smooth((elapsed(now) - delay) / (double)NODE_MS);
    }

    void purchased(int column, long now) {
        boughtAt[column - 1] = now;
    }

    double purchaseProgress(int column, long now) {
        long time = boughtAt[column - 1];
        return time < 0 ? 1 : Math.max(0, Math.min(1, (now - time) / (double)PURCHASE_MS));
    }

    double growth(int column, boolean owned, long now) {
        if (!owned) return 0;
        return nodeScale(column, now) * smooth(purchaseProgress(column, now));
    }
}
