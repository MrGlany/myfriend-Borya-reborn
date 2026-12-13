package net.donila.friend.client.skills;

import net.donila.friend.McFriend;
import net.donila.friend.talk.Язык;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** A medieval training yard, separate from the fully interactive combat tree. */
@Environment(EnvType.CLIENT)
final class FightWindowArt {
    private static final int H = FightSceneMotion.HEIGHT;
    private static final int GROUND = FightSceneMotion.GROUND;
    private static final int[] FLAG = {0xFFAD613A, 0xFFA88843, 0xFFAA5044, 0xFF398D8A, 0xFF9163A8};
    private static final int[] ARMOR = {0xFF9C754F, 0xFFCCD0CD, 0xFF64D8CD, 0xFF534A61};
    private static final String[] NUM = {"I","II","III","IV","V"};
    private static final String[] LABEL = {"mcfriend.ui.arena.training","mcfriend.ui.arena.archery",
            "mcfriend.ui.arena.guard","mcfriend.ui.arena.duel","mcfriend.ui.arena.champion"};
    private static final Identifier FACE = McFriend.id("textures/gui/sprites/skills/face_1.png");
    private static final Identifier OAK = block("oak_planks");
    private static final Identifier STONE = block("stone_bricks");
    private static final Identifier GRASS = block("grass_block_side");
    private static final Identifier HAY = block("hay_block_side");
    private static final Identifier TARGET = block("target_side");
    private static final Identifier[] SWORDS = {item("wooden_sword"),item("stone_sword"),
            item("iron_sword"),item("diamond_sword"),item("netherite_sword")};
    private static final Identifier BOW = item("bow");
    private static final Identifier MACE = item("mace");
    private static final Identifier CROSSBOW = item("crossbow_standby");


    private FightWindowArt() {}

    private static Identifier block(String name) { return Identifier.ofVanilla("textures/block/" + name + ".png"); }
    private static Identifier item(String name) { return Identifier.ofVanilla("textures/item/" + name + ".png"); }

    static void header(DrawContext g) {
        g.fill(9,9,361,49,0xFF3B251C);
        for (int x=9;x<=345;x+=16) tile(g,OAK,x,9,16);
        g.fill(9,9,361,25,0x70452619);
        g.fill(9,25,361,48,0xFF422D20);
        g.fill(9,26,361,27,0xFF9E7848);
        g.fill(9,46,361,49,0xFF241A15);
        g.fill(9,46,361,47,0xFFC09958);
        // The entire header is reserved for the title, level, experience and points.
    }

    static void treeBackdrop(DrawContext g) {
        // A single castle courtyard wall, not individual technology compartments.
        g.fill(9,49,361,235,0xFF6D5240);
        for (int y=49,row=0;y<235;y+=16,row++) {
            g.fill(9,y,361,Math.min(y+1,235),0xFF947158);
            g.fill(9,Math.min(y+15,234),361,Math.min(y+16,235),0xFF4D392D);
            for (int x=9+(row%2)*14;x<361;x+=28)
                g.fill(x,y,x+1,Math.min(y+16,235),0xFF513C30);
        }
        // Cloth pennants hang from the wall between the five sets of skill nodes.
        for(int col=1;col<=5;col++) {
            int cx=FightSceneMotion.center(col);
            int c=FLAG[col-1];
            g.fill(cx-29,52,cx+29,54,0xFF38271D);
            g.fill(cx-27,54,cx-22,225,0xFF432D25);
            g.fill(cx+22,54,cx+27,225,0xFF432D25);
            g.fill(cx-22,54,cx+22,224,shade(c,.43));
            g.fill(cx-20,55,cx-19,224,shade(c,.58));
            g.fill(cx+19,55,cx+20,224,shade(c,.58));
            for (int y=224;y<234;y++) {
                int inset=y-224;
                g.fill(cx-22+inset*2,y,cx+22-inset*2,y+1,shade(c,.43));
            }
        }
        g.fill(9,230,361,235,0xFF432D20);
        g.fill(9,231,361,232,0xFFB88C56);
    }

