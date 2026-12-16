/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.Objects;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.mixin.SynchedEntityDataAccess;
import net.donila.friend.okno.ОкноБориФигура;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class КуклаБори
extends BoryaEntity {
    private float плавает;
    private float плавалО;
    private boolean вВоде;
    private Direction кровать;
    private boolean приняла;

    public КуклаБори(World мир) {
        super((EntityType<? extends BoryaEntity>)ModEntities.BORYA, мир);
    }

    public void принять(ОкноБориФигура ф) {
        if (this.приняла && ф.тик() == this.age) { holdFrame(); return; }
        boolean adjacent = this.приняла && ф.тик() > this.age && ф.тик() - this.age <= 2;
        for (int i = 0; i < ОкноБориФигура.МЕСТА.size() && i < ф.вещи().size(); ++i) {
            EquipmentSlot место = ОкноБориФигура.МЕСТА.get(i);
            ItemStack пришла = ф.вещи().get(i);
            if (ItemStack.areEqual((ItemStack)this.getEquippedStack(место), (ItemStack)пришла)) continue;
            this.equipStack(место, пришла.copy());
        }
        DataTracker.Entry<?>[] мои = ((SynchedEntityDataAccess)this.getDataTracker()).mcfriend$все();
        ArrayList<DataTracker.SerializedEntry<?>> новые = new ArrayList<>();
        for (DataTracker.SerializedEntry<?> ч : ф.числа()) {
            DataTracker.Entry<?> моё = ч.id() >= 0 && ч.id() < мои.length ? мои[ч.id()] : null;
            if (моё == null || моё.getData().dataType() != ч.handler() || КуклаБори.равны(моё.get(), ч.value())) continue;
            новые.add(ч);
        }
        if (!новые.isEmpty()) {
            this.getDataTracker().writeUpdatedEntries(новые);
        }
        if (this.приняла) {
            this.prevX = this.getX();
            this.prevY = this.getY();
            this.prevZ = this.getZ();
        } else {
            this.prevX = ф.x();
            this.prevY = ф.y();
            this.prevZ = ф.z();
        }
        this.setPosition(ф.x(), ф.y(), ф.z());
        this.prevYaw = this.приняла ? this.getYaw() : ф.поворот();
        this.prevPitch = this.приняла ? this.getPitch() : ф.наклон();
        this.prevBodyYaw = this.приняла ? this.bodyYaw : ф.тело();
        this.prevHeadYaw = this.приняла ? this.headYaw : ф.голова();
        this.setYaw(ф.поворот());
        this.setPitch(ф.наклон());
        this.bodyYaw = ф.тело();
        this.headYaw = ф.голова();
        this.updateLimbs(false);
        if (this.приняла && ф.боль() > this.hurtTime) {
            this.limbAnimator.setSpeed(1.5f);
        }
        this.lastHandSwingProgress = adjacent ? this.handSwingProgress : ф.замах();
        this.handSwingProgress = ф.замах();
        this.preferredHand = ф.правой() ? Hand.MAIN_HAND : Hand.OFF_HAND;
        this.hurtTime = ф.боль();
        this.deathTime = ф.смерть();
        this.плавалО = this.приняла ? this.плавает : ф.плавает();
        this.плавает = ф.плавает();
        this.вВоде = ф.вВоде();
        this.itemUseTimeLeft = ф.тянет();
        // The detached render entity is not ticked like a real mob. Refresh the
        // active item after applying both equipment and tracked hand-use flags.
        this.activeItemStack = this.isUsingItem() ? this.getEquippedStack(getSlotForHand(this.getActiveHand())) : ItemStack.EMPTY;
        this.кровать = ф.кровать() >= 0 ? Direction.fromHorizontal((int)ф.кровать()) : null;
        this.age = ф.тик();
        this.приняла = true;
        if (this.getWorld().isClient) {
            this.eyes().tick();
        }
    }

    /** No new packet: hold the received pose instead of replaying the previous
     * interpolation segment on every client tick while the server is late. */
    public void holdFrame() {
        this.prevX = this.getX();
        this.prevY = this.getY();
        this.prevZ = this.getZ();
        this.prevYaw = this.getYaw();
        this.prevPitch = this.getPitch();
        this.prevBodyYaw = this.bodyYaw;
        this.prevHeadYaw = this.headYaw;
        this.lastHandSwingProgress = this.handSwingProgress;
        this.плавалО = this.плавает;
        this.updateLimbs(false);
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

    public float getLeaningPitch(float tickDelta) {
        return MathHelper.lerp((float)tickDelta, (float)this.плавалО, (float)this.плавает);
    }

    public boolean isTouchingWater() {
        return this.вВоде;
    }

    @Override
    public Direction getSleepingDirection() {
        return this.кровать;
    }
}

