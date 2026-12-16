package net.donila.friend.net;

import java.util.Comparator;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.task.CraftOrder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class CraftRequests {
    private CraftRequests(){}
    public record Request(int action,String item,int count) implements CustomPayload {
        public static final Id<Request> TYPE=new Id<>(McFriend.id("requests_craft"));
        public static final PacketCodec<PacketByteBuf,Request> CODEC=CustomPayload.codecOf(
            (p,b)->{b.writeVarInt(p.action);b.writeString(p.item,256);b.writeVarInt(p.count);},
            b->new Request(b.readVarInt(),b.readString(256),b.readVarInt()));
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }
    public record Snapshot(int status,String item,int got,int count,boolean near,String phase,String current,int missing) implements CustomPayload {
        public static final Id<Snapshot> TYPE=new Id<>(McFriend.id("requests_craft_snapshot"));
        public static final PacketCodec<PacketByteBuf,Snapshot> CODEC=CustomPayload.codecOf(
            (p,b)->{b.writeVarInt(p.status);b.writeString(p.item,256);b.writeVarInt(p.got);b.writeVarInt(p.count);
                b.writeBoolean(p.near);b.writeString(p.phase,32);b.writeString(p.current,256);b.writeVarInt(p.missing);},
            b->new Snapshot(b.readVarInt(),b.readString(256),b.readVarInt(),b.readVarInt(),b.readBoolean(),b.readString(32),b.readString(256),b.readVarInt()));
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }
    public static void register(){
        PayloadTypeRegistry.playC2S().register(Request.TYPE,Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Snapshot.TYPE,Snapshot.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(packet,ctx)->{
            var result=receive(ctx.player(),packet);
            if(result!=null&&ServerPlayNetworking.canSend(ctx.player(),Snapshot.TYPE))ServerPlayNetworking.send(ctx.player(),result);
        });
    }
    public static Snapshot receive(ServerPlayerEntity player,Request packet){
        if(packet==null||packet.action<0||packet.action>2||!RequestGuard.allow(player,
            packet.action==MineRequests.QUERY?RequestGuard.Action.CRAFT_QUERY:RequestGuard.Action.CRAFT))return null;
        BoryaEntity who=player.getServerWorld().getEntitiesByType(ModEntities.BORYA,b->BoryaAccess.owns(player,b))
            .stream().min(Comparator.comparingDouble(player::squaredDistanceTo)).orElse(null);
        if(who==null)return new Snapshot(MineRequests.ABSENT,"",0,0,false,"idle","",0);
        var order=who.craftOrder();
        boolean own=player.getUuid().equals(order.owner());
        boolean near=player.squaredDistanceTo(who)<=625;
        if(packet.action==MineRequests.CANCEL&&own&&near&&order.active()){
            order.cancel();
            var mine=who.заказДобычи();
            if(mine.craftSupply()&&player.getUuid().equals(mine.хозяин())){
                mine.finish();
                var trip=who.свояШахта().поход();
                if(mine.matchesTrip(trip))trip.бросил="заказ отменён";
            }
        }
        if(packet.action==MineRequests.START){
            var item=CraftOrder.resolve(packet.item);
            if(!near) say(player,"mcfriend.requests.near");
            else if(!player.canModifyBlocks()||item==Items.AIR||packet.count<1||packet.count>128)say(player,"mcfriend.requests.invalid");
            else if(order.active()||who.стройки().первый()!=null||who.заказДобычи().активен()
                ||who.заказДобычи().waitingForPickaxe()||who.свояШахта().поход()!=null||who.ordered())say(player,"mcfriend.requests.busy");
            else if(order.start(player.getUuid(),item,packet.count))
                say(player,"mcfriend.craft.accept",item.getName(),packet.count);
        }
        own=player.getUuid().equals(order.owner());
        return new Snapshot(!own?MineRequests.IDLE:order.active()?MineRequests.WORKING:order.done()==order.count()&&order.count()>0?MineRequests.FINISHED:MineRequests.IDLE,
            own?Registries.ITEM.getId(order.item()).toString():"",own?order.done():0,own?order.count():0,near,
            own&&who.заказДобычи().craftSupply()&&who.заказДобычи().waitingForPickaxe()?"pickaxe":own?order.phase():"idle",own?Registries.ITEM.getId(order.current()).toString():"",own?order.missing():0);
    }
    private static void say(ServerPlayerEntity player,String key,Object...args){player.sendMessage(Text.translatable(key,args),false);}
}