    static void arenaBackdrop(DrawContext g, TextRenderer text, long now) {
        // An uninterrupted sunset panorama with distant castle and grassy hills.
        g.fill(9,235,361,H-9,0xFF35251B);
        g.fill(9,245,361,GROUND,0xFFB28460);
        g.fill(9,245,361,258,0xFF80697A);
        g.fill(9,258,361,270,0xFFC18E71);
        g.fill(9,270,361,283,0xFFE3AB79);
        g.fill(9,283,361,GROUND,0xFF847B59);
        g.fill(299,252,313,266,0xFFFFDA9C);
        // Battlements and towers on the horizon, deliberately irregular silhouette.
        castle(g,11,266,61,0xFF796A66);
        castle(g,134,262,61,0xFF796A66);
        castle(g,257,266,86,0xFF796A66);
        for(int x=9;x<361;x+=12) {
            int y=285+(int)Math.round(3*Math.sin(x*.09)+2*Math.sin(x*.19));
            g.fill(x,y,Math.min(361,x+12),GROUND,0xFF62694D);
        }
        // Shared path and grass along the whole arena. Texture tiles are aligned.
        for(int x=9;x<=345;x+=16) {
            // Only the upper grass band is visible; captions have a solid separate strip.
            g.drawTexture(GRASS,x,GROUND,16,5,0.0f,0.0f,16,5,16,16);
        }
        g.fill(9,GROUND+5,361,H-9,0xFF3B281E);
        g.fill(9,235,361,248,0xFF38261C);
        g.fill(9,235,361,236,0xFFE6B675);
        g.fill(9,247,361,248,0xFF9E7848);
        g.drawCenteredTextWithShadow(text,Язык.ui("mcfriend.ui.arena.title"),185,238,0xFFFFD89C);
        // Background fence line, no vertical separators.
        g.fill(10,GROUND-12,360,GROUND-10,0xFF493724);
        g.fill(10,GROUND-6,360,GROUND-4,0xFF493724);
        for(int x=11;x<361;x+=19) {
            g.fill(x,GROUND-15,x+2,GROUND,0xFF7E5F37);
            g.fill(x,GROUND-15,x+2,GROUND-14,0xFFB18A50);
        }
    }

    private static void castle(DrawContext g,int x,int y,int width,int c) {
        g.fill(x,y,x+width,285,c);
        for(int i=x;i<x+width;i+=10) g.fill(i,y-5,Math.min(i+5,x+width),y,c);
        for(int i=x+3;i<x+width;i+=25) {
            g.fill(i,y-10,i+9,285,c);
            g.fill(i+2,y-7,i+4,y-3,0xFF514B50);
        }
    }

    static void stage(DrawContext g, int col, int owned, int purchasing,
                      double purchase, double reveal, long now) {
        int cx=FightSceneMotion.center(col);
        flag(g,cx-30,254,col,FLAG[col-1],now);
        int target=cx+19;
        switch(col) {
            case 1 -> strawDummy(g,target,GROUND);
            case 2 -> archeryTarget(g,target,GROUND);
            case 3 -> guardDummy(g,target,GROUND,false);
            case 4 -> guardDummy(g,target,GROUND,true);
            case 5 -> champion(g,target,GROUND);
            default -> throw new IllegalArgumentException("Invalid combat tier");
        }
        double sword=FightSceneMotion.visibility(owned,0,purchasing,purchase,reveal);
        double armor=FightSceneMotion.visibility(owned,1,purchasing,purchase,reveal);
        double ranged=FightSceneMotion.visibility(owned,2,purchasing,purchase,reveal);
        double technique=FightSceneMotion.visibility(owned,3,purchasing,purchase,reveal);
        var hand=FightSceneMotion.heldWeapon(col,sword,armor,ranged,now);
        double strength=switch(hand) {
            case SWORD -> sword;
            case MACE -> armor;
            case BOW,CROSSBOW -> ranged;
            case NONE -> 0;
        };
        boolean melee=hand==FightSceneMotion.HeldWeapon.SWORD||hand==FightSceneMotion.HeldWeapon.MACE;
        double strike=melee?FightSceneMotion.strike(col,now)*strength:0;
        int bx=FightSceneMotion.fighterX(col,strike);
        int jump=FightSceneMotion.jump(col,strike,technique);
        boolean blocking=col==3&&technique>0;
        // Shadow stays on the terrain; body, head, legs, armor and hands share one transform.
        g.fill(bx-9,GROUND-1,bx+10,GROUND+1,0x703D2C20);
        fighter(g,bx,GROUND-jump,col,col<=4?armor:0,hand,strength,strike,blocking?technique:0);
        if(hand==FightSceneMotion.HeldWeapon.BOW||hand==FightSceneMotion.HeldWeapon.CROSSBOW) {
            double flight=FightSceneMotion.arrowFlight(now);
            if(flight>=0) {
                var grip=FightSceneMotion.handGrip(hand,strike);
                int start=bx+grip.x()+1+FightSceneMotion.weaponPose(hand,strike).muzzleX();
                int y=GROUND-jump+grip.y()+1;
                int x=(int)Math.round(start+(target-start)*flight);
                g.fill(x-4,y,x+1,y+1,0xFFDFD3BA);
                g.fill(x,y-1,x+2,y+2,0xFFB6A88D);
            }
        }
        if(col==4&&ranged>0&&strike>.82)
            g.fill(target-5,GROUND-25,target+5,GROUND-17,0x55FFD99C);
        if(col==5&&technique>0) {
            int pulse=(int)(100+70*Math.sin(now/220.0));
            g.fill(target,GROUND-39,target+1,GROUND-34,(pulse<<24)|0xFFE49C);
            g.fill(target-2,GROUND-37,target+3,GROUND-36,(pulse<<24)|0xFFE49C);
        }
        if(strike>.40) for(int i=0;i<3;i++) {
            var dust=FightSceneMotion.dust(col,i,now);
            g.fill(dust.x(),dust.y(),dust.x()+2,dust.y()+1,(dust.alpha()<<24)|0xE6C28D);
        }
        if(purchasing>=0&&purchase<1) for(int i=0;i<8;i++) {
            double a=i*Math.PI/4;
            int x=bx+(int)Math.round(Math.cos(a)*(4+15*purchase));
            int y=GROUND-jump-22+(int)Math.round(Math.sin(a)*(3+12*purchase)-6*purchase);
            int alpha=(int)(220*(1-purchase));
            g.fill(x,y,x+2,y+2,(alpha<<24)|0xFFD58C);
        }
    }

