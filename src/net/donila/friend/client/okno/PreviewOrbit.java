package net.donila.friend.client.okno;

/** Render-independent orbit and foreground cut geometry for the H window. */
final class PreviewOrbit {
    static final float CUT_MARGIN = 0.18f;
    static final float FLOOR_MARGIN = 0.035f;
    private float yaw = Float.NaN;
    private float pitch = 30.0f;
    private boolean grabbed;
    private boolean manual;

    void reset() {
        yaw = Float.NaN;
        pitch = 30.0f;
        grabbed = false;
        manual = false;
    }

    void grab() { grabbed = true; }
    void release() { grabbed = false; }

    void drag(double horizontal, double vertical) {
        if (!grabbed || !Double.isFinite(horizontal) || !Double.isFinite(vertical)) return;
        if (horizontal == 0.0 && vertical == 0.0) return;
        if (Float.isNaN(yaw)) yaw = 0.0f;
        manual = true;
        yaw = wrap(yaw + (float)(horizontal * 240.0));
        pitch = Math.max(-10.0f, Math.min(80.0f, pitch + (float)(vertical * 120.0)));
    }

    void update(float targetYaw, float targetPitch, float dt) {
        if (Float.isNaN(yaw)) {
            yaw = wrap(targetYaw);
            pitch = targetPitch;
        } else if (!manual && !grabbed) {
            float blend = 1.0f - (float)Math.exp(-Math.max(0.0f, dt) / 0.5f);
            yaw = wrap(yaw + wrap(targetYaw - yaw) * blend);
            pitch += (targetPitch - pitch) * blend;
        }
    }

    float yaw() { return yaw; }
    float pitch() { return pitch; }

    private static float wrap(float angle) {
        float wrapped = angle % 360.0f;
        return wrapped >= 180.0f ? wrapped - 360.0f : wrapped < -180.0f ? wrapped + 360.0f : wrapped;
    }

    // Keep this predicate aligned with okno_mir.fsh. All positions are camera-relative.
    static boolean cuts(double x, double y, double z, double fx, double fy, double fz,
                        double feet, double radius) {
        double lengthSq = fx*fx + fy*fy + fz*fz;
        if (lengthSq < 0.0001) return false;
        double t = (x*fx + y*fy + z*fz) / lengthSq;
        if (t < 0.0 || t >= 1.0 - CUT_MARGIN / Math.sqrt(lengthSq)) return false;
        boolean near = t < 0.24;
        if (!near && y <= feet - FLOOR_MARGIN) return false;
        double r = near ? Math.max(radius, 1.25) : radius;
        double dx = x - fx*t, dy = y - fy*t, dz = z - fz*t;
        return dx*dx + dy*dy + dz*dz < r*r;
    }
}
