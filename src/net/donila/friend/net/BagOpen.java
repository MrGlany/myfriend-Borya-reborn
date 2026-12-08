package net.donila.friend.net;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaBag;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;

/** Dedicated configurable inventory key; never trusts the client for ownership or reach. */
public record BagOpen(int entityId) implements CustomPayload {
    public static final Id<BagOpen> TYPE = new Id<>(McFriend.id("bag_open"));
    public static final PacketCodec<PacketByteBuf, BagOpen> CODEC =
            CustomPayload.codecOf((packet, buf) -> buf.writeVarInt(packet.entityId()), buf -> new BagOpen(buf.readVarInt()));

    @Override public Id<? extends CustomPayload> getId() { return TYPE; }

    public static void receive(BagOpen request, ServerPlayerEntity player) {
        if (!RequestGuard.allow(player, RequestGuard.Action.BAG_OPEN)) return;
        if (!(player.getServerWorld().getEntityById(request.entityId()) instanceof BoryaEntity borya)
                || !BoryaAccess.near(player, borya) || !player.canSee(borya)
                || player.squaredDistanceTo(borya) > 36) return;
        BoryaBag.открыть(player, borya);
    }
}
