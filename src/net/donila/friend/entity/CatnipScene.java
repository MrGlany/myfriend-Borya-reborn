package net.donila.friend.entity;

/** Shared server/client timeline. Zero is inactive; the last tick is fully standing. */
public final class CatnipScene {
    public static final int DURATION = 140;
    public static final int BITE = 94;
    private CatnipScene() {}

    /** Entity-local playback clock; interpolates render frames even between tracking packets. */
    public static final class VisualClock {
        private float previous, current;
        private int last;
        public void advance(int server) {
            if (server<=0) { previous=current=0; last=0; return; }
            if (last==0 || server<last) { previous=current=server; last=server; return; }
            previous=current;
            float error=server-current;
            // Correct packet jitter gradually rather than teleporting the model to each update.
            float rate=Math.max(0.65f,Math.min(1.35f,1+error*0.12f));
            current=Math.min(DURATION,Math.min(server+4,current+rate));
            current=Math.max(previous,current);
            last=server;
        }
        public float sample(int server,float partial) {
            if (server<=0) return 0;
            if (last==0 || server<last) return server;
            return previous+(current-previous)*Math.max(0,Math.min(1,partial));
        }
    }
    public static boolean showsLeaf(int tick) { return tick > 0 && tick < BITE; }
    public static boolean chewing(int tick) { return tick >= 58 && tick < BITE; }
    public static boolean bite(int tick) { return tick == BITE; }
    public static float ease(float from, float to, float tick) {
        float t=Math.max(0,Math.min(1,(tick-from)/(to-from)));
        return t*t*(3-2*t);
    }
    public static float seated(float tick) { return CatnipPose.sit(tick); }
    public static float sniff(float tick) { return ease(20,36,tick)*(1-ease(51,58,tick)); }
    public static float chew(float tick) { return ease(52,60,tick)*(1-ease(89,BITE,tick)); }
    public static float delight(float tick) { return ease(BITE,104,tick)*(1-ease(114,126,tick)); }
    public static float eyelids(float tick) {
        return 34*CatnipPose.sniff(tick)+22*CatnipPose.chew(tick)+76*CatnipPose.joy(tick);
    }
}
