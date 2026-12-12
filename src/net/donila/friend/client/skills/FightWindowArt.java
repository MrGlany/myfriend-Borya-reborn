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
    private static final Identifier FACE = McFriend.id("skills/face_1");
    private static final Identifier OAK = block("oak_planks");
    private static final Identifier STONE = block("stone_bricks");
    private static final Identifier GRASS = block("grass_block_side");
    private static final Identifier HAY = block("hay_block_side");
    private static final Identifier TARGET = block("target_side");
    private static final Identifier[] SWORDS = {item("wooden_sword"),item("stone_sword"),
            item("iron_sword"),item("diamond_sword"),item("netherite_sword")};
    private static final Identifier BOW = item("bow");
    private static final Identifier MACE = item("mace");
    private static final Identifier ARROW = item("arrow");
    private static final Identifier CROSSBOW = item("crossbow_standby");
    private static final Identifier[] CHESTS = {item("leather_chestplate"),item("iron_chestplate"),
            item("diamond_chestplate"),item("netherite_chestplate")};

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
        // Crossed decorative sword silhouettes at the ends of the experience strip.
        weapon(g,SWORDS[0],26,34,19,-18,1);
        weapon(g,SWORDS[2],344,34,19,18,1);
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
            g.fill(cx-22,54,cx+22,224,shade(c,.52));
            g.fill(cx-20,55,cx-19,224,shade(c,.72));
            g.fill(cx+19,55,cx+20,224,shade(c,.72));
            for (int y=224;y<234;y++) {
                int inset=y-224;
                g.fill(cx-22+inset*2,y,cx+22-inset*2,y+1,shade(c,.52));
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
            tile(g,GRASS,x,GROUND,16);
        }
        g.fill(9,GROUND+4,361,GROUND+14,0x77412F20);
        g.fill(9,235,361,238,0xFF2C1C16);
        g.fill(9,235,361,236,0xFFE6B675);
        g.drawCenteredTextWithShadow(text,Язык.ui("mcfriend.ui.arena.title"),185,237,0xFFFFD89C);
        // Background fence line, no vertical separators.
        g.fill(10,297,360,299,0xFF493724);
        g.fill(10,303,360,305,0xFF493724);
        for(int x=11;x<361;x+=19) {
            g.fill(x,294,x+2,309,0xFF7E5F37);
            g.fill(x,294,x+2,295,0xFFB18A50);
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

    static void stage(DrawContext g, TextRenderer text, int col, int owned, int purchasing,
                      double purchase, double reveal, long now) {
        int cx=FightSceneMotion.center(col);
        int c=FLAG[col-1];
        // Five recognizable training objects instead of five abstract panels.
        flag(g,cx-28,252,col,c,now);
        switch(col) {
            case 1 -> strawDummy(g,cx+17,GROUND);
            case 2 -> archeryTarget(g,cx+17,GROUND);
            case 3 -> guardDummy(g,cx+17,GROUND,false);
            case 4 -> guardDummy(g,cx+17,GROUND,true);
            case 5 -> champion(g,cx+17,GROUND);
            default -> throw new IllegalArgumentException("Invalid combat tier");
        }
        double sword=FightSceneMotion.visibility(owned,0,purchasing,purchase,reveal);
        double armor=FightSceneMotion.visibility(owned,1,purchasing,purchase,reveal);
        double ranged=FightSceneMotion.visibility(owned,2,purchasing,purchase,reveal);
        double technique=FightSceneMotion.visibility(owned,3,purchasing,purchase,reveal);
        // The acquired equipment is actually tied to the existing node, not to an invented skill.
        double motion=sword>0 ? FightSceneMotion.strike(col,now)*sword : 0;
        int bx=cx-13+(int)Math.round(7*motion);
        int jump=col==4 && technique>0 ? (int)Math.round(5*motion*technique) : 0;
        borya(g,bx,GROUND-jump,col,armor,owned!=0);
        if(sword>0) weapon(g,SWORDS[col-1],bx+10,GROUND-18-jump,19,-40+105*motion,sword);
        else weapon(g,SWORDS[col-1],bx+10,GROUND-18,15,-32,.29);
        if(col==5 && armor>0) weapon(g,MACE,bx+10,GROUND-23,19,-24+70*motion,armor);
        if(col==2 && ranged>0) {
            weapon(g,BOW,cx-1,GROUND-37,13,0,ranged);
            double p=Math.floorMod(now,1600L)/1600.0;
            if(p<.65) weapon(g,ARROW,cx-2+(int)(31*p/.65),GROUND-23,11,45,ranged);
        }
        if(col==3 && technique>0) shield(g,bx-9,GROUND-18,technique);
        if(col==4 && ranged>0) {
            // Creeper practice dummy receives a gentle impact flash.
            if(motion>.82) g.fill(cx+12,GROUND-27,cx+24,GROUND-16,0x55FFD99C);
        }
        if(col==5 && ranged>0) weapon(g,CROSSBOW,cx-2,GROUND-37,14,0,ranged);
        if(col==5 && technique>0) {
            int pulse=(int)(120+90*Math.sin(now/220.0));
            g.fill(cx+14,GROUND-34,cx+15,GROUND-29,(pulse<<24)|0xFFE49C);
            g.fill(cx+12,GROUND-32,cx+17,GROUND-31,(pulse<<24)|0xFFE49C);
        }
        if(motion>.40) for(int i=0;i<3;i++) {
            var dust=FightSceneMotion.dust(col,i,now);
            g.fill(dust.x(),dust.y(),dust.x()+2,dust.y()+1,(dust.alpha()<<24)|0xE6C28D);
        }
        if(purchasing>=0 && purchase<1) for(int i=0;i<8;i++) {
            double a=i*Math.PI/4;
            int x=bx+(int)Math.round(Math.cos(a)*(4+17*purchase));
            int y=GROUND-22+(int)Math.round(Math.sin(a)*(3+12*purchase)-6*purchase);
            int alpha=(int)(220*(1-purchase));
            g.fill(x,y,x+2,y+2,(alpha<<24)|0xFFD58C);
        }
        // Canvas caption beneath each piece of the panorama.
        g.fill(cx-33,313,cx+33,323,0xFF3F2B20);
        int color=owned!=0 ? 0xFFFFD58F : 0xFFC0A998;
        g.drawCenteredTextWithShadow(text,NUM[col-1]+" "+Язык.ui(LABEL[col-1]),cx,314,color);
    }

    private static void borya(DrawContext g,int x,int ground,int col,double armor,boolean trained) {
        int top=ground-31;
        g.fill(x-9,ground-1,x+10,ground+1,0x703D2C20);
        g.fill(x-5,top+14,x+6,ground-6,0xFF29262A);
        g.fill(x-7,top+15,x-4,ground-10,0xFF3C3434);
        g.fill(x+5,top+15,x+8,ground-10,0xFF3C3434);
        g.fill(x-5,ground-8,x-1,ground,0xFF211F23);
        g.fill(x+2,ground-8,x+6,ground,0xFF211F23);
        if(col<=4 && armor>0) {
            g.fill(x-5,top+15,x+6,ground-8,ARMOR[col-1]);
            g.fill(x-4,top+16,x+5,top+17,0xFFE4CCAB);
            weapon(g,CHESTS[col-1],x,top+21,13,0,armor);
        }
        g.drawGuiTexture(FACE,x-9,top-2,18,18);
        if(!trained) g.fill(x-9,top-2,x+9,ground,0x34362C2B);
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
        tile(g,STONE,x-10,ground-9,20);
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
        for(int row=0;row<12;row++) {
            int wave=FightSceneMotion.flagWave(col,row,now);
            int cut=row>=9?(row-9)*2:0;
            g.fill(x+2,y+row+wave,x+16-cut,y+row+wave+1,color);
            g.fill(x+2,y+row+wave,x+3,y+row+wave+1,shade(color,.65));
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

    private static void weapon(DrawContext g,Identifier tex,int x,int y,int size,double angle,double alpha) {
        var pose=g.getMatrices();
        pose.push();
        pose.translate(x,y,0);
        pose.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)angle));
        // Alpha is applied to textured quads without modifying the resource itself.
        g.draw();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1,1,1,(float)alpha);
        tile(g,tex,-size/2,-size/2,size);
        g.draw();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1,1,1,1);
        pose.pop();
    }

    private static int withAlpha(int c,double a) {
        return ((int)(255*Math.max(0,Math.min(1,a)))<<24)|(c&0xffffff);
    }
    private static int shade(int c,double f) {
        return 0xff000000|((int)((c>>16&255)*f)<<16)|((int)((c>>8&255)*f)<<8)|(int)((c&255)*f);
    }
}
