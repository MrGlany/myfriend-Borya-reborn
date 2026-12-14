package net.donila.friend.entity;

/**
 * Original choreography for the slim humanoid rig, in model pixels and radians.
 * Independent overlapping tracks, no allocations or world queries while sampling.
 */
public final class CatnipPose {
    public static final float LEAF_SCALE=0.27f;
    public static final float GRIP_Y=9.7f, GRIP_Z=-1.1f;
    private CatnipPose() {}
    private static float envelope(float t,float a,float b,float c,float d) {
        return CatnipScene.ease(a,b,t)*(1-CatnipScene.ease(c,d,t));
    }
    private static float wave(float t,float speed) { return (float)Math.sin(t*speed); }
    public static float sit(float t) { return CatnipScene.ease(1,20,t)*(1-CatnipScene.ease(119,140,t)); }
    public static float inspect(float t) { return envelope(t,16,30,45,54); }
    public static float sniff(float t) { return envelope(t,30,35,48,55); }
    public static float chew(float t) { return envelope(t,52,59,88,94); }
    public static float joy(float t) { return envelope(t,94,101,114,124); }
    public static float lift(float t) { return envelope(t,19,33,90,102); }
    public static float nibble(float t) { return chew(t)*wave(t-58,0.65f); }
    public static float leg(float t) { return -1.60f*sit(t); }
    // Model space: right leg is at negative X, left at positive X.
    // A forward-pitched leg extends toward -Z, so +yaw spreads the right foot outward.
    public static float rightLegYaw(float t) { return 0.14f*sit(t); }
    public static float leftLegYaw(float t) { return -0.19f*sit(t); }
    // The lower edge of a 12x4 leg stays on the floor throughout the transition.
    public static float hipDrop(float angle) {
        return Math.max(0,12-12*(float)Math.cos(angle)-2*Math.abs((float)Math.sin(angle)));
    }
    public static float bodyPitch(float t) {
        float s=sit(t);
        return (0.055f+0.12f*sniff(t)+0.085f*chew(t)-0.07f*joy(t)
            +0.018f*wave(t,0.19f))*s +0.28f*envelope(t,1,7,12,22)
            +0.22f*envelope(t,118,124,132,140);
    }
    public static float headPitch(float t) {
        return 0.14f+0.19f*inspect(t)+0.10f*sniff(t)*wave(t-30,0.8f)
            +0.15f*chew(t)+0.055f*nibble(t)-0.22f*joy(t);
    }
    public static float headYaw(float t) {
        return -0.07f*inspect(t)+0.14f*joy(t)*wave(t-94,0.29f);
    }
    public static float headRoll(float t) {
        return 0.12f*inspect(t)-0.07f*sniff(t)+0.16f*joy(t)*wave(t-94,0.25f);
    }
    // Palm stays below the eyes: the old -2.03 rad arm raised the large sprite into them.
    public static float leftPitch(float t) {
        return -0.52f-0.77f*lift(t)-0.19f*sniff(t)-0.16f*chew(t)-0.075f*nibble(t);
    }
    public static float leftYaw(float t) { return 0.12f+0.45f*lift(t)+0.05f*sniff(t); }
    public static float leftRoll(float t) { return -0.05f+0.03f*inspect(t); }
    public static float rightPitch(float t) {
        return -0.63f-0.15f*inspect(t)+0.13f*joy(t)*wave(t-94,0.35f);
    }
    public static float rightRoll(float t) { return 0.11f+0.05f*joy(t); }
    public static float gripTwist(float t) { return 0.24f*inspect(t)+0.11f*nibble(t); }
}
