package net.donila.friend.client.skills;

import net.donila.friend.build.BuildSkills;
import net.donila.friend.build.Чертёж;
import net.donila.friend.client.ClientSession;
import net.donila.friend.skills.OpenSkills;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client presentation only: existing server commands authorize and create orders. */
public final class BuildOrderScreen extends Screen {
    private static final int W=360,H=258;
    private static final Чертёж.Вид[] KINDS={Чертёж.Вид.ФАРМА,Чертёж.Вид.ДОМ,Чертёж.Вид.ТОРГ};
    private static final String[] NAMES={"farm","house","trade"};
    private final ClientSession session;
    private int selected=0;
    private float scale=1;
    private double left,top;

    public BuildOrderScreen(MinecraftClient client) {
        super(Text.translatable("mcfriend.ui.build_order.title"));
        session=new ClientSession(client.player,client.world,client.getNetworkHandler());
    }
    private boolean live() {
        return client!=null && client.currentScreen==this && session.live(client.player,client.world,client.getNetworkHandler());
    }
    private boolean unlocked() {
        return OpenSkills.открыт("build",BuildSkills.СТРОИТЕЛЬ)
                && OpenSkills.открыт("build",BuildSkills.СКОРОСТЬ)
                && OpenSkills.открыт("build",BuildSkills.САМ);
    }
    @Override public boolean shouldPause(){return false;}
    private void layout(){
        scale=Math.min(1f,Math.min((width-12f)/W,(height-12f)/H));
        left=(width-W*scale)/2; top=(height-H*scale)/2;
    }
    private boolean hit(double x,double y,int a,int b,int w,int h){
        return x>=a&&x<a+w&&y>=b&&y<b+h;
    }
    private void label(DrawContext g,Text t,int x,int y,int max,int color,boolean center){
        var pose=g.getMatrices();pose.push();pose.translate(x,y,0);
        float f=Math.min(1f,max/(float)Math.max(1,textRenderer.getWidth(t)));
        pose.scale(f,f,1);
        if(center)g.drawCenteredTextWithShadow(textRenderer,t,0,0,color);
        else g.drawTextWithShadow(textRenderer,t,0,0,color);
        pose.pop();
    }
    @Override public void render(DrawContext g,int mouseX,int mouseY,float delta){
        if(!live()){close();return;}
        renderBackground(g,mouseX,mouseY,delta);
        layout();
        double mx=(mouseX-left)/scale,my=(mouseY-top)/scale;
        var pose=g.getMatrices();pose.push();pose.translate(left,top,0);pose.scale(scale,scale,1);
        g.fill(0,0,W,H,0xFF211A16);g.fill(2,2,W-2,H-2,0xFF997447);
        g.fill(5,5,W-5,H-5,0xFF3B2C23);g.fill(9,26,W-9,H-9,0xFF172D38);
        g.drawBorder(8,25,W-16,H-33,0xFFC09964);
        g.fill(90,1,270,24,0xFF211A16);g.fill(92,3,268,22,0xFFD1A774);g.fill(95,5,265,20,0xFF4F3829);
        label(g,title,180,8,165,0xFFFFDB9D,true);
        for(int i=0;i<3;i++){
            int x=13+i*112;boolean chosen=i==selected;
            g.fill(x,33,x+110,124,chosen?0xFF365362:0xFF223D49);
            g.drawBorder(x,33,110,91,chosen?0xFFFFD18B:hit(mx,my,x,33,110,91)?0xFFADC2C4:0xFF607982);
            for(int gx=x+5;gx<x+106;gx+=8)g.fill(gx,38,gx+1,99,0x1838ABC4);
            for(int gy=39;gy<100;gy+=8)g.fill(x+4,gy,x+106,gy+1,0x1838ABC4);
            preview(g,i,x+55,67);
            label(g,Text.translatable("mcfriend.command.build."+NAMES[i]),x+55,103,103,chosen?0xFFFFD18B:0xFFD8E5E5,true);
            label(g,Text.translatable("mcfriend.ui.build_order."+NAMES[i]),x+55,115,103,0xFFA8C2C5,true);
        }
        label(g,Text.translatable("mcfriend.ui.build_order.materials"),15,132,330,0xFFFFD18B,false);
        int i=0;
        for(var entry:Чертёж.of(KINDS[selected]).цена().entrySet()){
            int x=15+(i%2)*166,y=144+(i/2)*15;
            var item=pose;item.push();item.translate(x,y,0);item.scale(.72f,.72f,1);
            g.drawItem(new ItemStack(entry.getKey()),0,0);item.pop();
            label(g,entry.getKey().getName().copy().append(" ×"+entry.getValue()),x+15,y+2,147,0xFFE0E9E6,false);
            i++;
        }
        label(g,Text.translatable("mcfriend.ui.build_order.hint"),180,227,328,0xFFB7CFD1,true);
        label(g,Text.translatable("mcfriend.ui.build_order.site"),180,237,328,0xFFB7CFD1,true);
        // Keep the footer above the lower frame by moving it into the title band
        // of the separate control strip at the bottom.
        pose.pop();
        // Buttons sit in a second strip within the visible panel, above help.
        pose.push();pose.translate(left,top,0);pose.scale(scale,scale,1);
        button(g,15,207,209,17,Text.translatable(unlocked()?"mcfriend.ui.build_order.order":"mcfriend.ui.build_order.locked"),unlocked(),hit(mx,my,15,207,209,17));
        button(g,230,207,114,17,Text.translatable("mcfriend.ui.build_order.stop"),true,hit(mx,my,230,207,114,17));
        pose.pop();
    }
    private void button(DrawContext g,int x,int y,int w,int h,Text t,boolean active,boolean hover){
        g.fill(x,y,x+w,y+h,active?(hover?0xFF8A6539:0xFF503B28):0xFF3B4140);
        g.drawBorder(x,y,w,h,active?0xFFD4AF75:0xFF78817D);
        label(g,t,x+w/2,y+5,w-6,active?0xFFFFE3B4:0xFFAAAAAA,true);
    }
    private static int tint(Чертёж.Элемент e){
        var b=e.состояние();
        if(b.isOf(Blocks.WATER))return 0xFF4D9DD9;
        if(b.isOf(Blocks.WHEAT))return 0xFFE6C875;
        if(b.isOf(Blocks.FARMLAND))return 0xFF95613B;
        if(b.isOf(Blocks.GLASS))return 0xFF9CD8E5;
        if(b.isOf(Blocks.OAK_LOG))return 0xFF88613F;
        if(b.isOf(Blocks.OAK_PLANKS))return 0xFFD2AD72;
        if(b.isOf(Blocks.OAK_FENCE)||b.isOf(Blocks.OAK_FENCE_GATE))return 0xFFB68A51;
        if(b.isOf(Blocks.RED_CARPET))return 0xFFBA5150;
        if(b.isOf(Blocks.BLUE_CARPET))return 0xFF527BC4;
        return 0xFFE0AE60;
    }
    private static void preview(DrawContext g,int i,int cx,int cy){
        var list=Чертёж.of(KINDS[i]).элементы();
        // Orthographic miniatures derive from the same server blueprint, never
        // hand-maintained costs or a misleading generic farm icon.
        if(i==1){
            for(var e:list) if(e.z()==-2){
                int x=cx+e.x()*10-5,y=cy+19-e.y()*9;
                g.fill(x,y,x+10,y+9,tint(e));g.drawBorder(x,y,10,9,0x55332018);
            }
        }else{
            for(var e:list){
                int x=cx+e.x()*6-3,y=cy+e.z()*6-3;
                g.fill(x,y,x+6,y+6,tint(e));
                if(e.y()>0)g.fill(x+1,y+1,x+5,y+5,tint(e));
            }
        }
    }
    private void command(String cmd){
        if(!live())return;
        client.getNetworkHandler().sendChatCommand("боря строй "+cmd);
        close();
    }
    @Override public boolean mouseClicked(double mouseX,double mouseY,int button){
        if(button!=0||!live())return false;
        layout();double x=(mouseX-left)/scale,y=(mouseY-top)/scale;
        for(int i=0;i<3;i++)if(hit(x,y,13+i*112,33,110,91)){selected=i;return true;}
        if(hit(x,y,15,207,209,17)){if(unlocked())command(KINDS[selected].ключ);return true;}
        if(hit(x,y,230,207,114,17)){command("стоп");return true;}
        return super.mouseClicked(mouseX,mouseY,button);
    }
}
