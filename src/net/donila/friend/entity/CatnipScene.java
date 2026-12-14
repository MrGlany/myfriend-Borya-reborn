package net.donila.friend.entity;

/** Shared server/client timeline. Zero is inactive; the last tick is fully standing. */
public final class CatnipScene {
    public static final int DURATION = 140;
    public static final int BITE = 94;
    private CatnipScene() {}
    public static boolean showsLeaf(int tick) { return tick > 0 && tick < BITE; }
    public static boolean chewing(int tick) { return tick >= 58 && tick < BITE; }
    public static boolean bite(int tick) { return tick == BITE; }
    public static float ease(float from, float to, float tick) {
        float t=Math.max(0,Math.min(1,(tick-from)/(to-from)));
        return t*t*(3-2*t);
    }
    public static float seated(float tick) { return ease(1,21,tick)*(1-ease(119,DURATION,tick)); }
    public static float sniff(float tick) { return ease(20,36,tick)*(1-ease(51,58,tick)); }
    public static float chew(float tick) { return ease(52,60,tick)*(1-ease(89,BITE,tick)); }
    public static float delight(float tick) { return ease(BITE,104,tick)*(1-ease(114,126,tick)); }
    public static float eyelids(float tick) {
        return 34*sniff(tick)+22*chew(tick)+82*delight(tick);
    }
}
