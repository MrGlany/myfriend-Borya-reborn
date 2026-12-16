package net.donila.friend.net;

import java.util.Comparator;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.task.ЗаказДобычи;
import net.donila.friend.task.СвояШахта;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.wheel.Wheel;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/** Server-owned request UI. The existing autonomous expedition owns all world actions. */
public final class MineRequests {
    private MineRequests() {}
    public static final int QUERY=0, START=1, CANCEL=2;
    public static final int ABSENT=0, IDLE=1, WORKING=2, RETURNING=3, FINISHED=4, PAUSED=5;
    private static final TagKey<Block> ORES=TagKey.of(RegistryKeys.BLOCK,Identifier.of("c","ores"));
    private static final TagKey<Block> STONES=TagKey.of(RegistryKeys.BLOCK,Identifier.of("c","stones"));

    public static boolean isOre(Block block) {
        var state=block.getDefaultState();
        String path=Registries.BLOCK.getId(block).getPath();
        return ПодЗемлёй.руда(state)!=null || state.isIn(ORES) || (state.isIn(BlockTags.PICKAXE_MINEABLE) && (path.endsWith("_ore") || path.startsWith("ore_")))
                || block==Blocks.ANCIENT_DEBRIS;
    }
    public static boolean catalog(Block block) {
        if (block==null || block.asItem()==Items.AIR || ЗаказДобычи.resolve(Registries.BLOCK.getId(block).toString())==null) return false;
        var state=block.getDefaultState();
        if(block==Blocks.ANCIENT_DEBRIS || block==Blocks.NETHER_QUARTZ_ORE || block==Blocks.NETHER_GOLD_ORE
                || state.isIn(BlockTags.BASE_STONE_NETHER)) return false;
        return isOre(block) || state.isIn(BlockTags.BASE_STONE_OVERWORLD)
                || state.isIn(STONES) || block==Blocks.CALCITE || block==Blocks.TUFF
                || block==Blocks.COBBLESTONE || block==Blocks.COBBLED_DEEPSLATE;
    }

    public record Request(int action,String block,int count) implements CustomPayload {
        public static final Id<Request> TYPE=new Id<>(McFriend.id("requests_mine"));
        public static final PacketCodec<PacketByteBuf,Request> CODEC=CustomPayload.codecOf(
                (p,b)->{b.writeVarInt(p.action);b.writeString(p.block,256);b.writeVarInt(p.count);},
                b->new Request(b.readVarInt(),b.readString(256),b.readVarInt()));
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }
    public record Snapshot(int status,String block,int got,int count,boolean near) implements CustomPayload {
        public static final Id<Snapshot> TYPE=new Id<>(McFriend.id("requests_snapshot"));
        public static final PacketCodec<PacketByteBuf,Snapshot> CODEC=CustomPayload.codecOf(
                (p,b)->{b.writeVarInt(p.status);b.writeString(p.block,256);b.writeVarInt(p.got);b.writeVarInt(p.count);b.writeBoolean(p.near);},
                b->new Snapshot(b.readVarInt(),b.readString(256),b.readVarInt(),b.readVarInt(),b.readBoolean()));
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }
    public static void register() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE,Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Snapshot.TYPE,Snapshot.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(packet,context)->{
            ServerPlayerEntity player=context.player();
            Snapshot result=receive(player,packet);
            if (result!=null && ServerPlayNetworking.canSend(player,Snapshot.TYPE)) ServerPlayNetworking.send(player,result);
        });
    }
    public static Snapshot receive(ServerPlayerEntity player,Request packet) {
        if (packet==null || packet.action<QUERY || packet.action>CANCEL || !RequestGuard.allow(player,
                packet.action==QUERY?RequestGuard.Action.REQUESTS_QUERY:RequestGuard.Action.REQUESTS)) return null;
        return handle(player,packet);
    }
    private static BoryaEntity own(ServerPlayerEntity player) {
        return player.getServerWorld().getEntitiesByType(ModEntities.BORYA,b->BoryaAccess.owns(player,b))
                .stream().min(Comparator.comparingDouble(b->player.squaredDistanceTo(b))).orElse(null);
    }
    private static Snapshot snapshot(ServerPlayerEntity player,BoryaEntity who) {
        if(who==null) return new Snapshot(ABSENT,"",0,0,false);
        var order=who.заказДобычи();
        var trip=who.свояШахта().поход();
        boolean own=player.getUuid().equals(order.хозяин());
        int status=!own?IDLE:order.matchesTrip(trip) && (trip.шаг==СвояШахта.Шаг.НАВЕРХ || trip.шаг==СвояШахта.Шаг.ОТДАТЬ || !order.активен())?RETURNING:order.waitingForPickaxe()?PAUSED:order.активен()?WORKING:order.надо()>0?FINISHED:IDLE;
        return new Snapshot(status,own?order.блок():"",own?order.добыто():0,own?order.надо():0,player.squaredDistanceTo(who)<=625);
    }
    private static void say(ServerPlayerEntity player,String key,Object... args) {
        player.sendMessage(Text.translatable(key,args),false);
    }
    private static Snapshot handle(ServerPlayerEntity player,Request packet) {
        BoryaEntity who=own(player);
        if(packet.action==QUERY || who==null) return snapshot(player,who);
        var order=who.заказДобычи();
        var trip=who.свояШахта().поход();
        if(packet.action==CANCEL) {
            if(player.getUuid().equals(order.хозяин()) && (order.активен() || order.waitingForPickaxe())) {
                order.finish();
                if(order.matchesTrip(trip)) trip.бросил="заказ отменён";
                net.donila.friend.talk.MineRequestSpeech.cancel(who, player);
            }
            return snapshot(player,who);
        }
        if(packet.action!=START) return snapshot(player,who);
        if(player.squaredDistanceTo(who)>625) {say(player,"mcfriend.requests.near");return snapshot(player,who);}
        if(!player.getWorld().getRegistryKey().equals(World.OVERWORLD)) {say(player,"mcfriend.requests.dimension");return snapshot(player,who);}
        Block block=ЗаказДобычи.resolve(packet.block);
        if(!player.canModifyBlocks() || !catalog(block) || packet.count<1 || packet.count>128) {
            say(player,"mcfriend.requests.invalid");return snapshot(player,who);
        }
        if(who.craftOrder().active() || order.активен() || order.waitingForPickaxe() || trip!=null || who.стройки().первый()!=null || who.ordered()) {
            say(player,"mcfriend.requests.busy");return snapshot(player,who);
        }
        WorldSkills.под(player.getUuid());
        try {
            String blocker=Wheel.вШахтуНельзя(who);
            if(!blocker.isEmpty()) {say(player,blocker);return snapshot(player,who);}
            Wheel.вШахтуПойти(who,player.getUuid(),player.getWorld().getTime());
            order.начать(player.getUuid(),Registries.BLOCK.getId(block).toString(),packet.count);
            order.bindExpedition(who.свояШахта().поход().начат);
            net.donila.friend.talk.MineRequestSpeech.accept(who, player, block, packet.count);
        } finally {WorldSkills.назад();}
        return snapshot(player,who);
    }
}

