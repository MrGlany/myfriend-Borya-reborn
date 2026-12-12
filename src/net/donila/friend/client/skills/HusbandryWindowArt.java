package net.donila.friend.client.skills;

import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

/** Animated farmyard presentation; the existing BranchScreen owns purchases and input. */
@Environment(EnvType.CLIENT)
final class HusbandryWindowArt implements BranchWindowTheme {
    private static final String[] NUM = {"I","II","III","IV","V"};
    private static final String[] FEED_NAMES = {"wheat_seeds","wheat","carrot","golden_carrot","enchanted_golden_apple"};
    private static final Identifier[] FEED = feeds();
    private static final Identifier FACE = McFriend.id("textures/gui/sprites/skills/face_1.png");
    private static final Identifier OAK = block("oak_planks"), HAY = block("hay_block_side");
    private static final Identifier GRASS = block("grass_block_side"), LOG = block("oak_log");
    private static final Identifier LOCK = Identifier.ofVanilla("container/cartography_table/locked");
    private static final int[] ROOF = {0xFF9C573B,0xFFB38343,0xFF97604A,0xFF8F7750,0xFFA45B3D};
    private final BranchAnimation animation = new BranchAnimation();

    private static Identifier block(String name) { return Identifier.ofVanilla("textures/block/"+name+".png"); }
    private static Identifier[] feeds() {
        Identifier[] ids = new Identifier[FEED_NAMES.length];
        for (int i=0;i<ids.length;i++) ids[i]=Identifier.ofVanilla("textures/item/"+FEED_NAMES[i]+".png");
        return ids;
    }
    @Override public BranchAnimation animation() { return animation; }
    @Override public SoundEvent purchaseSound() { return SoundEvents.BLOCK_GRASS_BREAK; }

    @Override public void background(DrawContext g, TextRenderer text, String title, long now) {
        g.fill(-2,-7,372,246,0xFF34251B);
        g.fill(0,-5,370,244,0xFF8D623C);
        g.drawBorder(2,-3,366,245,0xFFD8B57D);
        g.fill(5,0,365,239,0xFF4E3423);
        for(int x=9;x<361;x+=16) tile(g,OAK,x,25,16);
        g.fill(9,25,361,49,0xB0402C1F);
        g.fill(9,50,361,131,0xFF9CC0AC);
        g.fill(9,75,361,131,0xFFB8C99A);
        g.fill(9,131,361,218,0xFF819C51);
        g.fill(9,218,361,235,0xFF503B25);
        g.fill(9,219,361,220,0xFFD4AC6C);
        // Slow drifting clouds on an uninterrupted pasture panorama.
        for(int i=0;i<4;i++) {
            int x=13+(int)Math.floorMod(now/170+i*89L,310);
            int y=54+(i%2)*8;
            g.fill(x,y,x+24,y+4,0xFFE5E5C5);
            g.fill(x+5,y-3,x+18,y+4,0xFFE5E5C5);
        }
        for(int x=9;x<361;x+=11) {
            int y=82+(int)Math.round(5*Math.sin(x*.06)+3*Math.sin(x*.13));
            g.fill(x,y,Math.min(x+11,361),131,0xFF779A68);
        }
        // Continuous back fence and individual wooden stall frames.
        g.fill(10,125,360,127,0xFF73512E);
        g.fill(10,132,360,134,0xFF73512E);
        for(int x=10;x<361;x+=14) {
            g.fill(x,121,x+2,138,0xFF9F7744);
        }
        for(int col=1;col<=5;col++) {
            int cx=HusbandryScene.center(col);
            g.fill(cx-32,138,cx+32,217,0xFF4C6537);
            g.fill(cx-30,140,cx+30,215,0xFF9CB568);
            g.fill(cx-30,190,cx+30,215,0xFF88A458);
            // Red/brown wooden barn, individual openings and straw floor.
            for(int x=cx-29;x<cx+29;x+=14) {
                int w=Math.min(14,cx+29-x);
                g.drawTexture(OAK,x,153,w,33,0f,0f,w,16,16,16);
            }
            g.fill(cx-20,157,cx+20,187,0xFF76533A);
            g.fill(cx-12,160,cx+12,186,0xFF513B2A);
            g.fill(cx-30,150,cx+30,156,0xFF674331);
            for(int i=0;i<8;i++) {
                int inset=i*3;
                g.fill(cx-30+inset,150-i,cx+30-inset,151-i,ROOF[col-1]);
                g.fill(cx-30+inset,150-i,cx-28+inset,151-i,0xFFDCA16D);
            }
            tile(g,HAY,cx-27,174,11);
            tile(g,HAY,cx-27,182,11);
            g.fill(cx-28,194,cx+28,195,0xFFB5BE78);
            for(int i=0;i<6;i++) {
                int x=cx-26+i*10;
                int y=201+(i%3)*4;
                g.fill(x,y,x+3,y+1,0xFFBBD082);
                g.fill(x+1,y-2,x+2,y,0xFFBBD082);
            }
            g.fill(cx-31,140,cx-29,215,0xFF7C5835);
            g.fill(cx+29,140,cx+31,215,0xFF7C5835);
            g.drawBorder(cx-32,138,64,79,0xFFBF9E60);
            // Grass lip separates each paddock from the caption plaque.
            for(int x=cx-28;x<cx+28;x+=14)
                g.drawTexture(GRASS,x,212,14,4,0f,0f,16,5,16,16);
        }
        g.fill(89,-5,281,21,0xFF39271C);
        g.fill(91,-4,279,19,0xFFD0A36A);
        g.fill(94,-1,276,17,0xFF794B2F);
        g.fill(94,-1,276,0,0xFFFFDBA0);
        g.drawCenteredTextWithShadow(text,title,185,4,0xFFFFE6B1);
        for(int x:new int[]{5,364}) {
            tile(g,LOG,x-3,0,6);
            tile(g,LOG,x-3,233,6);
        }
    }

