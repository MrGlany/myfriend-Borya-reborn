package net.donila.friend.okno;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mixin.SynchedEntityDataAccess;
import net.donila.friend.okno.МирВокругБори;
import net.donila.friend.okno.ОкноБориФигура;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;

public record ОкноБориСущества(List<Существо> кто) implements CustomPayload
{
    public static final CustomPayload.Id<ОкноБориСущества> TYPE = new CustomPayload.Id<>(McFriend.id("borya_window_beings"));
    public static final PacketCodec<RegistryByteBuf, ОкноБориСущества> CODEC = PacketCodec.ofStatic(ОкноБориСущества::записать, ОкноБориСущества::прочитать);
    public static final double ВОКРУГ = 30.0;
    public static final int НЕ_БОЛЬШЕ = 48;
    private static final int КОНЕЦ = 255;

    public static ОкноБориСущества из(BoryaEntity боря) {
        return snapshot(боря, select(боря));
    }

    private static boolean eligible(BoryaEntity who, Entity entity) {
        return entity != who && entity.getWorld() == who.getWorld() && !entity.isRemoved()
                && !entity.isSpectator() && entity.getType() != EntityType.MARKER
                && entity.getType() != EntityType.INTERACTION && entity.getType() != EntityType.AREA_EFFECT_CLOUD
                && visibleBody(who, entity);
    }

    private static boolean visibleBody(BoryaEntity who, Entity entity) {
        double height = entity.getHeight();
        // Feet alone can be embedded in stairs, ledges or stale masked terrain.
        double x = entity.getX(), y = entity.getY(), z = entity.getZ();
        return МирВокругБори.видноБоре(who, x, y + height * 0.1, z)
                || МирВокругБори.видноБоре(who, x, y + height * 0.5, z)
                || МирВокругБори.видноБоре(who, x, y + height * 0.9, z);
    }

    static ОкноБориСущества snapshot(BoryaEntity who, List<Entity> selected) {
        Box range = who.getBoundingBox().expand(ВОКРУГ);
        List<Существо> result = new ArrayList<>(selected.size());
        for (Entity entity : selected) {
            if (eligible(who, entity) && range.intersects(entity.getBoundingBox())) result.add(снять(entity));
        }
        return new ОкноБориСущества(result);
    }

    static List<Entity> select(BoryaEntity боря) {
        Box где = боря.getBoundingBox().expand(ВОКРУГ);
        List<Entity> рядом = боря.getWorld().getOtherEntities((Entity)боря, где, e -> eligible(боря, e));
        Comparator<Entity> order = Comparator.comparingInt((Entity e) -> e == боря.getAttacker() || e == боря.getTarget() ? 0 : e instanceof LivingEntity ? 1 : 2)
                .thenComparingDouble(боря::squaredDistanceTo).thenComparingInt(Entity::getId);
        java.util.PriorityQueue<Entity> nearest = new java.util.PriorityQueue<>(НЕ_БОЛЬШЕ, order.reversed());
        for (Entity entity : рядом) {
            if (nearest.size() < НЕ_БОЛЬШЕ) nearest.offer(entity);
            else if (order.compare(entity, nearest.peek()) < 0) {
                nearest.poll();
                nearest.offer(entity);
            }
        }
        List<Entity> selected = new ArrayList<>(nearest);
        selected.sort(order);
        return List.copyOf(selected);
    }

    static Существо снять(Entity e) {
        if (!(e instanceof LivingEntity)) {
            ArrayList<DataTracker.SerializedEntry<?>> числа = new ArrayList<>();
            for (DataTracker.Entry<?> ч : ((SynchedEntityDataAccess)e.getDataTracker()).mcfriend$все()) {
                if (ч == null) continue;
                числа.add(ч.toSerialized());
            }
            ArrayList<ItemStack> пусто = new ArrayList<ItemStack>(ОкноБориФигура.МЕСТА.size());
            for (int i = 0; i < ОкноБориФигура.МЕСТА.size(); ++i) {
                пусто.add(ItemStack.EMPTY);
            }
            return new Существо(e.getId(), Registries.ENTITY_TYPE.getId(e.getType()), e.getX(), e.getY(), e.getZ(), e.getYaw(), e.getPitch(), e.getYaw(), e.getYaw(), e.age, числа, пусто, 0.0f, true, 0, 0, null, ОкноБориСущества.особое(e));
        }
        LivingEntity живое = (LivingEntity)e;
        return ОкноБориСущества.снятьЖивое(живое);
    }

    static int особое(Entity e) {
        if (e instanceof FallingBlockEntity) {
            FallingBlockEntity падает = (FallingBlockEntity)e;
            return Block.getRawIdFromState((BlockState)падает.getBlockState());
        }
        if (e instanceof AbstractDecorationEntity) {
            AbstractDecorationEntity висит = (AbstractDecorationEntity)e;
            return висит.getHorizontalFacing().getId();
        }
        if (e instanceof ExperienceOrbEntity) {
            ExperienceOrbEntity шарик = (ExperienceOrbEntity)e;
            return шарик.getExperienceAmount();
        }
        return 0;
    }

