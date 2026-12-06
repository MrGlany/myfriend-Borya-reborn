package net.donila.friend.move;

/**
 * Измеряет реальное перемещение и приближение к цели независимо от того,
 * есть ли формально маршрут. Не зависит от Minecraft; проверяется отдельно.
 * Все интервалы — серверные тики, расстояния — блоки.
 */
public final class RouteProgress {
    private static final int RETRY_STILL = 240;
    private static final int RETRY_NO_APPROACH = 600;
    private static final int RECOVER_STILL = 600;
    private static final int RECOVER_NO_APPROACH = 1200;
    private static final double MOVEMENT_SQ = 1.0;
    private static final double TARGET_SHIFT_SQ = 64.0;
    private static final double APPROACH = 1.0;

    private boolean initialized;
    private int lastMotion;
    private int lastApproach;
    private double motionX, motionY, motionZ;
    private double targetX, targetY, targetZ;
    private double bestDistance;

    public void observe(int tick, double x, double y, double z,
                        double goalX, double goalY, double goalZ) {
        if (!initialized) {
            initialized = true;
            lastMotion = tick;
            motionX = x;
            motionY = y;
            motionZ = z;
            updateTarget(tick, x, y, z, goalX, goalY, goalZ);
            return;
        }
        if (distanceSq(x, y, z, motionX, motionY, motionZ) >= MOVEMENT_SQ) {
            lastMotion = tick;
            motionX = x;
            motionY = y;
            motionZ = z;
        }
        if (distanceSq(goalX, goalY, goalZ, targetX, targetY, targetZ) >= TARGET_SHIFT_SQ) {
            // Движение хозяина не считается движением Бори.
            updateTarget(tick, x, y, z, goalX, goalY, goalZ);
            return;
        }
        double distance = Math.sqrt(distanceSq(x, y, z, targetX, targetY, targetZ));
        if (bestDistance - distance >= APPROACH) {
            bestDistance = distance;
            lastApproach = tick;
        }
    }

    private void updateTarget(int tick, double x, double y, double z,
                              double goalX, double goalY, double goalZ) {
        targetX = goalX;
        targetY = goalY;
        targetZ = goalZ;
        bestDistance = Math.sqrt(distanceSq(x, y, z, goalX, goalY, goalZ));
        lastApproach = tick;
    }

    /** Advancing along a detour is real progress even if the owner is farther away. */
    public void routeAdvanced(int tick) { if (initialized) lastApproach = tick; }

    public boolean shouldRetry(int tick, boolean executing) {
        return initialized && (tick - lastMotion >= RETRY_STILL || !executing && tick - lastApproach >= RETRY_NO_APPROACH);
    }

    public boolean shouldRecover(int tick, boolean executing) {
        return initialized && (tick - lastMotion >= RECOVER_STILL || !executing && tick - lastApproach >= RECOVER_NO_APPROACH);
    }

    public boolean shouldRetry(int tick) {
        return initialized && (tick - lastMotion >= RETRY_STILL
                || tick - lastApproach >= RETRY_NO_APPROACH);
    }

    public boolean shouldRecover(int tick) {
        return initialized && (tick - lastMotion >= RECOVER_STILL
                || tick - lastApproach >= RECOVER_NO_APPROACH);
    }

    public void reset() {
        initialized = false;
    }

    private static double distanceSq(double ax, double ay, double az,
                                     double bx, double by, double bz) {
        double dx = ax - bx;
        double dy = ay - by;
        double dz = az - bz;
        return dx * dx + dy * dy + dz * dz;
    }
}
