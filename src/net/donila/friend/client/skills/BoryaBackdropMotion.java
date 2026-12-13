package net.donila.friend.client.skills;

/** Deterministic, presentation-only motion in the fixed 374x253 panorama coordinates. */
final class BoryaBackdropMotion {
    // Panorama drawn at (-2,-7); these are its measured inner apertures.
    static final int PORTAL_X=159,PORTAL_Y=159,PORTAL_W=52,PORTAL_H=45;
    static final int FIRE_OPEN_X=147,FIRE_OPEN_Y=188,FIRE_OPEN_W=33,FIRE_OPEN_H=26;
    static final int FIRE_X=151,FIRE_W=25,FIRE_BASE=209;
    static final int AXE_X=97,AXE_BASE=196,ARMOR_X=331,ARMOR_BASE=228;
    static int axeTier(java.util.function.ToDoubleFunction<String> skill){
        for(int i=5;i>=1;i--)if(skill.applyAsDouble("и"+i)>0)return i;
        return 0;
    }
    /** Connected flame silhouette: every column reaches the hearth; no sparks
     * or detached pixels, no movement outside the actual brick opening. */
    static int fireHeight(long now,int column,double heat){
        double x=column-(FIRE_W-1)/2.0;
        double t=Math.floorMod(now,3600)/3600.0*2*Math.PI;
        double left=Math.max(0,1-Math.abs(x+6+1.2*Math.sin(t*2))/6.0);
        double mid=Math.max(0,1-Math.abs(x-1.1*Math.sin(t*3))/7.0);
        double right=Math.max(0,1-Math.abs(x-6+.9*Math.cos(t*2))/6.0);
        double flame=Math.max(left*(.70+.14*Math.sin(t*5)),Math.max(mid*(.88+.12*Math.cos(t*4)),right*(.70+.15*Math.cos(t*5))));
        double power=Math.max(0,Math.min(1,heat));
        if(power<=0)return 0;
        return Math.max(1,(int)Math.round(power*(2+18*flame)));
    }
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

    static final int CART_MIN=24,CART_MAX=320,CART_Y=221;
    static final int SHEEP_MIN=105,SHEEP_MAX=129,SHEEP_Y=222;
    static final int FISH_X=292,FISH_WATER_Y=204;
    static int pingPong(long now,long period,int min,int max){
        double phase=Math.floorMod(now,period)/(double)period;
        double t=.5-.5*Math.cos(phase*2*Math.PI);
        return min+(int)Math.round((max-min)*t);
    }
    static int cartX(long now){return pingPong(now,9000,CART_MIN,CART_MAX);}
    static int sheepX(long now){return pingPong(now,6800,SHEEP_MIN,SHEEP_MAX);}
    static double fishJump(long now){
        long phase=Math.floorMod(now,4200);
        if(phase>=1050)return 0;
        return Math.sin(Math.PI*phase/1050.0);
    }
    static int fishX(long now){
        return FISH_X+(int)Math.round(18*Math.min(1,Math.floorMod(now,4200)/1050.0));
    }
    static int fishY(long now){return FISH_WATER_Y-(int)Math.round(20*fishJump(now));}
    static int color(int rgb,double opacity){
        int alpha=(int)Math.round(255*Math.max(0,Math.min(1,opacity)));
        return (alpha<<24)|(rgb&0xFFFFFF);
    }
}
