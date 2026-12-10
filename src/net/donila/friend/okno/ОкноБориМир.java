/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ОкноБориМир(int боря, List<Кусок> куски, long[] убрать) implements CustomPayload
{
    public static final CustomPayload.Id<ОкноБориМир> TYPE = new CustomPayload.Id<>(McFriend.id("borya_window_world"));
    public static final PacketCodec<RegistryByteBuf, ОкноБориМир> CODEC = PacketCodec.ofStatic(ОкноБориМир::записать, ОкноБориМир::прочитать);

    private static void записать(RegistryByteBuf buf, ОкноБориМир м) {
        buf.writeVarInt(м.боря);
        buf.writeVarInt(м.куски.size());
        for (Кусок к : м.куски) {
            buf.writeLong(к.где);
            buf.writeByteArray(к.блоки);
            buf.writeByteArray(к.небо);
            buf.writeByteArray(к.свет);
        }
        buf.writeVarInt(м.убрать.length);
        for (long где : м.убрать) {
            buf.writeLong(где);
        }
    }

    private static ОкноБориМир прочитать(RegistryByteBuf buf) {
        int боря = buf.readVarInt();
        int сколько = buf.readVarInt();
        if (сколько < 0 || сколько > 75) throw new IllegalArgumentException("Invalid window section count");
        ArrayList<Кусок> куски = new ArrayList<>(сколько);
        int bytes = 0;
        var seen = new java.util.HashSet<Long>();
        for (int i = 0; i < сколько; ++i) {
            long where = buf.readLong();
            if (!seen.add(where)) throw new IllegalArgumentException("Duplicate window section");
            byte[] blocks = buf.readByteArray(700000);
            byte[] sky = buf.readByteArray(2048);
            byte[] light = buf.readByteArray(2048);
            WindowPacketValidation.light(sky);
            WindowPacketValidation.light(light);
            bytes += blocks.length + sky.length + light.length;
            if (bytes > 1_000_000) throw new IllegalArgumentException("Window payload exceeds total budget");
            куски.add(new Кусок(where, blocks, sky, light));
        }
        int removed = buf.readVarInt();
        if (removed < 0 || removed > 75) throw new IllegalArgumentException("Invalid removed section count");
        long[] убрать = new long[removed];
        for (int i = 0; i < убрать.length; ++i) {
            убрать[i] = buf.readLong();
            if (!seen.add(убрать[i])) throw new IllegalArgumentException("Duplicate/overlapping window section removal");
        }
        return new ОкноБориМир(боря, куски, убрать);
    }

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    public record Кусок(long где, byte[] блоки, byte[] небо, byte[] свет) {
    }
}