    static void caption(DrawContext g,TextRenderer text,int col,int owned) {
        int cx=FightSceneMotion.center(col);
        int y=FightSceneMotion.CAPTION_TOP;
        g.fill(cx-33,y,cx+33,FightSceneMotion.CAPTION_BOTTOM,0xFF3F2B20);
        g.fill(cx-33,y,cx+33,y+FightSceneMotion.CAPTION_BORDER,0xFF937044);
        String label=NUM[col-1]+" "+Язык.ui(LABEL[col-1]);
        float scale=Math.min(FightSceneMotion.CAPTION_SCALE,60f/Math.max(1,text.getWidth(label)));
        var pose=g.getMatrices();
        pose.push();
        pose.translate(cx,FightSceneMotion.captionTextY(text.fontHeight,scale),0);
        pose.scale(scale,scale,1);
        g.drawCenteredTextWithShadow(text,label,0,0,owned!=0?0xFFFFD58F:0xFFC0A998);
        pose.pop();
    }

    /** Feet are the origin. Equipment is attached to the animated hand, not the scene. */
    private static void fighter(DrawContext g,int x,int ground,int col,double armor,
                                FightSceneMotion.HeldWeapon hand,double strength,double strike,
                                double blocking) {
        var pose=g.getMatrices();
        pose.push();
        pose.translate(x,ground,0);
        int cloth=0xFF29262A, edge=0xFF484044;
        int legs=hand==FightSceneMotion.HeldWeapon.NONE?0:(int)Math.round(strike*2);
        // Torso, neck, feet and the rear arm. The neck overlaps the actual visible head.
        g.fill(-5,-21,6,-7,cloth);
        g.fill(-3,-23,4,-18,cloth);
        g.fill(-8,-20,-4,-9,edge);
        g.fill(-5,-8,-1,0,cloth);
        g.fill(2,-8,6,-legs,cloth);
        g.fill(-6,-2,0,0,0xFF17171A);
        g.fill(1,-2-legs,7,-legs,0xFF17171A);
        if(armor>0) {
            int metal=ARMOR[col-1];
            g.fill(-5,-20,6,-8,withAlpha(metal,armor));
            g.fill(-7,-20,-3,-16,withAlpha(metal,armor));
            g.fill(4,-20,8,-16,withAlpha(metal,armor));
            g.fill(-3,-18,4,-17,withAlpha(0xFFE5D3B4,armor));
            g.fill(-4,-10,5,-9,withAlpha(shade(metal,.6),armor));
        }
        // Draw the standalone 64x64 face, not an atlas sprite: fractional GUI transforms
        // can sample an adjacent atlas texel along the otherwise transparent canvas edge.
        // Preserve the full canvas and the original neck alignment (also for resource packs).
        g.drawTexture(FACE,-FightSceneMotion.HEAD_SIZE/2,FightSceneMotion.HEAD_Y,
                FightSceneMotion.HEAD_SIZE,FightSceneMotion.HEAD_SIZE,0.0f,0.0f,64,64,64,64);
        var grip=FightSceneMotion.handGrip(hand,strike);
        int hx=grip.x(),hy=grip.y();
        // Upper arm and forearm terminate exactly at the grip.
        g.fill(4,-18,8,-13,armor>0?ARMOR[col-1]:edge);
        g.fill(Math.min(6,hx),Math.min(-15,hy),Math.max(6,hx)+3,Math.max(-15,hy)+3,cloth);
        if(blocking>0) shield(g,-8,-14,blocking);
        if(hand!=FightSceneMotion.HeldWeapon.NONE) {
            Identifier tex=switch(hand) {
                case SWORD -> SWORDS[col-1];
                case MACE -> MACE;
                case BOW -> BOW;
                case CROSSBOW -> CROSSBOW;
                default -> throw new IllegalStateException("No held item");
            };
            heldItem(g,tex,hx+1,hy+1,FightSceneMotion.weaponPose(hand,strike),strength);
            g.fill(hx,hy,hx+3,hy+3,0xFF29262A);
        }
        pose.pop();
    }

