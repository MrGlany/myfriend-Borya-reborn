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
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Full-width illustrated skill windows, using the same rings as MineScreen.
 * Geometry is in BoryaPages; purchases remain in BranchScreen / ClientSkillSync. */
final class BoryaWindowArt {
    // The original ring sprites have transparent margins. Scale the ring and
    // item together around one center, without the opaque branch_shadow sprite.
    private static final int RING_SIZE=52;
    private static final float ICON_SCALE=1.35f;
    private static final Identifier FACE=McFriend.id("textures/gui/sprites/skills/face_1.png");
    private static final Identifier LOCK=Identifier.ofVanilla("container/cartography_table/locked");
    private static final Map<BoryaPages,Identifier> BACKDROPS=new EnumMap<>(BoryaPages.class);
    private static final Map<String,Identifier> TEXTURES=new HashMap<>();
    private static final ItemStack HAMMER=new ItemStack(Items.IRON_AXE), PICK=new ItemStack(Items.IRON_PICKAXE),
            SWORD=new ItemStack(Items.IRON_SWORD), ROD=new ItemStack(Items.FISHING_ROD),
            GRAIN=new ItemStack(Items.WHEAT), FISH=new ItemStack(Items.COD), FLOWER=new ItemStack(Items.POPPY),
            SHIELD=new ItemStack(Items.SHIELD), APPLE=new ItemStack(Items.GOLDEN_APPLE);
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
    private static Identifier texture(String name){return TEXTURES.computeIfAbsent(name,n->Identifier.ofVanilla("textures/block/"+n+".png"));}
    private static void block(DrawContext g,String name,int x,int y,int w,int h){
        g.drawTexture(texture(name),x,y,w,h,0f,0f,16,16,16,16);
    }
    private static void item(DrawContext g,ItemStack stack,int x,int y,float scale,double angle){
        var m=g.getMatrices();m.push();m.translate(x,y,0);
        if(angle!=0)m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)angle));
        m.scale(scale,scale,1);g.drawItem(stack,-8,-8);m.pop();
    }
    private static void centered(TextRenderer text,DrawContext g,String value,int x,int y,int width,int color){
        String line=text.getWidth(value)>width?text.trimToWidth(value,Math.max(1,width-6))+"…":value;
        g.drawCenteredTextWithShadow(text,line,x,y,color);
    }

    private void caption(DrawContext g,TextRenderer text,String value,String id,int color){
        int x=page.x(id),top=page.labelTop(id),width=page.labelWidth(id);
        int left=x-width/2,right=left+width;
        // A small, consistent caption rail is independent of the animated icon.
        g.fill(left,top,right,top+BoryaPages.LABEL_HEIGHT,0xD42F2B29);
        g.fill(left+1,top,right-1,top+1,0x806C6050);
        g.fill(left+1,top+BoryaPages.LABEL_HEIGHT-1,right-1,top+BoryaPages.LABEL_HEIGHT,0x80534A40);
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
        // One illustrated world per page, not cards or a separate sidebar.
        switch(page){
            case TOOLS -> workshop(g,now);
            case HOME -> home(g,now);
            case EXPLORE -> explore(g,now);
            case NETHER -> nether(g,now);
        }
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
            // The unreleased paths are drawn as distant ruined gates, never clickable nodes.
            int cy=page.y("nether_travel");
            g.drawGuiTexture(LOCK,55,cy-7,10,14);
            g.drawGuiTexture(LOCK,305,cy-7,10,14);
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
        item(g,n.значок(),x,y,ICON_SCALE,0);
        if(!owned&&!available)g.drawGuiTexture(LOCK,x+10,y+5,9,12);
        if(!owned&&available&&focus>.1){
            g.fill(x-2,y+15,x+3,y+17,accent());
        }
        m.pop();
        if(show>.90){
            int color=owned?0xFFFFD993:available?0xFFF1E6CA:0xFFBEB5A9;
            String value=page.tool(n.id())
                    ?new String[]{"I","II","III","IV","V"}[page.ids.indexOf(n.id())]:n.имя();
            caption(g,text,value,n.id(),color);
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

    private double unlocked(String id,long now){
        if(!owned(id))return 0;
        Long t=bought.get(id);
        return t==null?1:BoryaPages.smooth((now-t)/700.0);
    }
    private void workshop(DrawContext g,long now){
        int tier=0;for(int i=1;i<=5;i++)if(owned("и"+i))tier=i;
        ItemStack tool=tier==0?ItemStack.EMPTY:Branches.БОРЯ.узлы().get(tier-1).значок();
        // One character at an anvil; his whole body shares the same bob and the tool pivots at the hand.
        double phase=(now%1200)/1200.0;
        double swing=tier>0?Math.sin(phase*Math.PI)*-88:0;
        actor(g,81,224,now,tool,swing,false,owned("защита"));
        if(tier>0&&phase>.58&&phase<.86)for(int j=0;j<7;j++){
            double p=(phase-.58)/.28;
            int x=65+(int)((j-3)*p*4),y=188-(int)(Math.sin(p*Math.PI)*9+j%3);
            g.fill(x,y,x+1,y+2,((int)(230*(1-p))<<24)|0xFFD083);
        }
        // Real furnace face and animated fire, not a row of item cards.
        block(g,"furnace_front_on",153,187,26,26);
        for(int j=0;j<4;j++){
            int y=201+(int)((now/120+j*3)%6);
            g.fill(160+j*3,y,162+j*3,y+2,0xFFFFC56D);
        }
        ItemStack gear=owned("сила")?SWORD:ItemStack.EMPTY;
        int run=owned("быстро")?(int)(Math.sin(now/260.0)*13):0;
        actor(g,238+run,225,now,gear,owned("сила")?Math.sin(now/170.0)*47:0,false,owned("защита"));
        if(owned("долгожитель"))item(g,APPLE,211,189,.75f,0);
        // Warm light flickers in the static lantern sockets.
        glow(g,132,180,now,0xF5C36D);glow(g,254,180,now+310,0xF5C36D);
    }

    private void home(DrawContext g,long now){
        // Water ripples and wheat stay inside the painted pond and tilled soil.
        for(int j=0;j<7;j++){
            int x=254+(int)Math.floorMod(now/145+j*13L,72),y=188+j%3*9;
            g.fill(x,y,x+7,y+1,0x887DC0C3);
        }
        int stage=(int)(7*unlocked("грядка",now));
        for(int j=0;j<7;j++){
            int x=151+j%4*17+(j/4)*9,y=189+j/4*12-j%4*2;
            int sway=stage>5?(int)Math.round(Math.sin(now/490.0+j)*1.1):0;
            block(g,"wheat_stage"+stage,x+sway,y,16,16);
        }
        if(owned("звери")){
            int x=111+(int)Math.round(Math.sin(now/620.0)*8),y=218;
            g.fill(x-9,y-11,x+10,y-4,0xFFEEE5CF);g.fill(x-8,y-12,x+8,y-10,0xFFFFF4DF);
            g.fill(x-12,y-10,x-6,y-3,0xFFC5B393);g.fill(x-11,y-8,x-9,y-6,0xFF34322C);
            g.fill(x-6,y-4,x-4,y,0xFF856F56);g.fill(x+6,y-4,x+8,y,0xFF856F56);
        }
        if(owned("рыбалка")){
            actor(g,242,219,now,ROD,-38,true,false);
            int bob=199+(int)Math.round(Math.sin(now/320.0)*2);
            stroke(g,257,188,298,bob,0xFFD4D5C0);
            g.fill(297,bob,300,bob+2,0xFFD96253);
            if(owned("улов")&&(now%2600)<700)item(g,FISH,285,191-(int)(9*Math.sin((now%2600)/700.0*Math.PI)),.65f,-24);
        }else actor(g,139,220,now,owned("грядка")?GRAIN:ItemStack.EMPTY,0,false,false);
        if(owned("подарки")){
            // Planted flowers by the house instead of floating inventory icons.
            block(g,"poppy",75,203,12,12);block(g,"poppy",88,209,12,12);
        }
        for(int j=0;j<3;j++){
            int x=35+(int)Math.floorMod(now/190+j*11L,35),y=145-j*4-(int)(now/260%5);
            g.fill(x,y,x+2,y+2,0x66D9D5C0);
        }
    }

    private void explore(DrawContext g,long now){
        for(int x:new int[]{42,155,278,356})glow(g,x,148,now+x*7L,0xF1BC76);
        double phase=(now%1150)/1150.0;
        actor(g,103,214,now,owned("шахта")?PICK:ItemStack.EMPTY,owned("шахта")?-70*Math.sin(phase*Math.PI):0,false,false);
        if(owned("шахта")&&phase>.65&&phase<.9)for(int i=0;i<5;i++){
            int x=90-i*3,y=185+(int)((phase-.65)*32)+i%3;
            g.fill(x,y,x+2,y+1,0xFFC2BDA8);
        }
        if(owned("добыча"))block(g,"crafting_table_front",169,190,20,20);
        if(owned("фонарик"))glow(g,206,183,now,0xFFE0A0);
        if(owned("удача"))block(g,"diamond_ore",293,184,20,20);
        int step=owned("дозор")?(int)Math.round(Math.sin(now/520.0)*22):0;
        actor(g,239+step,214,now,owned("бой")?SWORD:owned("дозор")?SHIELD:ItemStack.EMPTY,
                owned("бой")?Math.sin(now/220.0)*38:0,true,false);
        // A little ore cart rolls on the visible rails, with actual wheels.
        int cart=20+(int)Math.floorMod(now/70,295);
        g.fill(cart,211,cart+25,221,0xFF343D3D);g.fill(cart+2,212,cart+23,217,0xFF798382);
        g.fill(cart+4,220,cart+8,224,0xFF242A2A);g.fill(cart+17,220,cart+21,224,0xFF242A2A);
    }

    private void nether(DrawContext g,long now){
        double reveal=unlocked("nether_travel",now);
        if(reveal>0){
            for(int j=0;j<20;j++){
                int x=160+(int)Math.floorMod(now/105+j*17L,50),y=160+(int)Math.floorMod(now/130+j*9L,44);
                g.fill(x,y,x+2,y+2,((int)(175*reveal)<<24)|0xDFA3E9);
            }
            int x=185+(int)Math.round(Math.sin(now/600.0)*10);
            actor(g,x,216,now,ItemStack.EMPTY,0,false,false);
        }else actor(g,124,224,now,ItemStack.EMPTY,0,true,false);
        for(int j=0;j<9;j++){
            int x=12+(int)Math.floorMod(now/105+j*43L,345),y=228-(int)Math.floorMod(now/95+j*13L,64);
            int alpha=70+(int)(90*(1-Math.floorMod(now/95+j*13L,64)/64.0));
            g.fill(x,y,x+1,y+2,(alpha<<24)|0xF8A062);
        }
    }

    private static void glow(DrawContext g,int x,int y,long now,int color){
        int a=19+(int)(8*Math.sin(now/150.0));
        g.fill(x-12,y-10,x+12,y+11,(a<<24)|color);
        g.fill(x-7,y-6,x+7,y+7,((a+10)<<24)|color);
        g.fill(x-3,y-3,x+3,y+4,((a+22)<<24)|color);
    }
    private static void stroke(DrawContext g,int x1,int y1,int x2,int y2,int c){
        int n=Math.max(Math.abs(x2-x1),Math.abs(y2-y1));
        for(int j=0;j<=n;j++){
            int x=x1+(x2-x1)*j/Math.max(1,n),y=y1+(y2-y1)*j/Math.max(1,n);
            g.fill(x,y,x+1,y+1,c);
        }
    }

    /** Single anchored pixel character; item rotates from wrist, head stays on shoulders. */
    private static void actor(DrawContext g,int x,int feet,long now,ItemStack held,double swing,boolean right,boolean armor){
        int bob=(int)Math.round(Math.sin(now/370.0));
        g.fill(x-9,feet-1,x+10,feet+1,0x60302826);
        int bodyY=feet+bob;
        g.fill(x-5,bodyY-18,x+5,bodyY-7,0xFF29272C);
        g.fill(x-5,bodyY-8,x-1,feet,0xFF232126);g.fill(x+1,bodyY-8,x+5,feet,0xFF232126);
        g.fill(x-4,feet-2,x-1,feet,0xFF393238);g.fill(x+2,feet-2,x+5,feet,0xFF393238);
        if(armor){g.fill(x-5,bodyY-17,x+5,bodyY-9,0xFF8A9291);g.fill(x-3,bodyY-16,x+3,bodyY-14,0xFFD1D4CC);}
        g.fill(x-7,bodyY-17,x-4,bodyY-8,0xFF3A3439);
        g.fill(x+4,bodyY-17,x+7,bodyY-8,0xFF3A3439);
        // Face sprite alpha bounds: x=[9,55), y=[9,49) of 64. Lower visible edge overlaps body.
        g.drawTexture(FACE,x-13,bodyY-36,26,26,0f,0f,64,64,64,64);
        if(!held.isEmpty()){
            int wrist=x+(right?7:-7),wy=bodyY-10;
            var m=g.getMatrices();m.push();m.translate(wrist,wy,0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float)(right?-swing:swing)));
            g.fill(-2,-6,2,2,0xFF403A40);
            item(g,held,right?5:-5,-5,.9f,right?30:-30);
            g.fill(-2,-1,2,2,0xFF343035);m.pop();
        }
    }
}
