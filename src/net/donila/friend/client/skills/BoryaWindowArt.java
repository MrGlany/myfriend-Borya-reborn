package net.donila.friend.client.skills;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.talk.Язык;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Focused skill menu with the original medallions and a themed frame.
 * Geometry is in BoryaPages; purchases remain in BranchScreen / ClientSkillSync. */
final class BoryaWindowArt {
    // The original ring sprites have transparent margins. Scale the ring and
    // item together around one center, without the opaque branch_shadow sprite.
    private static final int RING_SIZE=52;
    private static final float ICON_SCALE=1.35f;
    private static final Identifier LOCK=Identifier.ofVanilla("container/cartography_table/locked");
    private static final Map<BoryaPages,Identifier> BACKDROPS=new EnumMap<>(BoryaPages.class);
    static {
        for(var p:BoryaPages.values())BACKDROPS.put(p,McFriend.id("textures/gui/skills/borya/"+p.key+".png"));
    }
    private final Map<String,Long> bought=new HashMap<>();
    private BoryaPages page=BoryaPages.TOOLS;
    private long opened=-1;
    BoryaPages page(){return page;}
    void start(long now){if(opened<0)opened=now;}
    boolean ready(long now){return opened>=0&&now-opened>=550;}
    void select(BoryaPages next,long now){if(next!=page){page=next;opened=now;}}
    void purchased(String id,long now){bought.put(id,now);}
    float windowScale(long now){return (float)(.92+.08*BoryaPages.smooth((now-opened)/220.0));}
    int x(Branches.Узел n){return page.x(n.id());}
    int y(Branches.Узел n){return page.y(n.id());}
    private boolean owned(String id){return OpenSkills.открыт("borya",id);}
    private static int opaque(int c){return 0xFF000000|c;}
    private int accent(){return opaque(page.accent);}
    private static void item(DrawContext g,ItemStack stack,int x,int y,float scale){
        var m=g.getMatrices();m.push();m.translate(x,y,0);
        m.scale(scale,scale,1);g.drawItem(stack,-8,-8);m.pop();
    }
    private static void centered(TextRenderer text,DrawContext g,String value,int x,int y,int width,int color){
        String line=text.getWidth(value)>width?text.trimToWidth(value,Math.max(1,width-6))+"…":value;
        g.drawCenteredTextWithShadow(text,line,x,y,color);
    }

    private void caption(DrawContext g,TextRenderer text,String value,String id,int color,double focus){
        int x=page.x(id),top=page.labelTop(id),width=page.labelWidth(id);
        int left=x-width/2,right=left+width;
        // Quiet engraved labels; only the focused node gains a warm edge.
        g.fill(left,top,right,top+BoryaPages.LABEL_HEIGHT,0xB01B1B1A);
        g.fill(left+1,top,right-1,top+1,0x505A5146);
        int edge=((int)(50+155*focus)<<24)|page.accent;
        g.fill(left+2,top+BoryaPages.LABEL_HEIGHT-1,right-2,top+BoryaPages.LABEL_HEIGHT,edge);
        var lines=text.wrapLines(Text.literal(value),width-6);
        if(lines.isEmpty())return;
        float scale=Math.min(1f,(BoryaPages.LABEL_HEIGHT-4f)/(lines.size()*text.fontHeight));
        var m=g.getMatrices();m.push();
        m.translate(x,top+(BoryaPages.LABEL_HEIGHT-lines.size()*text.fontHeight*scale)/2f,0);
        m.scale(scale,scale,1);
        for(int i=0;i<lines.size();i++){
            var line=lines.get(i);
            g.drawTextWithShadow(text,line,-text.getWidth(line)/2,i*text.fontHeight,color);
        }
        m.pop();
    }

    void background(DrawContext g,TextRenderer text,long now){
        g.drawTexture(BACKDROPS.get(page),-2,-7,0f,0f,374,253,374,253);
        g.drawCenteredTextWithShadow(text,Язык.т("mcfriend.skill_text.borya"),185,3,0xFFFFE0AB);
        for(var p:BoryaPages.values()){
            int x=BoryaPages.TAB_X+p.ordinal()*BoryaPages.TAB_W;
            boolean selected=p==page;
            g.fill(x,52,x+86,70,selected?0xFF725436:0xFF3B332C);
            g.fill(x+1,53,x+85,68,selected?0xFF4F3D2B:0xFF2D2925);
            g.fill(x+1,52,x+85,53,selected?opaque(p.accent):0xFF887355);
            if(selected)g.fill(x+3,68,x+83,69,opaque(p.accent));
            centered(text,g,Язык.ui(p.key("title")),x+43,57,79,selected?0xFFFFE0AE:0xFFD4C8B2);
        }
        // Keep the frame/header; replace the busy scenery with a quiet skill surface.
        // Nether's existing portal illustration is retained without actors or fake locks.
        if(page!=BoryaPages.NETHER) skillSurface(g);
        if(page==BoryaPages.TOOLS){
            for(int i=1;i<5;i++){
                String a=page.ids.get(i-1),b=page.ids.get(i);
                int x1=page.x(a)+BoryaPages.NODE_RADIUS,x2=page.x(b)-BoryaPages.NODE_RADIUS,y=page.y(a);
                double progress=BoryaPages.smooth((now-opened-38L*(i-1)-95)/175.0);
                int end=x1+(int)Math.round((x2-x1)*progress);
                boolean done=owned(a)&&owned(b);
                g.fill(x1,y-2,end+1,y+3,0xC01A1B19);
                g.fill(x1,y-1,end+1,y+1,done?0xFFE6D5A1:0xFF7F8176);
                if(done&&end>x1){
                    int q=x1+(int)Math.floorMod(now/40+i*7L,end-x1+1);
                    g.fill(q,y-1,Math.min(q+3,end+1),y+1,0xFFFFF1BB);
                }
            }
        }
        if(page==BoryaPages.NETHER){
            // No empty lock icons: only actual skills may display a lock.
            int notice=BoryaPages.NETHER_NOTICE_Y;
            g.fill(70,notice-2,300,notice+11,0xD43B2931);
            centered(text,g,Язык.ui(page.key("future")),185,notice,222,0xFFD4B7AF);
        }
    }

