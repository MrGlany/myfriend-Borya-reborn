/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.wheel;

import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record WheelPick(String id, long кровать) implements CustomPayload
{
    public static final CustomPayload.Id<WheelPick> TYPE = new CustomPayload.Id(McFriend.id("wheel_pick"));
    public static final PacketCodec<PacketByteBuf, WheelPick> CODEC = CustomPayload.codecOf(WheelPick::write, WheelPick::read);

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    private void write(PacketByteBuf buf) {
        buf.writeString(this.id);
        buf.writeLong(this.кровать);
    }

    private static WheelPick read(PacketByteBuf buf) {
        return new WheelPick(buf.readString(64), buf.readLong());
    }
}

