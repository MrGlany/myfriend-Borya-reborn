package net.donila.friend.client.skills;

import java.util.Objects;
import net.donila.friend.build.Чертёж;
import net.donila.friend.build.СтройкаКоманда;
import net.donila.friend.client.ClientSession;
import net.donila.friend.client.ВерстакПризрак;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.block.FenceBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Util;

/** Detached client-only preview, never places a block or consumes an item. */
public final class BuildGhost {
    public record Draft(ClientSession session,int kind,BlockPos support) {}
    private record Pending(ClientSession session,int action,BlockPos support,long deadline) {}
    private static Draft draft;
    private static Pending pending;
    private BuildGhost(){}
    private static ClientSession session(MinecraftClient c){
        return new ClientSession(c.player,c.world,c.getNetworkHandler());
    }
    private static boolean live(ClientSession s,MinecraftClient c){
        return s.live(c.player,c.world,c.getNetworkHandler());
    }
    public static Draft draft(MinecraftClient c){
        if(draft!=null&&!live(draft.session(),c))draft=null;
        return draft;
    }
    public static boolean pending(){return pending!=null;}
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(СтройкаКоманда.Result.TYPE,(p,ctx)->{
            var c=ctx.client();
            var waiting=pending;
            if(waiting==null||!live(waiting.session(),c)||waiting.action()!=p.action()
                    ||!Objects.equals(waiting.support(),p.support()))return;
            pending=null;
            if(!p.accepted())return;
            if(p.action()>=СтройкаКоманда.PREVIEW&&p.action()<СтройкаКоманда.CLEAR){
                if(p.support()==null)return;
                draft=new Draft(waiting.session(),p.action()-СтройкаКоманда.PREVIEW,p.support());
                c.player.sendMessage(Text.translatable("mcfriend.ui.build_order.preview_active"),true);
            }else if(p.action()!=СтройкаКоманда.CANCEL)draft=null;
            if(c.currentScreen instanceof BuildOrderScreen)c.setScreen(null);
        });
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            draft(c);
            if(pending!=null&&!live(pending.session(),c))pending=null;
            if(pending!=null&&Util.getMeasuringTimeMs()>=pending.deadline()){
                pending=null;
                if(c.player!=null)c.player.sendMessage(Text.translatable("mcfriend.ui.build_order.preview_timeout"),true);
            }
        });
    }
    public static void send(MinecraftClient c,int action,BlockPos support){
        if(pending!=null||c.player==null||c.world==null||!ClientPlayNetworking.canSend(СтройкаКоманда.Request.TYPE))return;
        pending=new Pending(session(c),action,support,Util.getMeasuringTimeMs()+5000);
        ClientPlayNetworking.send(new СтройкаКоманда.Request(action,support));
    }
    private static Чертёж.Вид kind(int i){
        return switch(i){case 0->Чертёж.Вид.ФАРМА;case 1->Чертёж.Вид.ДОМ;default->Чертёж.Вид.ТОРГ;};
    }
    public static void render(WorldRenderContext ctx){
        var c=MinecraftClient.getInstance();
        var d=draft(c);
        if(d==null||ctx.world()!=c.world||ctx.consumers()==null||ctx.matrixStack()==null
                ||c.player.squaredDistanceTo(Vec3d.ofCenter(d.support()))>64*64)return;
        var origin=d.support().up();
        var elements=Чертёж.of(kind(d.kind())).элементы();
        var states=new java.util.HashMap<BlockPos,BlockState>();
        for(var e:elements)states.put(e.смещение(),e.состояние());
        for(var e:elements){
            BlockPos pos=origin.add(e.смещение());
            if(!c.world.isChunkLoaded(pos.getX()>>4,pos.getZ()>>4))continue;
            var actual=c.world.getBlockState(pos);
            boolean valid=!actual.hasBlockEntity()&&(actual.isReplaceable()||e.y()==0&&СтройкаКоманда.природное(actual));
            if(e.y()==0)valid&=c.world.getBlockState(pos.down()).isSideSolidFullSquare(c.world,pos.down(),Direction.UP);
            var state=e.состояние();
            if(state.isOf(Blocks.OAK_FENCE)){
                state=state.with(FenceBlock.NORTH,fence(states,e.смещение().north()))
                        .with(FenceBlock.SOUTH,fence(states,e.смещение().south()))
                        .with(FenceBlock.EAST,fence(states,e.смещение().east()))
                        .with(FenceBlock.WEST,fence(states,e.смещение().west()));
            }
            // Fluid rendering has a separate pipeline; a translucent blue block
            // marks the exact water source cell without modifying the client world.
            if(state.isOf(Blocks.WATER))state=Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState();
            ВерстакПризрак.renderBlock(ctx,pos,state,valid);
        }
    }
    private static boolean fence(java.util.Map<BlockPos,BlockState> states,BlockPos pos){
        var s=states.get(pos);
        return s!=null&&(s.isOf(Blocks.OAK_FENCE)||s.isOf(Blocks.OAK_FENCE_GATE));
    }
}