    @Override public void scene(DrawContext g, TextRenderer text, int column,
                                boolean owned, boolean available, long now) {
        int cx=HusbandryScene.center(column);
        double reveal=animation.reveal(column,owned,now);
        int color=owned?0xFFFFD88F:available?0xFFE2CFA2:0xFFAF9670;
        g.drawCenteredTextWithShadow(text,NUM[column-1],cx,HusbandryScene.CAPTION,color);
        // The empty stall has a trough and gate, but never displays an unbought herd.
        g.fill(cx-28,199,cx-13,205,0xFF69472B);
        g.fill(cx-27,199,cx-14,201,0xFFE0BD78);
        g.fill(cx-26,205,cx-24,208,0xFF69472B);
        g.fill(cx-17,205,cx-15,208,0xFF69472B);
        if(owned && reveal>0) {
            boolean feeding=HusbandryScene.feeding(column,now);
            borya(g,cx-19,207,column,feeding,reveal);
            int index=0;
            for(var animal:HusbandryScene.residents(column)) {
                double scale=HusbandryScene.residentReveal(reveal,index);
                if(scale>.02) {
                    var move=HusbandryScene.motion(column,index,now);
                    int x=cx+animal.x()+move.step();
                    int y=animal.feet();
                    g.fill(x-9,y-1,x+10,y+1,0x55374928);
                    var pose=g.getMatrices();
                    pose.push();
                    pose.translate(x,y,0);
                    float size=(float)(scale*(animal.young()?.67:1));
                    pose.scale(size,size,1);
                    animal(g,animal.animal(),move);
                    pose.pop();
                }
                index++;
            }
            if(reveal>.98 && feeding) for(int i=0;i<2;i++) {
                var h=HusbandryScene.heart(column,i,now);
                heart(g,cx+h.x(),h.y(),(h.alpha()<<24)|0xFF8D9A);
            }
            double p=animation.purchaseProgress(column,now);
            if(p<1) for(int i=0;i<10;i++) {
                double angle=i*Math.PI/5;
                int x=cx+(int)Math.round(Math.cos(angle)*(7+19*p));
                int y=181+(int)Math.round(Math.sin(angle)*(4+11*p)-15*p);
                int alpha=(int)(220*(1-p));
                g.fill(x,y,x+2,y+2,(alpha<<24)|(i%2==0?0xFFE19A:0xBFD783));
            }
        } else {
            // Gate visibly closed until the existing server-authoritative purchase succeeds.
            for(int i=0;i<4;i++) g.fill(cx-10+i*6,181,cx-8+i*6,204,0xFF916A40);
            g.fill(cx-12,186,cx+12,189,0xFFC09B61);
            g.fill(cx-12,195,cx+12,198,0xFFC09B61);
            g.drawGuiTexture(LOCK,cx-5,190,10,14);
        }
        // Short front fence, outside the creatures' path and below their heads.
        g.fill(cx-30,206,cx-27,214,0xFF785332);
        g.fill(cx+27,206,cx+30,214,0xFF785332);
    }

