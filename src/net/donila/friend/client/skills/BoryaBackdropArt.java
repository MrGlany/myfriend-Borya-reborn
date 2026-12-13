package net.donila.friend.client.skills;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.donila.friend.McFriend;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

/** Skill-reactive scenery, no extra controls or Borya avatars. All effects are client-only. */
final class BoryaBackdropArt {
    private static final Map<BoryaPages,Identifier> BACKDROPS=new EnumMap<>(BoryaPages.class);
    private static final Identifier[] WHEAT=new Identifier[8];
    private static final ItemStack LEATHER_ARMOR=new ItemStack(Items.LEATHER_CHESTPLATE);
    static {
        for(var p:BoryaPages.values())
            BACKDROPS.put(p,McFriend.id("textures/gui/skills/borya/"+p.key+".png"));
        for(int i=0;i<WHEAT.length;i++)
            WHEAT[i]=Identifier.ofVanilla("textures/block/wheat_stage"+i+".png");
    }
    private BoryaBackdropArt(){}
    static void draw(DrawContext g,BoryaPages page,long now,ToDoubleFunction<String> skill){
        g.drawTexture(BACKDROPS.get(page),-2,-7,0f,0f,374,253,374,253);
        switch(page){
            case TOOLS -> workshop(g,now,skill);
            case HOME -> meadow(g,now,skill);
            case EXPLORE -> cavern(g,now,skill);
            case NETHER -> nether(g,now,skill.applyAsDouble("nether_travel"));
        }
        // Calm the surface behind controls; the landscape remains fully visible below.
        int alpha=switch(page){case TOOLS -> 58;case HOME -> 92;case EXPLORE -> 73;case NETHER -> 54;};
        int top=BoryaPages.BODY_TOP,end=page.sceneTop(),fade=10;
        g.fill(BoryaPages.BODY_LEFT,top,BoryaPages.BODY_RIGHT,end-fade,(alpha<<24)|0x15181A);
        for(int i=0;i<fade;i++)
            g.fill(BoryaPages.BODY_LEFT,end-fade+i,BoryaPages.BODY_RIGHT,end-fade+i+1,
                    ((alpha*(fade-i)/fade)<<24)|0x15181A);
    }
    private static int tint(int rgb,double opacity){return BoryaBackdropMotion.color(rgb,opacity);}
    private static void rect(DrawContext g,int x,int y,int w,int h,int rgb,double opacity){
        if(opacity>0&&w>0&&h>0)g.fill(x,y,x+w,y+h,tint(rgb,opacity));
    }
    private static void workshop(DrawContext g,long now,ToDoubleFunction<String> skill){
        // The centered recess and logs are painted into tools.png. Draw the flame
        // inside that opening, not translucent rectangles across the furniture.
        int tier=BoryaBackdropMotion.axeTier(skill);
        if(tier>0)axeDisplay(g,tier,skill.applyAsDouble("и"+tier));
        double armor=skill.applyAsDouble("защита");
        if(armor>0)armorDisplay(g,armor);
        // The hearth belongs exclusively to Long-lived; tool upgrades do not ignite it.
        double heat=skill.applyAsDouble("долгожитель");
        if(heat<=0)return;
        int left=BoryaBackdropMotion.FIRE_X,base=BoryaBackdropMotion.FIRE_BASE;
        int width=BoryaBackdropMotion.FIRE_W;
        for(int i=0;i<width;i++){
            int height=BoryaBackdropMotion.fireHeight(now,i,heat);
            if(height==0)continue;
            int x=left+i;
            g.fill(x,base-height,x+1,base,0xFFC64F23);
            int gold=Math.max(1,height-3);
            g.fill(x,base-gold,x+1,base,0xFFFF9C33);
            if(i>2&&i<width-3){
                int inner=Math.max(1,(int)(height*.54));
                g.fill(x,base-inner,x+1,base,0xFFFFD35C);
                if(i>5&&i<width-6&&height>7)
                    g.fill(x,base-3,x+1,base,0xFFFFF1A2);
            }
        }
    }

    /** One actual tool icon, taken from the same node that the player unlocked.
     * The rack rests on the left workbench; it never floats or overlaps captions. */
    private static void axeDisplay(DrawContext g,int tier,double reveal){
        int x=BoryaBackdropMotion.AXE_X,y=BoryaBackdropMotion.AXE_BASE;
        rect(g,x-10,y-2,20,2,0x563C29,1);
        rect(g,x-9,y-3,18,1,0xBA9362,1);
        rect(g,x-8,y-12,2,10,0x745235,1);
        rect(g,x+6,y-12,2,10,0x745235,1);
        rect(g,x-8,y-12,16,2,0x987044,1);
        ItemStack axe=Branches.БОРЯ.узлы().get(tier-1).значок();
        displayItem(g,axe,x,y-6,.75f*(float)(.65+.35*reveal));
    }

