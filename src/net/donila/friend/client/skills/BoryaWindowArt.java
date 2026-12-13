package net.donila.friend.client.skills;

import java.util.HashMap;
import java.util.List;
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

/** Five illustrated pages of Borya's journal. All state here is presentation only. */
final class BoryaWindowArt {
    private static final Identifier FACE=McFriend.id("textures/gui/sprites/skills/face_1.png");
    private static final Map<String,Identifier> TILES=new HashMap<>();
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
    private static void tile(DrawContext g,String name,int x,int y,int w,int h) {
        var id=TILES.computeIfAbsent(name,n->Identifier.ofVanilla("textures/block/"+n+".png"));
        g.drawTexture(id,x,y,0f,0f,w,h,16,16);
    }
    private static void tiled(DrawContext g,String name,int x,int y,int w,int h) {
        for(int dx=0;dx<w;dx+=16)for(int dy=0;dy<h;dy+=16)
            tile(g,name,x+dx,y+dy,Math.min(16,w-dx),Math.min(16,h-dy));
    }
    private static void item(DrawContext g,ItemStack stack,int x,int y,float scale){
        var m=g.getMatrices();m.push();m.translate(x,y,0);m.scale(scale,scale,1);
        g.drawItem(stack,-8,-8);m.pop();
    }
    private static void panel(DrawContext g,int x,int y,int w,int h,int fill,int edge){
        g.fill(x,y,x+w,y+h,0xFF111719);
        g.fill(x+1,y+1,x+w-1,y+h-1,fill);
        g.drawBorder(x+1,y+1,w-2,h-2,edge);
    }
    private static void centered(TextRenderer text,DrawContext g,String value,int x,int y,int width,int color){
        String line=text.getWidth(value)>width?text.trimToWidth(value,width-6)+"…":value;
        g.drawCenteredTextWithShadow(text,line,x,y,color);
    }

    void background(DrawContext g,TextRenderer text,List<Branches.Узел> nodes,long now){
        g.fill(-2,-7,372,246,0xFF261D18);
        tiled(g,"dark_oak_planks",0,-5,370,248);
        g.fill(0,-5,370,243,0x7C161B20);
        g.drawBorder(1,-4,368,246,0xFFC9A575);
        g.drawBorder(4,-1,362,240,0xFF715B42);
        g.fill(8,19,362,235,0xFF20292A);
        for(int x:new int[]{4,359})for(int y:new int[]{-1,232}){
            g.fill(x,y,x+7,y+7,0xFFCAAA78);g.fill(x+2,y+2,x+5,y+5,0xFF554637);
        }
        panel(g,103,-5,164,24,0xFF49382A,0xFFE1BD7D);
        g.drawCenteredTextWithShadow(text,Язык.т("mcfriend.skill_text.borya"),185,3,0xFFFFE6B1);
        for(var p:BoryaPages.values()){
            int x=BoryaPages.TAB_X+p.ordinal()*BoryaPages.TAB_W;
            boolean selected=p==page;
            panel(g,x,51,69,20,selected?0xFF4A4437:0xFF263033,selected?opaque(p.accent):0xFF59605B);
            if(selected)g.fill(x+3,68,x+66,70,opaque(p.accent));
            centered(text,g,Язык.ui(p.key("title")),x+34,57,63,selected?opaque(p.accent):0xFFC3C9C4);
        }
        if(page==BoryaPages.TOOLS){
            panel(g,10,76,350,68,0xFF34352E,0xFF6D6851);
            panel(g,10,148,350,84,0xFF483A2C,0xFF937652);
            workshop(g,now);
            for(int i=1;i<page.ids.size();i++){
                String a=page.ids.get(i-1),b=page.ids.get(i);
                int x1=page.x(a)+19,x2=page.x(b)-19;
                g.fill(x1,107,x2+1,112,0xFF191E1C);
                g.fill(x1,108,x2+1,111,owned(a)&&owned(b)?accent():0xFF73746A);
                g.fill((x1+x2)/2,106,(x1+x2)/2+2,113,owned(a)&&owned(b)?0xFFFFE0A1:0xFF98958A);
            }
        }else{
            panel(g,10,76,112,156,0xFF343C37,accent());
            panorama(g,now);
            if(page==BoryaPages.NETHER)future(g,text);
            for(var n:nodes){
                int x=x(n),y=y(n);
                int width=page==BoryaPages.NETHER?132:70;
                panel(g,x-width/2,y-26,width,70,0xFF303A39,0xFF56645E);
            }
        }
        int count=(int)page.ids.stream().filter(this::owned).count();
        if(page!=BoryaPages.TOOLS){
            g.fill(13,216,119,229,0xE51A2424);
            centered(text,g,Язык.ui(page.key("title"))+"  "+count+"/"+page.ids.size(),66,219,102,accent());
        }else{
            g.fill(13,215,357,229,0xEE2B251E);
            centered(text,g,Язык.ui(page.key("hint"))+"  "+count+"/"+page.ids.size(),185,218,338,accent());
        }
    }

