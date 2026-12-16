package net.donila.friend.client;

/** Shared render-only swing math, independent of world and frame rate. */
final class SwingPose {
    private SwingPose() {}
    static float phase(float value) {
        return Float.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
    }
    static float weight(float value) {
        float p=phase(value);
        return Math.min(1,Math.min(p*12,(1-p)*10));
    }
    static String mirrorBone(String name) {
        if(name.startsWith("right")) return "left"+name.substring(5);
        if(name.startsWith("left")) return "right"+name.substring(4);
        return name;
    }
}
