package net.donila.friend.client.skills;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.ToDoubleFunction;
import net.donila.friend.McFriend;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Skill-reactive scenery, no extra controls or Borya avatars. All effects are client-only. */
final class BoryaBackdropArt {
    private static final Map<BoryaPages,Identifier> BACKDROPS=new EnumMap<>(BoryaPages.class);
    private static final Identifier[] WHEAT=new Identifier[8];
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
        double[] tier=new double[5];
        for(int i=0;i<5;i++)tier[i]=skill.applyAsDouble("и"+(i+1));
        double strength=skill.applyAsDouble("сила"),armor=skill.applyAsDouble("защита");
        double speed=skill.applyAsDouble("быстро"),life=skill.applyAsDouble("долгожитель");
        lamp(g,132,183,now,0xF5C77C);
        lamp(g,254,183,now+340,0xF5C77C);
        // Each acquired tool tier contributes its own inset light on the forge,
        // never a duplicate inventory item or a new clickable object.
        int[] metals={0xC4A06A,0xB9B2A0,0xF3BA6A,0x83D8CA,0xCF9AE5};
        for(int i=0;i<5;i++){
            int x=150+i*9;
            double power=tier[i];
            rect(g,x,191,7,2,metals[i],.8*power);
            rect(g,x+1,193,5,1,metals[i],.28*power);
        }
        // Warm furnace embers and forge sparks only after the relevant tier.
        double heat=.22*tier[0]+.18*tier[1]+.20*tier[2]+.20*tier[3]+.20*tier[4];
        if(heat>0){
            rect(g,149,204,31,9,0xD36B35,.34*heat);
            for(int i=0;i<9;i++){
                int x=151+i*3,y=209-(int)(3*BoryaBackdropMotion.pulse(now,i*7,4));
                rect(g,x,y,2,213-y,0xFFCA70,.88*heat);
            }
            for(int i=0;i<5;i++){
                int age=(int)Math.floorMod(now/45+i*9L,35);
                int x=73+(i-2)*3+(i%2==0?age/8:-age/8);
                int y=201-age/4;
                rect(g,x,y,1,1,metals[i],tier[i]*(1-age/35.0));
            }
        }
        // Armor: a soft metal highlight on the existing anvil, not a floating icon.
        if(armor>0){
            rect(g,49,195,27,2,0xC4D5DB,.6*armor);
            int x=50+(int)Math.floorMod(now/95,24);
            rect(g,x,195,3,1,0xFFFFFF,.8*armor);
        }
        // Strength: the painted practice target flashes with a restrained impact.
        double impact=Math.max(0,1-Math.floorMod(now,2800)/420.0)*strength;
        for(int i=0;i<4;i++){
            int d=(int)(2+9*(1-impact));
            rect(g,291+d,197+i-2,2,1,0xFFCD84,impact*.9);
            rect(g,291-d,197-i+2,2,1,0xFFCD84,impact*.9);
        }
        if(speed>0){
            // A quick light sweep along the bench edge, confined to its surface.
            int x=210+(int)Math.floorMod(now/24,53);
            rect(g,x,198,5,1,0xD6E4E4,.72*speed);
            rect(g,x-4,199,3,1,0xD6E4E4,.28*speed);
        }
        if(life>0){
            // Steady golden hearth glow signifies longevity without an item sprite.
            double glow=(.15+.12*BoryaBackdropMotion.pulse(now,9,3))*life;
            rect(g,145,200,39,16,0xE9B56A,glow);
            rect(g,151,213,27,2,0xF8D38B,.45*life);
        }
    }

    private static void meadow(DrawContext g,long now,ToDoubleFunction<String> skill){
        double growth=skill.applyAsDouble("грядка"),animals=skill.applyAsDouble("звери");
        double fishing=skill.applyAsDouble("рыбалка"),catching=skill.applyAsDouble("улов");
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
        if(fishing>0){
            // A bobber floats at the shoreline; expanding water rings indicate bites.
            int x=267,y=204+(int)Math.round(Math.sin(now/370.0));
            rect(g,x-1,y-3,3,2,0xF4EEE0,fishing);
            rect(g,x-1,y-1,3,2,0xC95748,fishing);
            double p=Math.floorMod(now,1800)/1800.0;
            int span=2+(int)(9*p);
            rect(g,x-span,y+2,2*span+1,1,0xC2E8E4,fishing*(1-p)*.6);
            rect(g,x-span/2,y+4,span+1,1,0x9CCBCD,fishing*(1-p)*.4);
        }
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
        rect(g,x-10,y-1,21,2,0x34472E,.28*power);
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
            rect(g,sx-d,wy-5,1,2,0xDEEFE4,power*splash);
            rect(g,sx+d,wy-6,1,2,0xDEEFE4,power*splash);
        }
    }
    private static void cavern(DrawContext g,long now,ToDoubleFunction<String> skill){
        double light=skill.applyAsDouble("фонарик"),mine=skill.applyAsDouble("шахта");
        double loot=skill.applyAsDouble("добыча"),luck=skill.applyAsDouble("удача");
        double fight=skill.applyAsDouble("бой"),watch=skill.applyAsDouble("дозор");
        // Darken the actual cavern before the skill, then light it gradually.
        // This is background illumination only: the buttons and captions render later.
        rect(g,10,145,350,90,0x10151F,.68*(1-light));
        for(int x:new int[]{42,155,278,356}){
            // Dark lantern core disappears as the skill becomes active.
            rect(g,x-3,144,6,7,0x272B2D,.92*(1-light));
            if(light>0){
                int left=Math.max(11,x-18),right=Math.min(359,x+18);
                for(int band=0;band<3;band++){
                    int inset=band*4,l=Math.max(left,x-18+inset),r=Math.min(right,x+18-inset);
                    rect(g,l,145+band*2,r-l,22-band*5,0xE7B878,light*(.045+band*.025));
                }
                rect(g,x-2,146,4,4,0xFFE1A0,.95*light);
                if(x<350)lamp(g,x,148,now+x*7L,0xF1BC76);
            }
        }
        if(loot>0){
            // A compact stack of ore crates on the floor, shaded as part of the mine.
            crate(g,171,210,loot);
            crate(g,187,210,loot);
            rect(g,174,205,10,4,0x9BAEAB,loot*.85);
            rect(g,178,204,5,2,0xD0D9C6,loot*.85);
        }
        if(luck>0){
            for(int i=0;i<6;i++){
                int x=285+(i%3)*8,y=171+(i/3)*10;
                double glint=BoryaBackdropMotion.pulse(now,x,y);
                rect(g,x,y,2,2,0x8ACBC9,luck*(.25+.5*glint));
                if(glint>.75)rect(g,x+1,y-1,1,4,0xE1FCF4,luck*.8);
            }
        }
        if(fight>0){
            // A brief metallic impact against a distant rock, never a floating sword.
            double p=Math.floorMod(now,2700)/2700.0;
            if(p<.19){
                double k=p/.19;
                for(int i=0;i<5;i++){
                    int x=77+(int)((i-2)*8*k),y=195-(int)(9*Math.sin(k*Math.PI)+i%2*4);
                    rect(g,x,y,2,1,0xE6D0AD,fight*(1-k));
                }
            }
        }
        if(watch>0){
            // A small watch-light sweeps the distant tunnel without a character.
            int x=BoryaBackdropMotion.pingPong(now,5200,204,247);
            rect(g,x-7,186,15,2,0xB6CFD6,.14*watch);
            rect(g,x-3,188,7,1,0xD1E6E5,.65*watch);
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
        // The lava is ambient background even when the skill is closed.
        for(int i=0;i<7;i++){
            int px=15+(int)Math.floorMod(now/150+i*47L,333);
            int py=225+(i%3)*3;
            int alpha=22+(int)(40*BoryaBackdropMotion.pulse(now,px,py));
            g.fill(px,py,px+3,py+1,(alpha<<24)|0xF6AF6B);
        }
    }
    private static void lamp(DrawContext g,int x,int y,long now,int color){
        int alpha=12+(int)(12*BoryaBackdropMotion.pulse(now,x,y));
        // Tapered pixel highlights stay inside the backdrop, away from labels.
        g.fill(x-7,y-4,x+8,y+5,(alpha<<24)|color);
        g.fill(x-4,y-7,x+5,y+8,(alpha<<24)|color);
        g.fill(x-2,y-3,x+3,y+4,((alpha+25)<<24)|color);
    }
}
