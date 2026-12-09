/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ОкноШахты() implements CustomPayload
{
    public static final CustomPayload.Id<ОкноШахты> TYPE = new CustomPayload.Id<>(McFriend.id("mine_window_open"));
    public static final PacketCodec<PacketByteBuf, ОкноШахты> CODEC = CustomPayload.codecOf(ОкноШахты::write, ОкноШахты::read);

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    private void write(PacketByteBuf buf) {
    }

    private static ОкноШахты read(PacketByteBuf buf) {
        return new ОкноШахты();
    }
}

