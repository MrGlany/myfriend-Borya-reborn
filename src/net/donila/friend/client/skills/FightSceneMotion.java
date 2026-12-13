package net.donila.friend.client.skills;

/** Pure layout and motion of the arena; no combat state is modified. */
final class FightSceneMotion {
    static final int WIDTH = 370, HEIGHT = 332;
    static final int SCENE_TOP = 248, GROUND = 306, CAPTION_TOP = 312;
    static final int CAPTION_BORDER = 1, CAPTION_BOTTOM = HEIGHT - 9;
    static final float CAPTION_SCALE = .9f;
    static final int HEAD_SIZE = 28, HEAD_Y = -41;
    static final int HALF_STAGE = 34;
    static final double NODE_DURATION = 600;
    private FightSceneMotion() {}

    /** Center the visible vanilla glyph band, including its shadow, below the top divider. */
    static float captionTextY(int fontHeight, float scale) {
        float top = CAPTION_TOP + CAPTION_BORDER;
        float glyphHeight = Math.max(1, fontHeight - 1) * scale;
        return top + (CAPTION_BOTTOM - top - glyphHeight) / 2f;
    }

    static double pixelScale(int width, int height) {
        double fit = Math.min(width * .78 / WIDTH, height * .88 / HEIGHT);
        return fit >= 1 ? Math.floor(fit * 2) / 2 : Math.max(.25, fit);
    }

    static double nodeStart(int column, int row) {
        return 420 + (column - 1) * 80 + row * 30;
    }

    static double nodeProgress(double elapsed, int column, int row) {
        return Math.max(0, Math.min(1, (elapsed - nodeStart(column, row)) / NODE_DURATION));
    }

    static double purchaseProgress(double elapsed) {
        double t = Math.max(0, Math.min(1, elapsed / 700));
        return t * t * (3 - 2 * t);
    }

    static int center(int column) { return 45 + (column - 1) * 70; }

    static int fighterX(int column,double strike) {
        return center(column)-15+(int)Math.round(5*Math.max(0,Math.min(1,strike)));
    }

    static int jump(int column,double strike,double technique) {
        return column==4?(int)Math.round(5*strike*technique):0;
    }

    static int handX(double strike) { return 7+(int)Math.round(3*strike); }
    static int handY(double strike) { return -15-(int)Math.round(4*strike); }

    enum HeldWeapon { NONE, SWORD, MACE, BOW, CROSSBOW }

    record HandGrip(int x,int y) {}
    record WeaponPose(double gripX,double gripY,double angle,int muzzleX) {}

    static HandGrip handGrip(HeldWeapon weapon,double strike) {
        return switch(weapon) {
            case BOW,CROSSBOW -> new HandGrip(8,-19);
            default -> new HandGrip(handX(strike),handY(strike));
        };
    }

    /** Pivots are the visible handle pixels in the original 16x16 vanilla textures.
     *  Ranged sprites point towards the upper left, unlike melee sprites. */
    static WeaponPose weaponPose(HeldWeapon weapon,double strike) {
        double swing=-32+105*Math.max(0,Math.min(1,strike));
        return switch(weapon) {
            case SWORD -> new WeaponPose(3.5,12.5,swing,0);
            case MACE -> new WeaponPose(4.5,11.5,swing,0);
            case BOW -> new WeaponPose(5.5,5.5,135,2);
            case CROSSBOW -> new WeaponPose(12.5,13.5,135,8);
            case NONE -> throw new IllegalArgumentException("No weapon to render");
        };
    }

    /** Only one acquired weapon can occupy the hand at a time. */
    static HeldWeapon heldWeapon(int column,double sword,double armor,double ranged,long now) {
        long phase=Math.floorMod(now,5600L);
        if(column==2&&ranged>0&&(sword<=0||phase>=2800)) return HeldWeapon.BOW;
        if(column==5) {
            if(ranged>0&&(phase>=4200||(sword<=0&&armor<=0))) return HeldWeapon.CROSSBOW;
            if(armor>0&&(phase>=2100||sword<=0)) return HeldWeapon.MACE;
        }
        if(sword>0) return HeldWeapon.SWORD;
        if(column==5&&ranged>0) return HeldWeapon.CROSSBOW;
        return HeldWeapon.NONE;
    }

    /** One short flight after release; -1 means no projectile. */
    static double arrowFlight(long now) {
        long phase=Math.floorMod(now,1400L);
        return phase>=500&&phase<850?(phase-500)/350.0:-1;
    }

    static double visibility(int owned, int row, int purchasing, double purchase, double reveal) {
        if ((owned & (1 << row)) == 0) return 0;
        return Math.max(0, Math.min(1, reveal)) *
                (row == purchasing ? Math.max(0, Math.min(1, purchase)) : 1);
    }

    /** Short movement cycles: approach, strike, recover, rest. */
    static double strike(int column, long now) {
        double t = Math.floorMod(now + 531L * column, 2800L) / 2800.0;
        if (t < .18 || t > .47) return 0;
        return Math.sin(Math.PI * (t - .18) / .29);
    }

    static int flagWave(int column, int strip, long now) {
        return (int)Math.round(2 * Math.sin(now / 310.0 + strip * .8 + column));
    }

    record Dust(int x, int y, int alpha) {}

    static Dust dust(int column, int index, long now) {
        double p = Math.floorMod(now + column * 291L + index * 417L, 1600L) / 1600.0;
        int x = center(column) + 18 + (int)Math.round((index % 2 == 0 ? -1 : 1) * 9 * p);
        int y = GROUND - 5 - (int)Math.round(15 * p);
        return new Dust(x, y, (int)Math.round(140 * Math.sin(Math.PI * p)));
    }
}
