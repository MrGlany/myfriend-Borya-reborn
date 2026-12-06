package net.donila.friend.move;

import java.util.Locale;

/** Conservative limits; tune only after measuring server MSPT and heap use. */
public enum NavigationProfile {
    ECONOMIC(1, 96, 768, 12, 1, 600, 1500, 40000),
    BALANCED(2, 160, 1536, 24, 2, 1200, 3000, 120000),
    MAXIMUM(4, 160, 3072, 32, 3, 1600, 4000, 240000);

    public final int threads, radius, sections, columnsPerTick, captureMillis, normalMillis, longMillis, longNodes;
    NavigationProfile(int threads, int radius, int sections, int columnsPerTick, int captureMillis,
                      int normalMillis, int longMillis, int longNodes) {
        this.threads = threads;
        this.radius = radius;
        this.sections = sections;
        this.columnsPerTick = columnsPerTick;
        this.captureMillis = captureMillis;
        this.normalMillis = normalMillis;
        this.longMillis = longMillis;
        this.longNodes = longNodes;
    }

    public long captureBudgetNanos(boolean lagging) {
        return captureMillis * (lagging ? 500_000L : 1_000_000L);
    }

    public int captureColumns(boolean lagging) {
        return lagging ? Math.max(1, columnsPerTick / 2) : columnsPerTick;
    }

    public int workers(int processors) {
        return Math.max(1, Math.min(threads, Math.max(1, processors - 2)));
    }

    public static NavigationProfile parse(String raw) {
        if (raw != null) {
            try { return valueOf(raw.trim().toUpperCase(Locale.ROOT)); }
            catch (IllegalArgumentException ignored) {}
        }
        return BALANCED;
    }
}