    /** Grounded armor display at the empty right edge of the workshop.
     * Its entire silhouette grows from the floor on unlock. */
    private static void armorDisplay(DrawContext g,double reveal){
        int x=BoryaBackdropMotion.ARMOR_X,y=BoryaBackdropMotion.ARMOR_BASE;
        float scale=(float)(.70+.30*reveal);
        var m=g.getMatrices();m.push();
        m.translate(x,y,0);m.scale(scale,scale,1);m.translate(-x,-y,0);
        // Solid pedestal, wooden post, legs and shoulders.
        rect(g,x-11,y-1,22,3,0x44332A,1);
        rect(g,x-10,y-2,20,1,0xA29B87,1);
        rect(g,x-8,y-4,16,2,0x797567,1);
        rect(g,x-2,y-31,4,27,0x785339,1);
        rect(g,x-1,y-31,1,27,0xB08758,1);
        rect(g,x-9,y-25,18,3,0x92704B,1);
        rect(g,x-6,y-12,3,8,0x9E7851,1);
        rect(g,x+3,y-12,3,8,0x9E7851,1);
        rect(g,x-3,y-34,6,6,0x9D784D,1);
        rect(g,x-2,y-33,2,4,0xC19B66,1);
        displayItem(g,LEATHER_ARMOR,x,y-20,1.05f);
        m.pop();
    }

    private static void displayItem(DrawContext g,ItemStack stack,int x,int y,float scale){
        var m=g.getMatrices();m.push();m.translate(x,y,0);
        m.scale(scale,scale,1);g.drawItem(stack,-8,-8);m.pop();
    }