    static Существо снятьЖивое(LivingEntity e) {
        GameProfile gameProfile;
        ArrayList<DataTracker.SerializedEntry<?>> числа = new ArrayList<>();
        for (DataTracker.Entry<?> ч : ((SynchedEntityDataAccess)e.getDataTracker()).mcfriend$все()) {
            if (ч == null) continue;
            числа.add(ч.toSerialized());
        }
        ArrayList<ItemStack> вещи = new ArrayList<ItemStack>(ОкноБориФигура.МЕСТА.size());
        for (EquipmentSlot место : ОкноБориФигура.МЕСТА) {
            вещи.add(e.getEquippedStack(место).copy());
        }
        int n = e.getId();
        Identifier identifier = Registries.ENTITY_TYPE.getId(e.getType());
        double d = e.getX();
        double d2 = e.getY();
        double d3 = e.getZ();
        float f = e.getYaw();
        float f2 = e.getPitch();
        float f3 = e.bodyYaw;
        float f4 = e.headYaw;
        int n2 = e.age;
        float f5 = e.handSwingProgress;
        boolean bl = e.preferredHand != Hand.OFF_HAND;
        int n3 = e.hurtTime;
        int n4 = e.deathTime;
        if (e instanceof PlayerEntity) {
            PlayerEntity игрок = (PlayerEntity)e;
            gameProfile = игрок.getGameProfile();
        } else {
            gameProfile = null;
        }
        return new Существо(n, identifier, d, d2, d3, f, f2, f3, f4, n2, числа, вещи, f5, bl, n3, n4, gameProfile, 0);
    }

    private static void записать(RegistryByteBuf buf, ОкноБориСущества с) {
        buf.writeVarInt(с.кто.size());
        for (Существо к : с.кто) {
            buf.writeVarInt(к.номер);
            buf.writeIdentifier(к.вид);
            buf.writeDouble(к.x);
            buf.writeDouble(к.y);
            buf.writeDouble(к.z);
            buf.writeFloat(к.поворот);
            buf.writeFloat(к.наклон);
            buf.writeFloat(к.тело);
            buf.writeFloat(к.голова);
            buf.writeVarInt(к.тик);
            for (DataTracker.SerializedEntry<?> ч : к.числа) {
                ч.write(buf);
            }
            buf.writeByte(255);
            for (ItemStack вещь : к.вещи) {
                ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, вещь);
            }
            buf.writeFloat(к.замах);
            buf.writeBoolean(к.правой);
            buf.writeVarInt(к.боль);
            buf.writeVarInt(к.смерть);
            buf.writeBoolean(к.профиль != null);
            if (к.профиль != null) {
                PacketCodecs.GAME_PROFILE.encode(buf, к.профиль);
            }
            buf.writeVarInt(к.особое);
        }
    }

    private static ОкноБориСущества прочитать(RegistryByteBuf buf) {
        int сколько = WindowPacketValidation.count(buf.readVarInt(), НЕ_БОЛЬШЕ, "entity count");
        ArrayList<Существо> кто = new ArrayList<Существо>(сколько);
        var entityIds = new java.util.HashSet<Integer>();
        for (int n = 0; n < сколько; ++n) {
            int номер = buf.readVarInt();
            WindowPacketValidation.unique(entityIds, номер);
            Identifier вид = buf.readIdentifier();
            double x = buf.readDouble();
            double y = buf.readDouble();
            double z = buf.readDouble();
            float поворот = buf.readFloat();
            float наклон = buf.readFloat();
            float тело = buf.readFloat();
            float голова = buf.readFloat();
            int тик = buf.readVarInt();
            WindowPacketValidation.position(x,y,z);
            WindowPacketValidation.angles(поворот,наклон,тело,голова);
            boolean[] seen = new boolean[255];
            ArrayList<DataTracker.SerializedEntry<?>> числа = new ArrayList<>();
            short номерЧисла = buf.readUnsignedByte();
            while (номерЧисла != 255) {
                WindowPacketValidation.tracked(seen, номерЧисла);
                числа.add(DataTracker.SerializedEntry.fromBuf((RegistryByteBuf)buf, (int)номерЧисла));
                номерЧисла = buf.readUnsignedByte();
            }
            ArrayList<ItemStack> вещи = new ArrayList<ItemStack>(ОкноБориФигура.МЕСТА.size());
            for (int i = 0; i < ОкноБориФигура.МЕСТА.size(); ++i) {
                вещи.add((ItemStack)ItemStack.OPTIONAL_PACKET_CODEC.decode(buf));
            }
            float замах = buf.readFloat();
            WindowPacketValidation.angles(замах);
            boolean правой = buf.readBoolean();
            int боль = buf.readVarInt();
            int смерть = buf.readVarInt();
            GameProfile профиль = buf.readBoolean() ? (GameProfile)PacketCodecs.GAME_PROFILE.decode(buf) : null;
            int особое = buf.readVarInt();
            кто.add(new Существо(номер, вид, x, y, z, поворот, наклон, тело, голова, тик, числа, вещи, замах, правой, боль, смерть, профиль, особое));
        }
        return new ОкноБориСущества(кто);
    }

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    public record Существо(int номер, Identifier вид, double x, double y, double z, float поворот, float наклон, float тело, float голова, int тик, List<DataTracker.SerializedEntry<?>> числа, List<ItemStack> вещи, float замах, boolean правой, int боль, int смерть, GameProfile профиль, int особое) {
    }
}

