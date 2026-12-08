package net.donila.friend.net;

import net.minecraft.network.PacketByteBuf;

/** Bounds variable-size diagnostic payloads before allocating arrays or lists. */
public final class PacketBounds {
    public static final int MAX_POSITIONS = 262144;

    private PacketBounds() {}

    public static int count(PacketByteBuf buf, int max, int minBytes, String field) {
        int count = buf.readVarInt();
        if (count < 0 || count > max || count > buf.readableBytes() / minBytes) {
            throw new IllegalArgumentException("Invalid packet " + field + " count: " + count);
        }
        return count;
    }

    public static long[] positions(PacketByteBuf buf, String field) {
        int size = count(buf, MAX_POSITIONS, Long.BYTES, field);
        long[] result = new long[size];
        for (int i = 0; i < size; i++) result[i] = buf.readLong();
        return result;
    }

    public static float finite(PacketByteBuf buf, String field) {
        float value = buf.readFloat();
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Invalid packet " + field);
        return value;
    }
}