    void node(DrawContext g,TextRenderer text,Branches.Узел n,boolean owned,boolean available,double hover,long now){
        int x=x(n),y=y(n);
        double show=page.reveal(n.id(),Math.max(0,now-opened));
        if(show<.01)return;
        var m=g.getMatrices();m.push();m.translate(x,y,0);
        float scale=(float)(show*(1+.07*Math.max(0,hover)));
        m.scale(scale,scale,1);m.translate(-x,-y,0);
        int color=owned?accent():available?0xFFD2D0AD:0xFF757C77;
        g.fill(x-16,y-18,x+17,y+19,0xFF151B1C);
        g.fill(x-19,y-14,x+20,y+15,0xFF151B1C);
        g.fill(x-15,y-16,x+16,y+17,color);
        g.fill(x-17,y-13,x+18,y+14,color);
        g.fill(x-13,y-14,x+14,y+15,owned?0xFF4B5442:0xFF293535);
        g.fill(x-15,y-11,x+16,y+12,owned?0xFF4B5442:0xFF293535);
        item(g,n.значок(),x,y,1.35f);
        if(owned){
            g.fill(x+10,y+9,x+19,y+18,0xFF2D4932);
            g.fill(x+12,y+13,x+14,y+15,0xFFC9F0A5);
            g.fill(x+14,y+11,x+17,y+13,0xFFC9F0A5);
            g.fill(x+13,y+14,x+15,y+16,0xFFC9F0A5);
        }else if(!available){
            g.drawGuiTexture(Identifier.ofVanilla("container/cartography_table/locked"),x+9,y+6,10,14);
        }
        m.pop();
        String label=n.имя();
        if(page==BoryaPages.TOOLS){
            String[] roman={"I","II","III","IV","V"};
            centered(text,g,roman[page.ids.indexOf(n.id())],x,y+22,64,color);
        }else{
            int width=page==BoryaPages.NETHER?124:64;
            var lines=text.wrapLines(Text.literal(label),width);
            for(int j=0;j<Math.min(2,lines.size());j++){
                var line=lines.get(j);
                g.drawText(text,line,x-text.getWidth(line)/2,y+21+j*9,color,true);
            }
        }
        Long purchase=bought.get(n.id());
        if(purchase!=null&&now-purchase<650){
            double p=Math.max(0,(now-purchase)/650.0);
            for(int j=0;j<8;j++){
                double a=j*Math.PI/4;
                int px=x+(int)(Math.cos(a)*(16+9*p)),py=y+(int)(Math.sin(a)*(16+9*p));
                g.fill(px,py,px+2,py+2,((int)(220*(1-p))<<24)|page.accent);
            }
        }
    }

    private void workshop(DrawContext g,long now){
        tiled(g,"oak_planks",13,151,344,63);g.fill(13,151,357,214,0xA04B3727);
        g.fill(13,200,357,214,0xFF543A2A);
        for(int i=0;i<5;i++){
            int cx=45+70*i;
            g.fill(cx-29,155,cx+29,200,0xFF382E25);
            g.drawBorder(cx-29,155,58,45,0xFF8F7350);
            g.fill(cx-26,194,cx+26,198,0xFFAC8352);
            if(i<4)g.fill(cx+34,151,cx+35,214,0xFF6E5235);
        }
        // Each acquired material tier lights up its own display rack.
        var tools=Branches.БОРЯ.узлы().stream().filter(n->page.ids.contains(n.id())).toList();
        for(var n:tools){
            int cx=page.x(n.id());
            if(!owned(n.id())){
                g.fill(cx-10,174,cx+10,176,0xFF746047);
                g.fill(cx-1,164,cx+1,188,0xFF746047);
                continue;
            }
            item(g,n.значок(),cx-13,176,1.15f);
            for(int j=0;j<n.веер().size();j++)item(g,n.веер().get(j).что(),cx+4+j*16,178,1f);
            int spark=(int)((now/100+cx)%17);
            g.fill(cx-22+spark,160,cx-21+spark,162,0xFFF9D998);
        }
    }