    private static void borya(DrawContext g,int x,int y,int column,boolean feeding,double reveal) {
        var pose=g.getMatrices();
        pose.push();
        pose.translate(x,y,0);
        pose.scale((float)reveal,(float)reveal,1);
        g.fill(-5,-15,5,-5,0xFF343139);
        g.fill(-4,-6,-1,0,0xFF302E31);
        g.fill(2,-6,5,0,0xFF302E31);
        g.fill(-6,-15,-3,-7,0xFF4B4143);
        g.fill(-3,-16,3,-13,0xFF343139);
        g.fill(-4,-12,5,-6,0xFF87603E);
        g.fill(-3,-11,4,-10,0xFFCBA66B);
        int armY=feeding?-12:-8;
        g.fill(4,-13,7,armY+3,0xFF343139);
        g.fill(6,armY,10,armY+3,0xFF343139);
        g.drawTexture(FACE,-11,-30,22,22,0f,0f,64,64,64,64);
        g.drawTexture(FEED[column-1],8,armY-5,9,9,0f,0f,16,16,16,16);
        g.fill(7,armY,10,armY+2,0xFF343139);
        pose.pop();
    }

    private static void animal(DrawContext g,HusbandryScene.Animal type,HusbandryScene.Motion m) {
        int h=m.head(), t=m.tail();
        switch(type) {
            case CHICKEN -> {
                g.fill(-6,-11,7,-4,0xFFF0E8D3);
                g.fill(-4,-10,5,-7,0xFFFFF8E7);
                g.fill(5,-13,10,-8,0xFFE4DBCA);
                g.fill(6,-15,11,-8,0xFFF5EFE2);
                // Face on the left, facing the feeder.
                g.fill(-10,-15+h,-4,-8+h,0xFFF5EFE2);
                g.fill(-10,-13+h,-9,-12+h,0xFF30291F);
                g.fill(-13,-11+h,-10,-9+h,0xFFE6AD3B);
                g.fill(-10,-9+h,-8,-7+h,0xFFC94E42);
                g.fill(2,-4,3,-1,0xFFB57F33);
                g.fill(-3,-4,-2,0,0xFFB57F33);
                g.fill(7,-12+t,10,-7+t,0xFFE8E1D2);
            }
            case SHEEP -> {
                legs(g,0xFF9C8C77,m.step());
                g.fill(-9,-17,12,-5,0xFFE8E2CD);
                g.fill(-7,-19,10,-16,0xFFFFF4DE);
                g.fill(-6,-13,9,-11,0xFFD5CDB8);
                g.fill(-13,-16+h,-6,-7+h,0xFFBDA98E);
                g.fill(-13,-18+h,-7,-15+h,0xFFEEE6D1);
                g.fill(-12,-14+h,-10,-12+h,0xFF342C25);
                g.fill(-14,-10+h,-10,-8+h,0xFFC7AC98);
                g.fill(11,-15+t,14,-10+t,0xFFE5DDC9);
            }
            case COW -> {
                legs(g,0xFF74503B,m.step());
                g.fill(-9,-19,12,-5,0xFF74503A);
                g.fill(-5,-18,2,-11,0xFFF0DBC0);
                g.fill(5,-12,10,-6,0xFFDCC9AF);
                g.fill(-15,-19+h,-6,-8+h,0xFF9A7152);
                g.fill(-15,-12+h,-6,-7+h,0xFFDAAF9A);
                g.fill(-14,-16+h,-12,-14+h,0xFF302721);
                g.fill(-15,-21+h,-12,-18+h,0xFFDDD0A8);
                g.fill(-7,-21+h,-5,-18+h,0xFFDDD0A8);
                g.fill(12,-18,13,-8+t,0xFF63422F);
                g.fill(12,-9+t,15,-6+t,0xFF4D352A);
            }
            case PIG -> {
                legs(g,0xFFD58D80,m.step());
                g.fill(-8,-15,12,-5,0xFFE1A299);
                g.fill(-6,-17,10,-14,0xFFF3B5A7);
                g.fill(-14,-15+h,-6,-6+h,0xFFF2B0A3);
                g.fill(-16,-11+h,-12,-7+h,0xFFD58982);
                g.fill(-15,-10+h,-14,-9+h,0xFF925755);
                g.fill(-13,-13+h,-11,-11+h,0xFF402C29);
                g.fill(-9,-18+h,-6,-14+h,0xFFD9918C);
                g.fill(12,-14+t,15,-12+t,0xFFD58D80);
                g.fill(14,-16+t,16,-13+t,0xFFD58D80);
            }
            case RABBIT -> {
                g.fill(-5,-8,7,-2,0xFFAF8054);
                g.fill(2,-4,9,0,0xFFC39667);
                g.fill(-8,-11+h,-2,-4+h,0xFFC89B72);
                g.fill(-7,-18+h,-5,-10+h,0xFFAF8054);
                g.fill(-3,-17+h,-1,-10+h,0xFFD8B08A);
                g.fill(-7,-10+h,-6,-9+h,0xFF382A21);
                g.fill(-9,-7+h,-7,-6+h,0xFF80605A);
                g.fill(-6,-3,-2,0,0xFF9C734E);
                g.fill(6,-7+t,10,-3+t,0xFFF0DEC4);
            }
            case HORSE -> {
                legs(g,0xFF704B32,m.step());
                g.fill(-9,-19,12,-7,0xFFAE784C);
                g.fill(-8,-20,10,-18,0xFFCD9867);
                g.fill(-12,-24+h,-5,-9+h,0xFFB98555);
                g.fill(-16,-26+h,-8,-16+h,0xFFC28B59);
                g.fill(-15,-29+h,-12,-25+h,0xFF8C5C3C);
                g.fill(-10,-29+h,-8,-25+h,0xFF8C5C3C);
                g.fill(-16,-19+h,-11,-16+h,0xFFE0BA8D);
                g.fill(-14,-24+h,-12,-22+h,0xFF34271E);
                g.fill(-8,-26+h,-5,-16+h,0xFF57392B);
                g.fill(12,-18,14,-5+t,0xFF634331);
                g.fill(13,-8+t,16,-4+t,0xFF634331);
            }
        }
    }

