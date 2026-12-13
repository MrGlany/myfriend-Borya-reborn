package net.donila.friend.client.skills;

import java.util.EnumMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Animated scenery only: never draws actors, item icons, fake slots or controls. */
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
    static void draw(DrawContext g,BoryaPages page,long now,double portal,double crops){
        g.drawTexture(BACKDROPS.get(page),-2,-7,0f,0f,374,253,374,253);
        switch(page){
            case TOOLS -> workshop(g,now);
            case HOME -> meadow(g,now,crops);
            case EXPLORE -> cavern(g,now);
            case NETHER -> nether(g,now,portal);
        }
        // Calm the surface behind controls; the landscape remains fully visible below.
        int alpha=switch(page){case TOOLS -> 58;case HOME -> 92;case EXPLORE -> 73;case NETHER -> 54;};
        int top=BoryaPages.BODY_TOP,end=page.sceneTop(),fade=10;
        g.fill(BoryaPages.BODY_LEFT,top,BoryaPages.BODY_RIGHT,end-fade,(alpha<<24)|0x15181A);
        for(int i=0;i<fade;i++)
            g.fill(BoryaPages.BODY_LEFT,end-fade+i,BoryaPages.BODY_RIGHT,end-fade+i+1,
                    ((alpha*(fade-i)/fade)<<24)|0x15181A);
    }
    private static void workshop(DrawContext g,long now){
        // Only the two painted hanging lamps breathe; the workshop is scenery.
        lamp(g,132,183,now,0xF5C77C);
        lamp(g,254,183,now+340,0xF5C77C);
    }
    private static void meadow(DrawContext g,long now,double growth){
        // Warm window reflections are fixed to the painted houses.
        int warm=28+(int)(22*BoryaBackdropMotion.pulse(now,35,181));
        g.fill(34,178,38,182,(warm<<24)|0xFFE5A3);
        g.fill(41,178,45,182,(warm<<24)|0xFFE5A3);
        // Small ripples confined to the pond; no fishing rod, fish or characters.
        for(int i=0;i<7;i++){
            int x=BoryaBackdropMotion.rippleX(now,i),y=BoryaBackdropMotion.rippleY(i);
            int alpha=35+(int)(65*BoryaBackdropMotion.pulse(now,i*11,y));
            g.fill(x,y,x+7,y+1,(alpha<<24)|0xB0DBDD);
        }
        // Crops belong to the painted garden, not to the skill node area.
        if(growth>0){
            int stage=(int)Math.floor(7*growth+.0001);
            for(int i=0;i<8;i++){
                int x=151+(i%4)*17+(i/4)*9;
                int y=189+(i/4)*12-(i%4)*2;
                int sway=stage>=6?(int)Math.round(Math.sin(now/620.0+i)*1.1):0;
                g.drawTexture(WHEAT[stage],x+sway,y,16,16,0f,0f,16,16,16,16);
            }
        }
    }
    private static void cavern(DrawContext g,long now){
        for(int x:new int[]{42,155,278,356})lamp(g,x,148,now+x*7L,0xF1BC76);
        // Glints on the existing ore seam, not a moving cart or inventory display.
        for(int i=0;i<4;i++){
            int x=289+(i%2)*9,y=170+(i/2)*10;
            int alpha=25+(int)(90*BoryaBackdropMotion.pulse(now,x,y));
            g.fill(x,y,x+1,y+1,(alpha<<24)|0xACDAD6);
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