    private void panorama(DrawContext g,long now){
        int x=13,y=79;
        // The illustration has its own bounds and never draws into skill labels.
        g.fill(x,y,119,216,switch(page){case HOME->0xFF91BBA6;case EXPLORE->0xFF3B5667;case BODY->0xFFBA9276;default->0xFF542B34;});
        switch(page){
            case HOME -> {
                g.fill(13,147,119,216,0xFF718C48);
                for(int j=0;j<3;j++){
                    int cx=16+(int)Math.floorMod(now/190+j*36L,77);
                    g.fill(cx,91+j*12,cx+23,95+j*12,0xFFE5E1C0);
                }
                tiled(g,"oak_planks",19,117,43,37);
                for(int j=0;j<8;j++)g.fill(15+j*3,117-j,66-j*3,118-j,0xFF704B34);
                g.fill(34,135,45,154,0xFF503B2A);
                g.fill(72,159,115,209,0xFF507C8E);
                for(int j=0;j<4;j++){int yy=166+j*10;int xx=75+(int)Math.floorMod(now/180+j*9L,27);g.fill(xx,yy,xx+9,yy+1,0xFF9CC4C2);}
                if(owned("грядка"))for(int j=0;j<4;j++)item(g,new ItemStack(Items.WHEAT),24+j*11,181+(j%2)*8,.75f);
                if(owned("звери"))item(g,new ItemStack(Items.WHEAT_SEEDS),29,163,1);
                if(owned("рыбалка"))item(g,new ItemStack(Items.FISHING_ROD),89,158,1);
                if(owned("улов"))item(g,new ItemStack(Items.COD),100,194,1);
                if(owned("подарки"))item(g,new ItemStack(Items.POPPY),48,160,1);
                borya(g,59,208,now);
            }
            case EXPLORE -> {
                for(int j=0;j<14;j++){int xx=13+j*8,yy=119+(int)(8*Math.sin(j*.7));g.fill(xx,yy,Math.min(xx+8,119),216,0xFF414D51);}
                tiled(g,"stone",13,175,106,41);
                g.fill(23,129,57,175,0xFF262D32);
                if(owned("шахта"))item(g,new ItemStack(Items.IRON_PICKAXE),39,155,1.3f);
                if(owned("добыча"))item(g,new ItemStack(Items.CRAFTING_TABLE),97,188,1.3f);
                if(owned("фонарик")){int glow=70+(int)(15*Math.sin(now/210.0));g.fill(73,116,102,149,(glow<<24)|0xFFD173);item(g,new ItemStack(Items.LANTERN),87,132,1);}
                if(owned("удача"))item(g,new ItemStack(Items.DIAMOND),26,193,1);
                if(owned("дозор"))item(g,new ItemStack(Items.SHIELD),105,160,1);
                if(owned("бой"))item(g,new ItemStack(Items.IRON_SWORD),68,173,1);
                borya(g,64,212,now);
            }
            case BODY -> {
                tiled(g,"oak_planks",13,170,106,46);
                g.fill(13,170,119,173,0xFF714C39);
                g.fill(25,107,107,169,0xFF6F5146);
                g.drawBorder(25,107,82,62,0xFFD3A57B);
                borya(g,66,182,now);
                if(owned("защита"))item(g,new ItemStack(Items.IRON_CHESTPLATE),32,144,1.2f);
                if(owned("сила"))item(g,new ItemStack(Items.IRON_SWORD),100,144,1.2f);
                if(owned("быстро"))item(g,new ItemStack(Items.FEATHER),36+(int)(4*Math.sin(now/200.0)),195,1);
                if(owned("долгожитель"))item(g,new ItemStack(Items.GOLDEN_APPLE),96,195,1);
            }
            case NETHER -> {
                tiled(g,"netherrack",13,173,106,43);
                g.fill(13,201,119,216,0xFF7E3025);
                tiled(g,"obsidian",34,105,64,88);
                g.fill(46,117,86,181,0xFF392142);
                if(owned("nether_travel")){
                    for(int j=0;j<16;j++){
                        int xx=46+(int)Math.floorMod(now/90+j*13L,38);
                        int yy=117+(int)Math.floorMod(now/120+j*9L,62);
                        g.fill(xx,yy,xx+2,yy+2,0xFFD082E7);
                    }
                    g.fill(46,117,86,181,0x407F3BD0);
                    borya(g,66,209,now);
                }else borya(g,25,211,now);
                for(int j=0;j<4;j++){
                    int xx=15+(int)Math.floorMod(now/125+j*23L,100);
                    int yy=98+(int)Math.floorMod(now/150+j*27L,100);
                    g.fill(xx,yy,xx+1,yy+2,0xFFEAA06F);
                }
            }
            default -> {}
        }
    }

    private static void borya(DrawContext g,int x,int feet,long now){
        int bob=(int)Math.round(Math.sin(now/400.0));
        g.fill(x-10,feet-1,x+11,feet+1,0x55402924);
        g.fill(x-5,feet-16,x+5,feet-5,0xFF302D34);
        g.fill(x-5,feet-6,x-1,feet,0xFF211F25);
        g.fill(x+1,feet-6,x+5,feet,0xFF211F25);
        g.fill(x-8,feet-15+bob,x-5,feet-7+bob,0xFF423941);
        g.fill(x+5,feet-15-bob,x+8,feet-7-bob,0xFF423941);
        g.drawTexture(FACE,x-13,feet-32+bob,26,26,0f,0f,64,64,64,64);
    }

    private void future(DrawContext g,TextRenderer text){
        // No fake prerequisites: unreleased Nether sections are not skill nodes.
        for(int j=0;j<4;j++){
            int x=130+j*57;
            panel(g,x,158,52,55,0xFF303033,0xFF57555A);
            g.drawGuiTexture(Identifier.ofVanilla("container/cartography_table/locked"),x+21,177,10,14);
        }
        centered(text,g,Язык.ui(page.key("future")),241,218,214,0xFFB5AEAC);
    }
}