    private static void legs(DrawContext g,int color,int step) {
        g.fill(-7,-7,-4,Math.min(0,-step),color);
        g.fill(6,-7,9,Math.min(0,step),color);
        g.fill(-7,-2-Math.max(0,step),-4,-Math.max(0,step),0xFF4A3C32);
        g.fill(6,-2-Math.max(0,-step),9,-Math.max(0,-step),0xFF4A3C32);
    }
    private static void heart(DrawContext g,int x,int y,int color) {
        g.fill(x-3,y-2,x-1,y,color);
        g.fill(x+1,y-2,x+3,y,color);
        g.fill(x-3,y,x+3,y+1,color);
        g.fill(x-2,y+1,x+2,y+2,color);
        g.fill(x-1,y+2,x+1,y+3,color);
    }
    private static void tile(DrawContext g,Identifier id,int x,int y,int size) {
        g.drawTexture(id,x,y,size,size,0f,0f,16,16,16,16);
    }

    @Override public void link(DrawContext g,int x1,int x2,int y,boolean owned) {
        g.fill(x1,y-4,x2+1,y+4,0xFF513B28);
        g.fill(x1,y-3,x2+1,y-1,owned?0xFFD5B26A:0xFF99774A);
        g.fill(x1,y+1,x2+1,y+3,owned?0xFFD5B26A:0xFF99774A);
        for(int x=x1+4;x<x2;x+=9) {
            g.fill(x,y-5,x+2,y+5,owned?0xFFE1BE7D:0xFF7F6644);
        }
    }
    @Override public void node(DrawContext g,int x,int y,int hover,boolean owned,boolean available) {
        int r=19+hover;
        int edge=owned?0xFFECC47C:available?0xFFD9BD83:0xFF92815C;
        int inner=owned?0xFF6D8947:available?0xFF6B7651:0xFF514D3C;
        g.fill(x-r+1,y-r+3,x+r+3,y+r+4,0xAA352B1C);
        g.fill(x-r-1,y-r-1,x+r+2,y+r+2,0xFF49321F);
        g.fill(x-r,y-r,x+r+1,y+r+1,edge);
        g.fill(x-r+2,y-r+2,x+r-1,y+r-1,0xFF89613D);
        g.fill(x-r+4,y-r+4,x+r-3,y+r-3,inner);
        g.fill(x-r+4,y-r+2,x+r-3,y-r+3,0xFFF2D294);
        if(owned) {
            g.fill(x-r+5,y+r-5,x-r+9,y+r-3,0xFFF4D38C);
            g.fill(x+r-8,y+r-5,x+r-4,y+r-3,0xFFF4D38C);
        } else if(!available) g.drawGuiTexture(LOCK,x+r-8,y+r-8,10,14);
    }
}
