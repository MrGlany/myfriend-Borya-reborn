/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Meter;
import net.donila.friend.okno.ДелоСтрокой;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record ОкноБориСостояние(int боря, int x, int y, int z, float здоровье, float здоровьеИз, float сытость, float сытостьИз, float силы, float силыИз, String дело, ItemStack значок, int значокОсобый, ItemStack вРуке, ItemStack вЛевой, float солнце, float дождь, float гроза, float блоки, int вещи) implements CustomPayload
{
    public static final CustomPayload.Id<ОкноБориСостояние> TYPE = new CustomPayload.Id<>(McFriend.id("borya_window_state"));
    public static final PacketCodec<RegistryByteBuf, ОкноБориСостояние> CODEC = PacketCodec.ofStatic(ОкноБориСостояние::записать, ОкноБориСостояние::прочитать);

    public static ОкноБориСостояние из(BoryaEntity б) {
        Meter сыт = б.meters().get("сытость");
        Meter сил = б.meters().get("энергия");
        ДелоСтрокой.Дело дело = ДелоСтрокой.из(б);
        return new ОкноБориСостояние(б.getId(), б.getBlockX(), б.getBlockY(), б.getBlockZ(), б.getHealth(), б.getMaxHealth(), сыт == null ? 0.0f : (float)сыт.value(), сыт == null ? 0.0f : (float)сыт.max(), сил == null ? 0.0f : (float)сил.value(), сил == null ? 0.0f : (float)сил.max(), дело.строка(), дело.значок(), дело.особый(), б.getMainHandStack().copy(), б.getOffHandStack().copy(), б.getWorld().getDimension().getSkyAngle(б.getWorld().getTimeOfDay()), б.getWorld().getRainGradient(1.0f), б.getWorld().getThunderGradient(1.0f), б.запасБлоков().доляВОкне(б), б.запасДерева().вещиВОкне() | б.запасЖелеза().вОкне());
    }

    private static void записать(RegistryByteBuf buf, ОкноБориСостояние с) {
        buf.writeVarInt(с.боря);
        buf.writeVarInt(с.x);
        buf.writeVarInt(с.y);
        buf.writeVarInt(с.z);
        buf.writeFloat(с.здоровье);
        buf.writeFloat(с.здоровьеИз);
        buf.writeFloat(с.сытость);
        buf.writeFloat(с.сытостьИз);
        buf.writeFloat(с.силы);
        buf.writeFloat(с.силыИз);
        buf.writeString(с.дело);
        ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.значок);
        buf.writeByte(с.значокОсобый);
        ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.вРуке);
        ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, с.вЛевой);
        buf.writeFloat(с.солнце);
        buf.writeFloat(с.дождь);
        buf.writeFloat(с.гроза);
        buf.writeFloat(с.блоки);
        buf.writeVarInt(с.вещи);
    }

    private static ОкноБориСостояние прочитать(RegistryByteBuf buf) {
        var state = new ОкноБориСостояние(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                buf.readString(1024), ItemStack.OPTIONAL_PACKET_CODEC.decode(buf), buf.readByte(),
                ItemStack.OPTIONAL_PACKET_CODEC.decode(buf), ItemStack.OPTIONAL_PACKET_CODEC.decode(buf),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readVarInt());
        WindowPacketValidation.position(state.x(), state.y(), state.z());
        WindowPacketValidation.angles(state.здоровье(), state.здоровьеИз(), state.сытость(), state.сытостьИз(),
                state.силы(), state.силыИз(), state.солнце(), state.дождь(), state.гроза(), state.блоки());
        return state;
    }

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }
}

