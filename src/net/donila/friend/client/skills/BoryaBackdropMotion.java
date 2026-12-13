package net.donila.friend.client.skills;

/** Deterministic, presentation-only motion in the fixed 374x253 panorama coordinates. */
final class BoryaBackdropMotion {
    static final int PORTAL_X=158,PORTAL_Y=158,PORTAL_W=56,PORTAL_H=48;
    static final long REVEAL_MS=1050;
    private BoryaBackdropMotion(){}
    static double reveal(boolean owned,Long purchasedAt,long now){
        if(!owned)return 0;
        return purchasedAt==null?1:BoryaPages.smooth((now-purchasedAt)/(double)REVEAL_MS);
    }
    static int portalX(long now,int i){
        return PORTAL_X+2+(int)Math.floorMod(now/125+i*17L,PORTAL_W-5);
    }
    static int portalY(long now,int i){
        return PORTAL_Y+2+PORTAL_H-6-(int)Math.floorMod(now/90+i*11L,PORTAL_H-5);
    }
    static double pulse(long now,int x,int y){
        return .5+.5*Math.sin(now/440.0+x*.28+y*.19);
    }
    static int rippleX(long now,int i){
        return 250+(int)Math.floorMod(now/150+i*13L,70);
    }
    static int rippleY(int i){return 190+i%3*9;}
}
