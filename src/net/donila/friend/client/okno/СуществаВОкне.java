/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.okno;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntCollection;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.donila.friend.client.okno.ОкноБориScreen;
import net.donila.friend.mixin.FallingBlockAccess;
import net.donila.friend.mixin.HangingAccess;
import net.donila.friend.mixin.ItemAgeAccess;
import net.donila.friend.mixin.OrbAccess;
import net.donila.friend.mixin.SynchedEntityDataAccess;
import net.donila.friend.okno.ОкноБориСущества;
import net.donila.friend.okno.ОкноБориФигура;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

@Environment(value=EnvType.CLIENT)
public final class СуществаВОкне {
    private static final Int2ObjectOpenHashMap<Entity> КОПИИ = new Int2ObjectOpenHashMap<>();
    private static List<ОкноБориСущества.Существо> последние = List.of();
    private static final ArrayDeque<ОкноБориСущества> ЖДУТ = new ArrayDeque<>();

    private СуществаВОкне() {
    }

    static void принять(ОкноБориСущества пакет) {
        if (!(MinecraftClient.getInstance().currentScreen instanceof ОкноБориScreen)) return;
        ЖДУТ.add(пакет);
        while (ЖДУТ.size() > 3) {
            ЖДУТ.poll();
        }
    }

    static void тик() {
        ОкноБориСущества пакет = ЖДУТ.pollLast();
        ЖДУТ.clear();
        if (пакет != null) {
            СуществаВОкне.применитьПакет(пакет);
        }
    }

    private static void применитьПакет(ОкноБориСущества пакет) {
        MinecraftClient игра = MinecraftClient.getInstance();
        if (игра.world == null || !(игра.currentScreen instanceof ОкноБориScreen)) {
            return;
        }
        IntOpenHashSet есть = new IntOpenHashSet();
        for (ОкноБориСущества.Существо с : пакет.кто()) {
            boolean новая;
            есть.add(с.номер());
            Entity копия = (Entity)КОПИИ.get(с.номер());
            boolean bl = новая = копия == null || копия.getWorld() != игра.world || !Registries.ENTITY_TYPE.getId(копия.getType()).equals(с.вид());
            if (новая) {
                копия = СуществаВОкне.сделать(с, игра.world);
                if (копия == null) {
                    КОПИИ.remove(с.номер());
                    continue;
                }
                КОПИИ.put(с.номер(), копия);
            }
            try {
                СуществаВОкне.применить(копия, с, новая);
            } catch (RuntimeException fault) {
                КамераБори.renderFailure("snapshot:" + с.вид(), fault);
                КОПИИ.remove(с.номер());
            }
        }
        КОПИИ.keySet().retainAll((IntCollection)есть);
        последние = пакет.кто();
    }

    private static Entity сделать(ОкноБориСущества.Существо с, ClientWorld мир) {
        if (с.профиль() != null) {
            return new OtherClientPlayerEntity(мир, с.профиль());
        }
        EntityType вид = (EntityType)Registries.ENTITY_TYPE.get(с.вид());
        try {
            Entity копия = вид.create((World)мир);
            if (копия instanceof FallingBlockEntity) {
                ((FallingBlockAccess)копия).mcfriend$блок(Block.getStateFromRawId((int)с.особое()));
            } else if (копия instanceof AbstractDecorationEntity) {
                ((HangingAccess)копия).mcfriend$сторона(Direction.byId((int)с.особое()));
            } else if (копия instanceof ExperienceOrbEntity) {
                ((OrbAccess)копия).mcfriend$опыт(с.особое());
            }
            return копия;
        }
        catch (RuntimeException e) {
            КамераБори.renderFailure("create:" + с.вид(), e);
            return null;
        }
    }

    private static void применить(Entity копия, ОкноБориСущества.Существо с, boolean новая) {
        if (копия instanceof LivingEntity) {
            LivingEntity живое = (LivingEntity)копия;
            for (int i = 0; i < ОкноБориФигура.МЕСТА.size() && i < с.вещи().size(); ++i) {
                EquipmentSlot место = ОкноБориФигура.МЕСТА.get(i);
                ItemStack пришла = с.вещи().get(i);
                if (ItemStack.areEqual((ItemStack)живое.getEquippedStack(место), (ItemStack)пришла)) continue;
                живое.equipStack(место, пришла.copy());
            }
        }
        DataTracker.Entry<?>[] мои = ((SynchedEntityDataAccess)копия.getDataTracker()).mcfriend$все();
        ArrayList<DataTracker.SerializedEntry<?>> новые = new ArrayList<>();
        for (DataTracker.SerializedEntry<?> ч : с.числа()) {
            DataTracker.Entry<?> моё = ч.id() >= 0 && ч.id() < мои.length ? мои[ч.id()] : null;
            if (моё == null || моё.getData().dataType() != ч.handler() || СуществаВОкне.равны(моё.get(), ч.value())) continue;
            новые.add(ч);
        }
        if (!новые.isEmpty()) {
            копия.getDataTracker().writeUpdatedEntries(новые);
        }
        копия.prevX = новая ? с.x() : копия.getX();
        копия.prevY = новая ? с.y() : копия.getY();
        копия.prevZ = новая ? с.z() : копия.getZ();
        копия.prevYaw = новая ? с.поворот() : копия.getYaw();
        копия.prevPitch = новая ? с.наклон() : копия.getPitch();
        копия.setPosition(с.x(), с.y(), с.z());
        копия.setYaw(с.поворот());
        копия.setPitch(с.наклон());
        копия.age = с.тик();
        if (копия instanceof ItemEntity) {
            ItemEntity предмет = (ItemEntity)копия;
            ((ItemAgeAccess)предмет).mcfriend$возраст(с.тик());
        }
        if (копия instanceof LivingEntity) {
            LivingEntity живое = (LivingEntity)копия;
            живое.prevBodyYaw = новая ? с.тело() : живое.bodyYaw;
            живое.prevHeadYaw = новая ? с.голова() : живое.headYaw;
            живое.bodyYaw = с.тело();
            живое.headYaw = с.голова();
            живое.updateLimbs(false);
            живое.lastHandSwingProgress = новая ? с.замах() : живое.handSwingProgress;
            живое.handSwingProgress = с.замах();
            живое.preferredHand = с.правой() ? Hand.MAIN_HAND : Hand.OFF_HAND;
            живое.hurtTime = с.боль();
            живое.deathTime = с.смерть();
        }
    }

    private static boolean равны(Object было, Object пришло) {
        if (было instanceof ItemStack) {
            ItemStack а = (ItemStack)было;
            if (пришло instanceof ItemStack) {
                ItemStack б = (ItemStack)пришло;
                return ItemStack.areEqual((ItemStack)а, (ItemStack)б);
            }
        }
        return Objects.equals(было, пришло);
    }

    static List<Entity> кого() {
        MinecraftClient игра = MinecraftClient.getInstance();
        ArrayList<Entity> кого = new ArrayList<Entity>();
        if (игра.world == null) {
            return кого;
        }
        for (ОкноБориСущества.Существо с : последние) {
            // Render a consistent server snapshot, not an independently interpolated live entity.
            Entity copy = КОПИИ.get(с.номер());
            if (copy != null && copy.getWorld() == игра.world) кого.add(copy);
        }
        return кого;
    }

    static void очистить() {
        ЖДУТ.clear();
        ОкноБориScreen.забытьКуклу();
        КОПИИ.clear();
        последние = List.of();
    }
}

