/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import net.donila.friend.McFriend;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ОкноБориОткрыть() implements CustomPayload
{
    public static final CustomPayload.Id<ОкноБориОткрыть> TYPE = new CustomPayload.Id<>(McFriend.id("borya_window_open"));
    public static final PacketCodec<RegistryByteBuf, ОкноБориОткрыть> CODEC = PacketCodec.unit(new ОкноБориОткрыть());

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }
}