    private static void strawDummy(DrawContext g,int x,int ground) {
        g.fill(x-2,ground-26,x+3,ground,0xFF573A24);
        g.fill(x-10,ground-21,x+11,ground-17,0xFF9E7444);
        tile(g,HAY,x-7,ground-29,14);
        g.fill(x-7,ground-29,x+7,ground-28,0xFFE0B964);
        g.fill(x-8,ground-2,x+9,ground,0xFF624321);
    }

    private static void archeryTarget(DrawContext g,int x,int ground) {
        g.fill(x-2,ground-20,x+3,ground,0xFF63492D);
        g.fill(x-9,ground-2,x+10,ground,0xFF725536);
        tile(g,TARGET,x-10,ground-30,20);
        g.drawBorder(x-10,ground-30,20,20,0xFF725039);
    }

    private static void guardDummy(DrawContext g,int x,int ground,boolean creeper) {
        g.fill(x-2,ground-22,x+2,ground,0xFF523E2C);
        int body=creeper?0xFF688B4B:0xFFB8BDB1;
        g.fill(x-6,ground-20,x+7,ground-6,body);
        g.fill(x-8,ground-27,x+9,ground-16,body);
        g.fill(x-6,ground-25,x-3,ground-22,0xFF343E31);
        g.fill(x+3,ground-25,x+6,ground-22,0xFF343E31);
        if(creeper) {
            g.fill(x-2,ground-22,x+3,ground-17,0xFF343E31);
            g.fill(x-4,ground-19,x+5,ground-17,0xFF343E31);
        } else shield(g,x+5,ground-12,1);
        g.fill(x-9,ground-2,x+10,ground,0xFF624321);
    }

    private static void champion(DrawContext g,int x,int ground) {
        g.drawTexture(STONE,x-10,ground-9,20,9,0.0f,0.0f,16,8,16,16);
        g.fill(x-13,ground-10,x+13,ground-8,0xFFD4AE67);
        g.fill(x-8,ground-28,x+9,ground-11,0xFF674A32);
        g.fill(x-9,ground-30,x+10,ground-27,0xFFD9B46C);
        g.fill(x-7,ground-34,x+8,ground-30,0xFFF0CD73);
        g.fill(x-7,ground-36,x-4,ground-33,0xFFF0CD73);
        g.fill(x-1,ground-38,x+2,ground-33,0xFFF0CD73);
        g.fill(x+5,ground-36,x+8,ground-33,0xFFF0CD73);
        g.fill(x-2,ground-25,x+3,ground-20,0xFFF2CC70);
    }

