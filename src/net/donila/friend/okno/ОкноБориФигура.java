/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mixin.SynchedEntityDataAccess;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;

public record ОкноБориФигура(int боря, double x, double y, double z, int тик, List<DataTracker.SerializedEntry<?>> числа, List<ItemStack> вещи, float замах, boolean правой, int боль, int смерть, float плавает, boolean вВоде, int тянет, int кровать, float поворот, float наклон, float тело, float голова) implements CustomPayload
{
    public static final CustomPayload.Id<ОкноБориФигура> TYPE = new CustomPayload.Id<>(McFriend.id("borya_window_figure"));
    public static final PacketCodec<RegistryByteBuf, ОкноБориФигура> CODEC = PacketCodec.ofStatic(ОкноБориФигура::записать, ОкноБориФигура::прочитать);
    public static final List<EquipmentSlot> МЕСТА = List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);
    private static final int КОНЕЦ = 255;

    public static ОкноБориФигура из(BoryaEntity б) {
        ArrayList<DataTracker.SerializedEntry<?>> числа = new ArrayList<>();
        for (DataTracker.Entry<?> ч : ((SynchedEntityDataAccess)б.getDataTracker()).mcfriend$все()) {
            if (ч == null) continue;
            числа.add(ч.toSerialized());
        }
        ArrayList<ItemStack> вещи = new ArrayList<ItemStack>(МЕСТА.size());
        for (EquipmentSlot место : МЕСТА) {
            вещи.add(б.getEquippedStack(место).copy());
        }
        Direction кровать = б.getSleepingDirection();
        return new ОкноБориФигура(б.getId(), б.getX(), б.getY(), б.getZ(), б.age, числа, вещи, б.handSwingProgress, б.preferredHand != Hand.OFF_HAND, б.hurtTime, б.deathTime, б.getLeaningPitch(1.0f), б.isTouchingWater(), б.getItemUseTimeLeft(), кровать == null ? -1 : кровать.getHorizontal(), б.getYaw(), б.getPitch(), б.bodyYaw, б.headYaw);
    }

    private static void записать(RegistryByteBuf buf, ОкноБориФигура ф) {
        buf.writeVarInt(ф.боря);
        buf.writeDouble(ф.x);
        buf.writeDouble(ф.y);
        buf.writeDouble(ф.z);
        buf.writeVarInt(ф.тик);
        for (DataTracker.SerializedEntry<?> ч : ф.числа) {
            ч.write(buf);
        }
        buf.writeByte(255);
        for (ItemStack вещь : ф.вещи) {
            ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, вещь);
        }
        buf.writeFloat(ф.замах);
        buf.writeBoolean(ф.правой);
        buf.writeVarInt(ф.боль);
        buf.writeVarInt(ф.смерть);
        buf.writeFloat(ф.плавает);
        buf.writeBoolean(ф.вВоде);
        buf.writeVarInt(ф.тянет);
        buf.writeByte(ф.кровать + 1);
        buf.writeFloat(ф.поворот);
        buf.writeFloat(ф.наклон);
        buf.writeFloat(ф.тело);
        buf.writeFloat(ф.голова);
    }

    private static ОкноБориФигура прочитать(RegistryByteBuf buf) {
        int боря = buf.readVarInt();
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        int тик = buf.readVarInt();
        WindowPacketValidation.position(x,y,z);
        boolean[] seen = new boolean[255];
        ArrayList<DataTracker.SerializedEntry<?>> числа = new ArrayList<>();
        short номер = buf.readUnsignedByte();
        while (номер != 255) {
            WindowPacketValidation.tracked(seen, номер);
            числа.add(DataTracker.SerializedEntry.fromBuf((RegistryByteBuf)buf, (int)номер));
            номер = buf.readUnsignedByte();
        }
        ArrayList<ItemStack> вещи = new ArrayList<ItemStack>(МЕСТА.size());
        for (int i = 0; i < МЕСТА.size(); ++i) {
            вещи.add((ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf));
        }
        float замах = buf.readFloat();
        boolean правой = buf.readBoolean();
        int боль = buf.readVarInt();
        int смерть = buf.readVarInt();
        float плавает = buf.readFloat();
        boolean вВоде = buf.readBoolean();
        int тянет = buf.readVarInt();
        int кровать = buf.readByte() - 1;
        float поворот = buf.readFloat();
        float наклон = buf.readFloat();
        float тело = buf.readFloat();
        float голова = buf.readFloat();
        WindowPacketValidation.angles(замах, плавает, поворот, наклон, тело, голова);
        return new ОкноБориФигура(боря, x, y, z, тик, числа, вещи, замах, правой, боль, смерть, плавает, вВоде, тянет, кровать, поворот, наклон, тело, голова);
    }

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }
}

