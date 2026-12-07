/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import net.donila.friend.McFriend;
import net.minecraft.server.MinecraftServer;

public final class TickMeter {
    private static final double BUDGET_MS = 50.0;
    private static final double LOUD_MS = 25.0;
    private static final double CEILING_MS = 25.0;
    private static double afterMs = 5.0;
    private static final double EASE = 0.1;
    private static long searchEnded;
    private static long began;
    private static double searchMs;
    private static int searches;
    private static long lastWarn;
    private static double lastTickMillis;

    /** Most recent completed tick measured by the existing server callbacks. */
    public static double lastTickMillis() { return lastTickMillis; }

    private TickMeter() {
    }

    public static void searched(double ms) {
        searchMs += ms;
        ++searches;
        searchEnded = System.nanoTime();
    }

    public static double spent() {
        return (double)(System.nanoTime() - began) / 1000000.0;
    }

    public static double spare() {
        return 25.0 - TickMeter.spent() - afterMs;
    }

    public static void begin(MinecraftServer server) {
        began = System.nanoTime();
    }

    public static void end(MinecraftServer server) {
        long now = System.nanoTime();
        double ms = (double)(now - began) / 1000000.0;
        lastTickMillis = ms;
        if (searches > 0 && searchEnded > began) {
            double after = (double)(now - searchEnded) / 1000000.0;
            afterMs += (after - afterMs) * 0.1;
        }
        double theirs = ms - searchMs;
        if (ms >= 50.0 || theirs >= 25.0) {
            // Не засорять лог сотнями строк подряд: раз в 5 секунд,
            // но крупные просадки от 200 мс — сразу.
            long wall = System.currentTimeMillis();
            if (wall - lastWarn >= 5000L || ms >= 200.0) {
                McFriend.LOGGER.warn("ТИК РАСТЯНУЛСЯ: {} мс (норма {}) | поиск пути {} мс за {} раз | виноват {}", new Object[]{String.format("%.1f", ms), String.format("%.0f", 50.0), String.format("%.1f", searchMs), searches, theirs >= 25.0 ? "НЕ МЫ — игра" : "мы, и это перебор"});
                lastWarn = wall;
            }
        }
        searchMs = 0.0;
        searches = 0;
    }
}