    private static void shield(DrawContext g,int x,int y,double a) {
        g.fill(x-5,y-7,x+6,y+5,withAlpha(0xFF523B28,a));
        g.fill(x-4,y-6,x+5,y+4,withAlpha(0xFFC4B29B,a));
        g.fill(x-3,y-5,x+4,y+2,withAlpha(0xFFA74B3A,a));
        g.fill(x-3,y+4,x+4,y+6,withAlpha(0xFFC4B29B,a));
        g.fill(x-1,y+6,x+2,y+8,withAlpha(0xFFC4B29B,a));
        g.fill(x-1,y-3,x+2,y+2,withAlpha(0xFFD1B579,a));
    }

    private static void flag(DrawContext g,int x,int y,int col,int color,long now) {
        g.fill(x,y,x+2,GROUND,0xFF62462D);
        g.fill(x-1,y-2,x+3,y+1,0xFFC49A55);
        // Continuous vertical strips: no gaps between the cloth pixels.
        for(int i=0;i<14;i++) {
            int wave=i==0?0:FightSceneMotion.flagWave(col,i,now);
            int trim=Math.max(0,i-10);
            g.fill(x+2+i,y+wave+trim,x+3+i,y+wave+11-trim,color);
            g.fill(x+2+i,y+wave+trim,x+3+i,y+wave+trim+1,shade(color,1.15));
        }
    }

    static void frame(DrawContext g,int x,int y,int right,int bottom) {
        // Carved timber frame, with gold corner inlays instead of industrial rails.
        if(right-x<8||bottom-y<8)return;
        g.fill(x-2,y-2,right+2,y+1,0xFF281A14);
        g.fill(x-2,bottom-1,right+2,bottom+2,0xFF281A14);
        g.fill(x-2,y+1,x+1,bottom-1,0xFF281A14);
        g.fill(right-1,y+1,right+2,bottom-1,0xFF281A14);
        g.fill(x,y,right,y+9,0xFF6C4529);
        g.fill(x,bottom-9,right,bottom,0xFF6C4529);
        g.fill(x,y+9,x+9,bottom-9,0xFF6C4529);
        g.fill(right-9,y+9,right,bottom-9,0xFF6C4529);
        g.drawBorder(x+1,y+1,right-x-2,bottom-y-2,0xFFD1A36B);
        g.drawBorder(x+6,y+6,right-x-12,bottom-y-12,0xFF3C281B);
        if(right-x>=28 && bottom-y>=28) {
            for(int cx:new int[]{x+5,right-5}) for(int cy:new int[]{y+5,bottom-5}) {
                g.fill(cx-4,cy-4,cx+4,cy+4,0xFF3E291E);
                g.fill(cx-3,cy-3,cx+3,cy+3,0xFFE0B475);
                g.fill(cx-1,cy-1,cx+1,cy+1,0xFF775136);
            }
        }
    }

    static void title(DrawContext g, TextRenderer text) {
        g.fill(-17,-1,89,27,0xFF2B1A16);
        g.fill(-15,0,87,26,0xFFB18A52);
        g.fill(-12,2,84,24,0xFF75432C);
        g.fill(-12,2,84,3,0xFFF2CA89);
        g.drawCenteredTextWithShadow(text,Язык.ui("mcfriend.branch.name.fight"),36,9,0xFFFFDF9D);
        g.fill(-9,11,-5,15,0xFFD9B477);
        g.fill(77,11,81,15,0xFFD9B477);
        g.draw();
    }

    private static void tile(DrawContext g,Identifier tex,int x,int y,int size) {
        g.drawTexture(tex,x,y,size,size,0.0f,0.0f,16,16,16,16);
    }

    private static void heldItem(DrawContext g,Identifier tex,int x,int y,
                                 FightSceneMotion.WeaponPose weapon,double alpha) {
        var pose=g.getMatrices();
        pose.push();
        pose.translate(x,y,0);
        pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)weapon.angle()));
        // Texture-space pivot stays on the hand for every weapon and swing angle.
        pose.translate(-weapon.gripX(),-weapon.gripY(),0);
        g.draw();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1,1,1,(float)alpha);
        try {
            tile(g,tex,0,0,16);
            g.draw();
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1,1,1,1);
            pose.pop();
        }
    }

    private static int withAlpha(int c,double a) {
        return ((int)(255*Math.max(0,Math.min(1,a)))<<24)|(c&0xffffff);
    }
    private static int shade(int c,double f) {
        return 0xff000000|(Math.min(255,(int)((c>>16&255)*f))<<16)
                |(Math.min(255,(int)((c>>8&255)*f))<<8)|Math.min(255,(int)((c&255)*f));
    }
}
