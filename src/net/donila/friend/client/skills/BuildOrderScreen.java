package net.donila.friend.client.skills;

import net.donila.friend.build.BuildSkills;
import net.donila.friend.build.Чертёж;
import net.donila.friend.client.ClientSession;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.build.СтройкаКоманда;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/** Client presentation only: server validates every order. */
public final class BuildOrderScreen extends Screen {
    private static final int W=360,H=258;
    private static final Чертёж.Вид[] KINDS={Чертёж.Вид.ФАРМА,Чертёж.Вид.ДОМ,Чертёж.Вид.ТОРГ};
    private static final String[] NAMES={"farm","house","trade"};
    private final ClientSession session;
    private net.minecraft.util.math.BlockPos support;
    private boolean previewing;
    private int selected=0;
    private float scale=1;
    private double left,top;

    public BuildOrderScreen(MinecraftClient client) {
        super(Text.translatable("mcfriend.ui.build_order.title"));
        session=new ClientSession(client.player,client.world,client.getNetworkHandler());
        var draft=BuildGhost.draft(client);
        previewing=draft!=null;
        if(previewing){support=draft.support();selected=draft.kind();}
        else support=СтройкаКоманда.targetSupport(client.player);
    }
    private boolean live() {
        return client!=null && client.currentScreen==this && session.live(client.player,client.world,client.getNetworkHandler());
    }
    private boolean unlocked() {
        return ClientPlayNetworking.canSend(СтройкаКоманда.Request.TYPE)
                && OpenSkills.открыт("build",BuildSkills.СТРОИТЕЛЬ)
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
            BlueprintPreview.draw(g,KINDS[i],x+55,67);
            label(g,Text.translatable("mcfriend.command.build."+NAMES[i]),x+55,103,103,chosen?0xFFFFD18B:0xFFD8E5E5,true);
            label(g,Text.translatable("mcfriend.ui.build_order."+NAMES[i]),x+55,114,103,0xFFA8C2C5,true);
            if(!unlocked()) g.drawGuiTexture(net.minecraft.util.Identifier.ofVanilla("container/cartography_table/locked"),x+93,37,10,14);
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
        if(selected==0) label(g,Text.translatable(OpenSkills.инструменты()>0?"mcfriend.ui.build_order.hoe_required":"mcfriend.build.hoe_skill"),180,194,328,0xFFFFD18B,true);
        label(g,Text.translatable(previewing?"mcfriend.ui.build_order.review_hint":"mcfriend.ui.build_order.hint"),180,227,328,0xFFB7CFD1,true);
        label(g,support==null?Text.translatable("mcfriend.ui.build_order.site"):Text.translatable("mcfriend.ui.build_order.center",support.getX(),support.getY()+1,support.getZ()),
                180,237,328,support==null?0xFFB7CFD1:0xFFFFD18B,true);
        // Keep the footer above the lower frame by moving it into the title band
        // of the separate control strip at the bottom.
        pose.pop();
        // Buttons sit in a second strip within the visible panel, above help.
        pose.push();pose.translate(left,top,0);pose.scale(scale,scale,1);
        boolean ready=!BuildGhost.pending() && unlocked() && support!=null;
        button(g,15,207,209,17,Text.translatable(BuildGhost.pending()?"mcfriend.ui.build_order.pending":!unlocked()?"mcfriend.ui.build_order.locked":support==null?"mcfriend.ui.build_order.no_target":previewing?"mcfriend.ui.build_order.confirm":"mcfriend.ui.build_order.preview"),ready,hit(mx,my,15,207,209,17));
        button(g,230,207,114,17,Text.translatable(previewing?"mcfriend.ui.build_order.clear":"mcfriend.ui.build_order.stop"),!BuildGhost.pending(),hit(mx,my,230,207,114,17));
        pose.pop();
    }
    private void button(DrawContext g,int x,int y,int w,int h,Text t,boolean active,boolean hover){
        g.fill(x,y,x+w,y+h,active?(hover?0xFF8A6539:0xFF503B28):0xFF3B4140);
        g.drawBorder(x,y,w,h,active?0xFFD4AF75:0xFF78817D);
        label(g,t,x+w/2,y+5,w-6,active?0xFFFFE3B4:0xFFAAAAAA,true);
    }
    private void order(int action){
        if(!live() || !ClientPlayNetworking.canSend(СтройкаКоманда.Request.TYPE))return;
        BuildGhost.send(client,action,action==СтройкаКоманда.CANCEL||action==СтройкаКоманда.CLEAR?null:support);
    }
    @Override public boolean mouseClicked(double mouseX,double mouseY,int button){
        if(button!=0||!live())return false;
        layout();double x=(mouseX-left)/scale,y=(mouseY-top)/scale;
        if(BuildGhost.pending())return true;
        for(int i=0;i<3;i++)if(hit(x,y,13+i*112,33,110,91)){if(!previewing)selected=i;return true;}
        if(hit(x,y,15,207,209,17)){if(unlocked()&&support!=null)order(previewing?selected:СтройкаКоманда.PREVIEW+selected);return true;}
        if(hit(x,y,230,207,114,17)){order(previewing?СтройкаКоманда.CLEAR:СтройкаКоманда.CANCEL);return true;}
        return super.mouseClicked(mouseX,mouseY,button);
    }
}
