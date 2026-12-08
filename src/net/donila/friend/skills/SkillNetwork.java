package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.net.RequestGuard;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;

/** Server-owned skill profile and purchase protocol. Only the authenticated player's profile is exposed. */
public final class SkillNetwork {
    public static final int QUERY=0, BUY=1, MINE_OPEN=2, MINE_RETURN=3;
    private SkillNetwork() {}

    public record Request(int action,int sequence,String branch,String node) implements CustomPayload {
        public static final Id<Request> TYPE=new Id<>(McFriend.id("skill_request"));
        public static final PacketCodec<PacketByteBuf,Request> CODEC=CustomPayload.codecOf(
                (p,b)->{b.writeVarInt(p.action);b.writeVarInt(p.sequence);b.writeString(p.branch,32);b.writeString(p.node,64);},
                b->new Request(b.readVarInt(),b.readVarInt(),b.readString(32),b.readString(64)));
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }

    public record Snapshot(int sequence,boolean purchased,NbtCompound profile) implements CustomPayload {
        public static final Id<Snapshot> TYPE=new Id<>(McFriend.id("skill_snapshot"));
        public static final PacketCodec<PacketByteBuf,Snapshot> CODEC=CustomPayload.codecOf(
                (p,b)->{b.writeVarInt(p.sequence);b.writeBoolean(p.purchased);b.writeNbt(p.profile);},
                b->{
                    int seq=b.readVarInt();
                    boolean purchased=b.readBoolean();
                    NbtCompound nbt=b.readNbt();
                    if(nbt==null) throw new IllegalArgumentException("Empty skill profile");
                    return new Snapshot(seq,purchased,nbt);
                });
        @Override public Id<? extends CustomPayload> getId(){return TYPE;}
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(Request.TYPE,Request.CODEC);
        PayloadTypeRegistry.playS2C().register(Snapshot.TYPE,Snapshot.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.TYPE,(packet,context)->receive(context.player(),packet));
    }

    static Snapshot handle(ServerPlayerEntity player,Request packet) {
        RequestGuard.Action guard=switch(packet.action) {
            case QUERY -> RequestGuard.Action.SKILL_QUERY;
            case BUY -> RequestGuard.Action.SKILL_BUY;
            case MINE_OPEN -> RequestGuard.Action.SKILL_MINE_OPEN;
            case MINE_RETURN -> RequestGuard.Action.SKILL_MINE_RETURN;
            default -> null;
        };
        if(guard==null || !RequestGuard.allow(player,guard)) return null;
        if(packet.action==BUY && packet.sequence<=0) return null;
        WorldSkills.под(player.getUuid());
        try {
            boolean bought=false;
            switch(packet.action) {
                case BUY -> bought=SkillPurchaseRules.purchase(packet.branch,packet.node);
                case MINE_OPEN -> MineProgress.окноШахтыОткрылось();
                case MINE_RETURN -> MineProgress.вИгре();
                default -> {}
            }
            return new Snapshot(packet.action==BUY?packet.sequence:0,bought,WorldSkills.selectedSnapshot());
        } finally { WorldSkills.назад(); }
    }

    private static void receive(ServerPlayerEntity player,Request packet) {
        if(!ServerPlayNetworking.canSend(player,Snapshot.TYPE)) return;
        Snapshot response=handle(player,packet);
        if(response!=null) ServerPlayNetworking.send(player,response);
    }
}