    private static void meadow(DrawContext g,long now,ToDoubleFunction<String> skill){
        double growth=skill.applyAsDouble("грядка"),animals=skill.applyAsDouble("звери");
        double catching=skill.applyAsDouble("улов");
        double gifts=skill.applyAsDouble("подарки");
        int warm=28+(int)(22*BoryaBackdropMotion.pulse(now,35,181));
        g.fill(34,178,38,182,(warm<<24)|0xFFE5A3);
        g.fill(41,178,45,182,(warm<<24)|0xFFE5A3);
        for(int i=0;i<7;i++){
            int x=BoryaBackdropMotion.rippleX(now,i),y=BoryaBackdropMotion.rippleY(i);
            int alpha=35+(int)(65*BoryaBackdropMotion.pulse(now,i*11,y));
            g.fill(x,y,x+7,y+1,(alpha<<24)|0xB0DBDD);
        }
        if(growth>0){
            int stage=(int)Math.floor(7*growth+.0001);
            for(int i=0;i<8;i++){
                int x=151+(i%4)*17+(i/4)*9;
                int y=189+(i/4)*12-(i%4)*2;
                int sway=stage>=6?(int)Math.round(Math.sin(now/620.0+i)*1.1):0;
                g.drawTexture(WHEAT[stage],x+sway,y,16,16,0f,0f,16,16,16,16);
            }
        }
        if(animals>0)sheep(g,now,animals);
        if(catching>0)fish(g,now,catching);
        if(gifts>0){
            // A small flowerbed at the fence brightens the homestead.
            for(int i=0;i<5;i++){
                int x=25+i*14,y=221+(i%2)*3;
                int sway=(int)Math.round(Math.sin(now/620.0+i));
                rect(g,x,y-5,1,5,0x557A39,gifts);
                rect(g,x-2,y-2,3,1,0x81A552,gifts);
                rect(g,x+sway-1,y-7,3,2,i%2==0?0xD66B65:0xF2CF77,gifts);
                rect(g,x+sway,y-6,1,1,0xFFF0B7,gifts);
            }
        }
    }
    private static void sheep(DrawContext g,long now,double power){
        int x=BoryaBackdropMotion.sheepX(now),y=BoryaBackdropMotion.SHEEP_Y;
        boolean right=Math.floorMod(now,6800)<3400;
        int step=(int)(now/260)%2;
        rect(g,x-10,y-1,21,2,0x34472E,.20*power);
        rect(g,x-7,y-14,15,10,0xC8C5AD,power);
        rect(g,x-9,y-12,19,7,0xE0DEC9,power);
        rect(g,x-7,y-15,13,5,0xF0ECD9,power);
        rect(g,x-5,y-12,4,2,0xF8F3DE,power);
        rect(g,x+2,y-9,5,2,0xF8F3DE,power);
        rect(g,x-6,y-5,3,4+step,0x8B806E,power);
        rect(g,x+5,y-5,3,5-step,0x8B806E,power);
        int face=x+(right?8:-13);
        rect(g,face,y-13,7,8,0xAA9680,power);
        rect(g,face,y-12,7,2,0xE6DFCB,power);
        rect(g,face+(right?5:1),y-9,1,1,0x252928,power);
        rect(g,face+(right?5:0),y-7,2,1,0xD7B5A2,power);
    }
    private static void fish(DrawContext g,long now,double power){
        double jump=BoryaBackdropMotion.fishJump(now);
        int x=BoryaBackdropMotion.fishX(now),y=BoryaBackdropMotion.fishY(now);
        if(jump>.06){
            rect(g,x-4,y-2,8,4,0xB9D2D1,power);
            rect(g,x-2,y-3,5,1,0xE6E9D1,power);
            rect(g,x-3,y+1,6,2,0x719AAB,power);
            rect(g,x-7,y-3,3,2,0x91ADB9,power);
            rect(g,x-7,y+1,3,2,0x91ADB9,power);
            rect(g,x+2,y-1,1,1,0x223D49,power);
        }
        long phase=Math.floorMod(now,4200);
        double splash=phase<180?1-phase/180.0:phase>=1050&&phase<1350?1-(phase-1050)/300.0:0;
        if(splash>0){
            int sx=phase<180?BoryaBackdropMotion.FISH_X:BoryaBackdropMotion.FISH_X+18;
            int d=2+(int)(7*(1-splash)),wy=BoryaBackdropMotion.FISH_WATER_Y;
            rect(g,sx-d,wy-2,d*2+1,1,0xC2E7E7,power*splash*.8);
        }
    }
    private static void cavern(DrawContext g,long now,ToDoubleFunction<String> skill){
        double light=skill.applyAsDouble("фонарик"),mine=skill.applyAsDouble("шахта");
        double loot=skill.applyAsDouble("добыча");
        // Restore the painted lanterns and scene through a single continuous fade.
        // No loose bars, battle particles or arbitrary ore specks (including
        // those removed from explore.png); no effects attached to empty air.
        double darkness=1-light;
        rect(g,10,144,350,91,0x10151F,.64*darkness);
        // Pixel bounds measured from explore.png minus the (-2,-7) draw offset.
        for(int left:new int[]{38,151,274,352})
            rect(g,left,144,9,10,0x28272A,.82*darkness);
        if(loot>0){
            crate(g,171,210,loot);
            crate(g,187,210,loot);
            rect(g,174,205,10,4,0x9BAEAB,loot*.85);
            rect(g,178,204,5,2,0xD0D9C6,loot*.85);
        }
        if(mine>0)cart(g,now,mine,loot);
    }
    private static void crate(DrawContext g,int x,int y,double power){
        rect(g,x,y,14,10,0x56493C,power);
        rect(g,x+1,y+1,12,2,0x9D7957,power);
        rect(g,x+1,y+4,12,1,0xA68860,power);
        rect(g,x+1,y+8,12,1,0xB29167,power);
        rect(g,x+2,y+1,2,8,0x705D45,power);
        rect(g,x+10,y+1,2,8,0x705D45,power);
    }
    private static void cart(DrawContext g,long now,double power,double cargo){
        int x=BoryaBackdropMotion.cartX(now),y=BoryaBackdropMotion.CART_Y;
        rect(g,x-1,y+2,27,2,0x1B2529,.55*power);
        rect(g,x+2,y-9,22,10,0x303B41,power);
        rect(g,x,y-11,26,4,0x819296,power);
        rect(g,x+2,y-7,22,2,0x5C6E74,power);
        rect(g,x+4,y-5,18,4,0x43545A,power);
        rect(g,x+3,y-1,6,5,0x20272A,power);
        rect(g,x+17,y-1,6,5,0x20272A,power);
        int axle=(int)(now/100)%2;
        rect(g,x+5+axle,y+1,2,1,0x9DA8A6,power);
        rect(g,x+19+axle,y+1,2,1,0x9DA8A6,power);
        if(cargo>0){
            rect(g,x+5,y-14,6,4,0x888C83,cargo*power);
            rect(g,x+12,y-15,7,5,0xB6B2A0,cargo*power);
            rect(g,x+14,y-14,2,2,0xD8CFB7,cargo*power);
        }
    }
    private static void nether(DrawContext g,long now,double power){
        int x=BoryaBackdropMotion.PORTAL_X,y=BoryaBackdropMotion.PORTAL_Y;
        int w=BoryaBackdropMotion.PORTAL_W,h=BoryaBackdropMotion.PORTAL_H;
        // The painting has a purple portal; cover just its aperture when unlearned.
        // On confirmed purchase the darkness recedes and the energy waves appear.
        int dark=(int)(255*(1-power));
        if(dark>0)g.fill(x,y,x+w,y+h,(dark<<24)|0x211C2A);
        if(power>0){
            for(int dy=0;dy<h;dy+=4)for(int dx=0;dx<w;dx+=4){
                double wave=BoryaBackdropMotion.pulse(now,dx,dy);
                int alpha=(int)(power*(18+62*wave));
                int tint=wave>.65?0xD29AEF:0x492875;
                g.fill(x+dx,y+dy,x+Math.min(w,dx+4),y+Math.min(h,dy+4),(alpha<<24)|tint);
            }
            int edge=(int)(power*(55+35*BoryaBackdropMotion.pulse(now,0,0)));
            int color=(edge<<24)|0xE2B8F4;
            g.fill(x,y,x+w,y+1,color);
            g.fill(x,y,x+1,y+h,color);
            g.fill(x+w-1,y,x+w,y+h,color);
            for(int i=0;i<20;i++){
                int px=BoryaBackdropMotion.portalX(now,i),py=BoryaBackdropMotion.portalY(now,i);
                int alpha=(int)(power*(75+100*BoryaBackdropMotion.pulse(now,px,py)));
                g.fill(px,py,px+1+i%2,py+1+i%2,(alpha<<24)|0xE8C4F8);
            }
        }
    }
}