    void node(DrawContext g,TextRenderer text,Branches.Узел n,boolean owned,boolean available,double hover,long now){
        int x=x(n),y=y(n);
        double show=page.reveal(n.id(),Math.max(0,now-opened));
        if(show<.01)return;
        var m=g.getMatrices();m.push();m.translate(x,y,0);
        double focus=Math.max(0,Math.min(1,hover));
        float scale=(float)(show*(1+.07*focus));
        m.scale(scale,scale,1);m.translate(-x,-y,0);
        int tier=page.tool(n.id())?page.ids.indexOf(n.id())+1:page==BoryaPages.NETHER?5:3;
        String ring="skills/fight/ring_"+tier+"_0"+(owned?"":"_dark");
        g.drawGuiTexture(McFriend.id(ring),x-RING_SIZE/2,y-RING_SIZE/2,RING_SIZE,RING_SIZE);
        // No fan layers or per-icon offset: the item remains centered on the ring.
        item(g,n.значок(),x,y,ICON_SCALE);
        if(!owned&&!available)g.drawGuiTexture(LOCK,x+10,y+5,9,12);
        if(!owned&&available&&focus>.1){
            g.fill(x-2,y+15,x+3,y+17,accent());
        }
        m.pop();
        if(show>.90){
            int color=owned?0xFFFFD993:available?0xFFF1E6CA:0xFFBEB5A9;
            String value=page.tool(n.id())
                    ?new String[]{"I","II","III","IV","V"}[page.ids.indexOf(n.id())]:n.имя();
            caption(g,text,value,n.id(),color,focus);
        }
        Long purchase=bought.get(n.id());
        if(purchase!=null&&now-purchase<760){
            double p=Math.max(0,(now-purchase)/760.0);
            for(int j=0;j<12;j++){
                double angle=j*Math.PI/6;
                int px=x+(int)(Math.cos(angle)*(17+13*p)),py=y+(int)(Math.sin(angle)*(17+13*p)-7*p);
                g.fill(px,py,px+2,py+2,((int)(220*(1-p))<<24)|(j%3==0?0xFFF6D6:page.accent));
            }
        }
    }

    /** Pixel-aligned, restrained masonry. The page accent is used only for
     * inset trim, while the actual nodes and their animations carry the focus. */
    private void skillSurface(DrawContext g){
        int l=BoryaPages.BODY_LEFT,r=BoryaPages.BODY_RIGHT,t=BoryaPages.BODY_TOP,b=BoryaPages.BODY_BOTTOM;
        int base=switch(page){
            case TOOLS -> 0xFF35312E;
            case HOME -> 0xFF303A30;
            case EXPLORE -> 0xFF30383E;
            case NETHER -> throw new IllegalStateException("Nether uses its portal");
        };
        g.fill(l,t,r,b,base);
        // Subtle brick texture; no objects, characters, or decorative mini-scenes.
        for(int y=t+1,row=0;y<b-1;y+=16,row++){
            int bottom=Math.min(b-1,y+16);
            g.fill(l+1,y,r-1,y+1,0x12FFFFFF);
            g.fill(l+1,bottom-1,r-1,bottom,0x25000000);
            for(int x=l+1+(row%2)*24;x<r-1;x+=48){
                if(x>l+1){
                    g.fill(x,y+1,x+1,bottom-1,0x23000000);
                    g.fill(x+1,y+1,x+2,bottom-1,0x10FFFFFF);
                }
            }
        }
        // One quiet inset frame, no separate cards or fake skill slots.
        g.fill(l,t,r,t+1,0x705D5145);
        g.fill(l,b-1,r,b,0xA0191918);
        g.fill(l,t,l+1,b,0xA0191918);
        g.fill(r-1,t,r,b,0xA0191918);
        int trim=0x65000000|page.accent;
        g.fill(l+5,t+4,r-5,t+5,trim);
        g.fill(l+5,b-5,r-5,b-4,trim);
    }
}
