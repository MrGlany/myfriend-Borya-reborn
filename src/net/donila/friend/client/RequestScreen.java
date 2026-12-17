package net.donila.friend.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.donila.friend.net.MineRequests;
import net.donila.friend.net.CraftRequests;
import net.donila.friend.task.CraftOrder;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.donila.friend.task.ЗаказДобычи;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

/** A resource ledger: a separate category strip, searchable catalog and request details. */
public final class RequestScreen extends Screen {
    private static final int GOLD=0xFFFFD49A, PAPER=0xFFE9D9BC, INK=0xFF2C211A, DARK=0xFF211A16;
    private static final int ROWS=5;
    private static final int[] QUICK_STEPS={-64,-32,-16,16,32,64};
    private final ClientSession session;
    private final List<Item> catalog=new ArrayList<>();
    private List<Item> results=List.of();
    private TextFieldWidget search;
    private TextFieldWidget quantity;
    private Item selected;
    private boolean crafting;
    private CraftRequests.Snapshot craftSnapshot;
    private int left,top,w,h,page,ticks,lastQuery=-100,lastAction=-100;
    private float open=0;
    private MineRequests.Snapshot snapshot;
    private String previousSearch="";
    private String previousQuantity="16";
    private boolean waiting;

    private RequestScreen(MinecraftClient client) {
        super(Text.translatable("mcfriend.requests.title"));
        session=new ClientSession(client.player,client.world,client.getNetworkHandler());
        refill();
    }
    private void refill(){
        catalog.clear();
        if(crafting){for(Item item:Registries.ITEM)if(item!=Items.AIR)catalog.add(item);}
        else for(Block block:Registries.BLOCK)if(MineRequests.catalog(block))catalog.add(block.asItem());
        catalog.sort(Comparator.comparing(b->b.getName().getString().toLowerCase(Locale.ROOT)));
    }
    private void switchTab(boolean next){
        if(crafting==next||next&&!ClientPlayNetworking.canSend(CraftRequests.Request.TYPE))return;
        crafting=next;selected=null;snapshot=null;craftSnapshot=null;waiting=false;lastQuery=-100;lastAction=-100;page=0;
        refill();filter(search.getText());send(MineRequests.QUERY);
    }
    static void register() {
        KeyBinding key=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.mcfriend.requests",
                InputUtil.Type.KEYSYM,71,"category.mcfriend"));
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            while(key.wasPressed()) {
                if(client.player==null || client.world==null || client.currentScreen!=null || client.player.isSpectator()) continue;
                if(!ClientPlayNetworking.canSend(MineRequests.Request.TYPE)) {
                    client.player.sendMessage(Text.translatable("mcfriend.skills.server_required"),true);
                    continue;
                }
                client.setScreen(new RequestScreen(client));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(MineRequests.Snapshot.TYPE,(packet,context)->
                context.client().execute(()->{
                    if(context.client().currentScreen instanceof RequestScreen screen && screen.live() && !screen.crafting) {
                        screen.snapshot=packet;
                        screen.waiting=false;
                    }
                }));
        ClientPlayNetworking.registerGlobalReceiver(CraftRequests.Snapshot.TYPE,(packet,context)->
            context.client().execute(()->{
                if(context.client().currentScreen instanceof RequestScreen screen && screen.live()&&screen.crafting){
                    screen.craftSnapshot=packet;
                    screen.snapshot=new MineRequests.Snapshot(packet.status(),packet.item(),packet.got(),packet.count(),packet.near());
                    screen.waiting=false;
                }
            }));
    }
    private boolean live() {
        return client!=null && client.currentScreen==this && session.live(client.player,client.world,client.getNetworkHandler());
    }
    private static Text tr(String key,Object... args) {return Text.translatable("mcfriend.requests."+key,args);}
    @Override public boolean shouldPause(){return false;}
    @Override protected void init(){
        if(search!=null) previousSearch=search.getText();
        if(quantity!=null) previousQuantity=quantity.getText();
        w=Math.min(368,width-10);h=Math.min(252,height-10);
        left=(width-w)/2;top=(height-h)/2;
        search=new TextFieldWidget(textRenderer,left+12,top+54,w*56/100-19,18,tr("search"));
        search.setMaxLength(80);
        search.setText(previousSearch);
        search.setSuggestion(previousSearch.isEmpty()?tr("search").getString():null);
        search.setChangedListener(value->{page=0;filter(value);search.setSuggestion(value.isEmpty()?tr("search").getString():null);});
        addDrawableChild(search);
        quantity=new TextFieldWidget(textRenderer,centerRight()-23,quantityY(),46,17,tr("quantity_label"));
        quantity.setMaxLength(3);
        quantity.setTextPredicate(RequestQuantity::digits);
        quantity.setText(previousQuantity);
        addDrawableChild(quantity);
        filter(previousSearch);
        if(snapshot==null) send(MineRequests.QUERY);
    }
    private void filter(String value) {
        String q=value.trim().toLowerCase(Locale.ROOT);
        results=catalog.stream().filter(b->q.isEmpty() || b.getName().getString().toLowerCase(Locale.ROOT).contains(q)
                || Registries.ITEM.getId(b).toString().toLowerCase(Locale.ROOT).contains(q)).toList();
    }
    private void send(int action) {
        if(!live() || (crafting?!ClientPlayNetworking.canSend(CraftRequests.Request.TYPE):!ClientPlayNetworking.canSend(MineRequests.Request.TYPE))) return;
        if(action==MineRequests.QUERY ? ticks-lastQuery<20 : ticks-lastAction<10) return;
        String id=selected==null?"":crafting?Registries.ITEM.getId(selected).toString():Registries.BLOCK.getId(Block.getBlockFromItem(selected)).toString();
        int count=quantityValue();
        if(action==MineRequests.START && count<0) return;
        if(crafting)ClientPlayNetworking.send(new CraftRequests.Request(action,id,action==MineRequests.START?count:0));
        else ClientPlayNetworking.send(new MineRequests.Request(action,id,action==MineRequests.START?count:0));
        if(action==MineRequests.QUERY) lastQuery=ticks;
        else {lastAction=ticks;waiting=true;}
    }
    @Override public void tick(){
        super.tick();
        if(!live()){close();return;}
        ticks++;
        if(waiting && ticks-lastAction>=60) waiting=false;
        if(!waiting && ticks-lastQuery>=20) send(MineRequests.QUERY);
    }
    private int split(){return left+w*56/100;}
    private int centerRight(){return (split()+left+w-8)/2;}
    private int quantityY(){return top+h-120;}
    private int quickY(){return quantityY()+21;}
    private int quickWidth(){return Math.max(1,(left+w-13-(split()+6)-5*2)/6);}
    private int quickX(int index){return split()+6+index*(quickWidth()+2);}
    private int quantityValue(){return RequestQuantity.valid(quantity==null?previousQuantity:quantity.getText());}
    private boolean canAdjust(int step){
        int value=quantityValue();
        return value<0 || (step<0?value>RequestQuantity.MIN:value<RequestQuantity.MAX);
    }
    private void adjust(int step){
        if(canAdjust(step))quantity.setText(Integer.toString(RequestQuantity.adjust(quantity.getText(),step)));
    }
    private int rowH(){return Math.max(18,Math.min(24,(h-109)/ROWS));}
    private int pages(){return Math.max(1,(results.size()+ROWS-1)/ROWS);}
    private boolean hit(double x,double y,int a,int b,int ww,int hh){return x>=a&&x<a+ww&&y>=b&&y<b+hh;}
    private void label(DrawContext g,Text t,int x,int y,int max,int color,boolean center){
        var m=g.getMatrices();m.push();m.translate(x,y,0);
        float scale=Math.min(1f,Math.max(1,max)/(float)Math.max(1,textRenderer.getWidth(t)));
        m.scale(scale,scale,1);
        if(center)g.drawCenteredTextWithShadow(textRenderer,t,0,0,color);
        else g.drawTextWithShadow(textRenderer,t,0,0,color);
        m.pop();
    }
    private void button(DrawContext g,Text text,int x,int y,int ww,int hh,boolean enabled,int mx,int my){
        boolean hover=enabled&&hit(mx,my,x,y,ww,hh);
        g.fill(x,y,x+ww,y+hh,enabled?(hover?0xFF916A40:0xFF624A32):0xFF3B3531);
        g.drawBorder(x,y,ww,hh,enabled?0xFFC49A61:0xFF746A5E);
        if(hover)g.fill(x+2,y+hh-3,x+ww-2,y+hh-2,0x88FFE2B0);
        label(g,text,x+ww/2,y+(hh-8)/2,ww-5,enabled?GOLD:0xFFA9A098,true);
    }
    private boolean busy(){return snapshot!=null&&(snapshot.status()==MineRequests.WORKING||snapshot.status()==MineRequests.RETURNING||snapshot.status()==MineRequests.PAUSED);}
    private boolean ready(){return snapshot!=null&&snapshot.near()&&!busy()&&!waiting&&selected!=null&&quantityValue()>0&&ticks-lastAction>=10;}
    @Override public void render(DrawContext g,int mx,int my,float delta){
        if(!live()){close();return;}
        renderBackground(g,mx,my,delta);
        open=Math.min(1f,open+Math.max(.02f,delta*.075f));
        int right=left+w, bottom=top+h, middle=split();
        g.fill(left,top,right,bottom,DARK);g.fill(left+2,top+2,right-2,bottom-2,0xFF9E784D);
        g.fill(left+5,top+5,right-5,bottom-5,0xFF403126);
        g.fill(left+8,top+47,middle-3,bottom-9,0xFF222D30);
        g.fill(middle,top+47,right-8,bottom-9,0xFF49382A);
        g.drawBorder(left+7,top+46,w-14,h-54,0xFFAD8A5E);
        label(g,title,left+w/2,top+12,w-28,GOLD,true);
        button(g,tr("mine"),left+10,top+27,w/2-13,17,true,mx,my);
        g.fill(crafting?left+w/2+4:left+12,top+42,crafting?right-12:left+w/2-5,top+44,GOLD);
        button(g,tr("craft"),left+w/2+2,top+27,w/2-12,17,true,mx,my);
        int start=page*ROWS;
        int rh=rowH();
        for(int i=0;i<ROWS&&start+i<results.size();i++){
            Item b=results.get(start+i);int y=top+76+i*rh;
            boolean chosen=b==selected,hover=hit(mx,my,left+11,y,middle-left-18,rh-2);
            g.fill(left+11,y,middle-6,y+rh-2,chosen?0xFF66543B:hover?0xFF39494C:0xFF2D383B);
            g.drawBorder(left+11,y,middle-left-17,rh-2,chosen?0xFFDAB077:0xFF576266);
            g.drawItem(new ItemStack(b),left+14,y+Math.max(0,(rh-18)/2));
            label(g,b.getName(),left+35,y+(rh-8)/2,middle-left-45,chosen?GOLD:PAPER,false);
        }
        if(results.isEmpty())label(g,tr("empty"),(left+middle)/2,top+90,middle-left-18,PAPER,true);
        int footer=bottom-31;
        button(g,Text.literal("<"),left+12,footer,24,16,page>0,mx,my);
        label(g,tr("page",page+1,pages()),(left+middle)/2,footer+4,middle-left-65,PAPER,true);
        button(g,Text.literal(">"),middle-31,footer,24,16,page+1<pages(),mx,my);
        int cx=(middle+right-8)/2,rw=right-middle-17;
        int qy=quantityY();
        if(h>=230){
            label(g,crafting?Text.translatable("mcfriend.craft.catalog"):tr("catalog"),cx,top+54,rw,GOLD,true);
            if(selected!=null){
                var m=g.getMatrices();m.push();m.translate(cx,qy-59,0);
                float s=1.2f+.4f*open;m.scale(s,s,1);g.drawItem(new ItemStack(selected),-8,0);m.pop();
                label(g,selected.getName(),cx,qy-29,rw,GOLD,true);
                label(g,Text.literal(Registries.ITEM.getId(selected).toString()),cx,qy-19,rw,0xFFC8B6A0,true);
            } else label(g,tr("select"),cx,qy-32,rw,PAPER,true);
        } else if(selected!=null){
            int iy=Math.max(top+49,qy-34);
            g.drawItem(new ItemStack(selected),middle+7,iy);
            label(g,selected.getName(),middle+26,iy+4,rw-21,GOLD,false);
        } else label(g,tr("select"),cx,top+54,rw,PAPER,true);
        label(g,crafting?Text.translatable("mcfriend.craft.quantity_label"):tr("quantity_label"),cx,qy-9,rw,PAPER,true);
        button(g,Text.literal("-1"),cx-48,qy,21,17,canAdjust(-1),mx,my);
        button(g,Text.literal("+1"),cx+27,qy,21,17,canAdjust(1),mx,my);
        for(int i=0;i<QUICK_STEPS.length;i++){
            int step=QUICK_STEPS[i];
            button(g,Text.literal(step>0?"+"+step:Integer.toString(step)),quickX(i),quickY(),quickWidth(),17,canAdjust(step),mx,my);
        }
        if(quantityValue()<0) label(g,tr("quantity_range"),cx,qy+40,rw,0xFFFFA280,true);
        else if(snapshot==null || snapshot.count()==0) label(g,crafting?Text.translatable("mcfriend.craft.hint"):tr("drops"),cx,qy+40,rw,0xFFBEB09E,true);
        int sy=bottom-63;
        if(snapshot!=null && snapshot.count()>0 && h>=230){
            Item active=crafting?CraftOrder.resolve(snapshot.block()):ЗаказДобычи.resolve(snapshot.block())==null?Items.AIR:ЗаказДобычи.resolve(snapshot.block()).asItem();
            if(active!=Items.AIR) label(g,active.getName(),cx,sy-10,rw,GOLD,true);
        }
        Text status=snapshot==null?tr("wait"):switch(snapshot.status()){
            case MineRequests.ABSENT->tr("unavailable");
            case MineRequests.WORKING->tr("active",snapshot.got(),snapshot.count());
            case MineRequests.RETURNING->tr("returning",snapshot.got(),snapshot.count());
            case MineRequests.FINISHED->crafting?Text.translatable("mcfriend.craft.finished",snapshot.got(),snapshot.count()):tr("finished",snapshot.got(),snapshot.count());
            case MineRequests.PAUSED->tr("paused_pickaxe",snapshot.got(),snapshot.count());
            default->snapshot.near()?tr("none"):tr("near");
        };
        if(crafting&&craftSnapshot!=null&&snapshot.status()==MineRequests.WORKING){
            var current=CraftOrder.resolve(craftSnapshot.current());
            status=Text.translatable("mcfriend.craft.phase."+craftSnapshot.phase(),current.getName(),craftSnapshot.missing());
            if(h>=230)label(g,Text.translatable("mcfriend.craft.progress",snapshot.got(),snapshot.count()),cx,sy-20,rw,PAPER,true);
        }
        label(g,status,cx,sy,rw,PAPER,true);
        if(snapshot!=null&&snapshot.count()>0){
            int bx=middle+7,bw=right-middle-21;
            g.fill(bx,sy+11,bx+bw,sy+15,0xFF211A16);
            g.fill(bx,sy+11,bx+(int)(bw*Math.min(1f,snapshot.got()/(float)snapshot.count())),sy+15,0xFFD4A565);
        }
        button(g,busy()?tr("cancel"):crafting?Text.translatable("mcfriend.craft.submit"):tr("submit"),middle+6,bottom-31,right-middle-20,16,busy()? !waiting && (snapshot.status()==MineRequests.WORKING||snapshot.status()==MineRequests.PAUSED):ready(),mx,my);
        // Screen.render also renders the background (including the blur pass).
        // The custom ledger has already drawn it before its panels; draw only its widget here.
        search.render(g,mx,my,delta);
        quantity.render(g,mx,my,delta);
        for(int i=0;i<ROWS&&start+i<results.size();i++)if(hit(mx,my,left+11,top+76+i*rh,middle-left-18,rh-2)){
            Item b=results.get(start+i);
            g.drawTooltip(textRenderer,List.of(b.getName(),Text.literal(Registries.ITEM.getId(b).toString())),mx,my);
            break;
        }
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        if(button!=0||!live())return super.mouseClicked(x,y,button);
        int middle=split(),right=left+w,bottom=top+h;
        if(hit(x,y,left+10,top+27,w/2-13,17)){switchTab(false);return true;}
        if(hit(x,y,left+w/2+2,top+27,w/2-12,17)){switchTab(true);return true;}
        for(int i=0;i<ROWS&&page*ROWS+i<results.size();i++)if(hit(x,y,left+11,top+76+i*rowH(),middle-left-18,rowH()-2)){
            selected=results.get(page*ROWS+i);open=0;return true;
        }
        if(hit(x,y,left+12,bottom-31,24,16)){page=Math.max(0,page-1);return true;}
        if(hit(x,y,middle-31,bottom-31,24,16)){page=Math.min(pages()-1,page+1);return true;}
        int cx=centerRight(),qy=quantityY();
        if(hit(x,y,cx-48,qy,21,17)){adjust(hasShiftDown()?-16:-1);return true;}
        if(hit(x,y,cx+27,qy,21,17)){adjust(hasShiftDown()?16:1);return true;}
        for(int i=0;i<QUICK_STEPS.length;i++)if(hit(x,y,quickX(i),quickY(),quickWidth(),17)){
            adjust(QUICK_STEPS[i]);return true;
        }
        if(hit(x,y,middle+6,bottom-31,right-middle-20,16)){
            if(!waiting&&busy()&&(snapshot.status()==MineRequests.WORKING||snapshot.status()==MineRequests.PAUSED))send(MineRequests.CANCEL);
            else if(ready())send(MineRequests.START);
            return true;
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(hit(x,y,left+8,top+76,split()-left-10,ROWS*rowH()) && vertical!=0){
            page=Math.max(0,Math.min(pages()-1,page+(vertical<0?1:-1)));return true;
        }
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
}


