/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.drop;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class Toss {
    public static final float SPEED = 0.3f;
    public static final float LIFT = 0.1f;
    public static final int DELAY = 40;
    static final double ДАЛЬ_НА_СКОРОСТЬ = 11.1;
    static final int ПОД_НОГИ_ЖДАТЬ = 10;
    static final float ПОД_НОГИ_ДАЛЬШЕ = 0.5f;
    static final double ВВЕРХ_ВПЛОТНУЮ = 1.2;
    static final double ВВЕРХ_НЕ_РЕЗЧЕ = 1.0;
    static final double ВВЕРХ_ВБОК_НЕ_РЕЗЧЕ = 0.6;

    private Toss() {
    }

    public static ItemEntity toss(LivingEntity who, ItemStack what, Vec3d where) {
        return Toss.бросить(who, what, where, 0.3f, 40);
    }

    public static ItemEntity подНоги(LivingEntity who, ItemStack what, Vec3d where) {
        double даль = Math.hypot(where.x - who.getX(), where.z - who.getZ());
        return Toss.бросить(who, what, where, (float)Math.min(0.5, даль / 11.1), 10);
    }

    public static ItemEntity вверх(LivingEntity who, ItemStack what, Vec3d where) {
        if (what == null || what.isEmpty()) {
            return null;
        }
        Vec3d рука = new Vec3d(who.getX(), who.getEyeY() - 0.3, who.getZ());
        Vec3d дуга = Toss.дугаВверх(who, рука, where);
        if (дуга == null) {
            return null;
        }
        ItemEntity thrown = new ItemEntity(who.getWorld(), рука.x, рука.y, рука.z, what.copy());
        thrown.setVelocity(дуга);
        thrown.setThrower((Entity)who);
        thrown.setPickupDelay(0);
        if (!who.getWorld().spawnEntity(thrown)) return null;
        who.swingHand(Hand.MAIN_HAND);
        return thrown;
    }

    public static boolean можноВверх(LivingEntity who, Vec3d where) {
        return Toss.дугаВверх(who, new Vec3d(who.getX(), who.getEyeY() - 0.3, who.getZ()), where) != null;
    }

    private static Vec3d дугаВверх(LivingEntity who, Vec3d рука, Vec3d where) {
        boolean вплотную = Math.hypot(where.x - рука.x, where.z - рука.z) <= 1.2;
        Vec3d куда = вплотную ? new Vec3d(рука.x, where.y + 0.3, рука.z) : where.add(0.0, 0.3, 0.0);
        double вбокX = куда.x - рука.x;
        double вбокZ = куда.z - рука.z;
        double вбок = Math.hypot(вбокX, вбокZ);
        double вверх = куда.y - рука.y;
        double g = 0.04;
        double d = 0.98;
        double предел = -g / (1.0 - d);
        for (int тиков = 6; тиков <= 40; ++тиков) {
            double wz;
            double сумма = (1.0 - Math.pow(d, тиков)) / (1.0 - d);
            double v0 = g + предел + (вверх - (double)тиков * предел) / сумма;
            double w0 = вбок / сумма;
            double подлёт = предел + (v0 - g - предел) * Math.pow(d, тиков - 1);
            if (подлёт > -0.05 || v0 > 1.0 || w0 > 0.6) continue;
            double wx = вбок < 1.0E-4 ? 0.0 : вбокX / вбок * w0;
            double d2 = wz = вбок < 1.0E-4 ? 0.0 : вбокZ / вбок * w0;
            if (!Toss.чисто(who, рука, wx, v0, wz, тиков)) continue;
            return new Vec3d(wx, v0, wz);
        }
        return null;
    }

    private static boolean чисто(LivingEntity who, Vec3d от, double wx, double vy, double wz, int тиков) {
        Vec3d было = от;
        double x = wx;
        double y = vy;
        double z = wz;
        if (!who.getWorld().isSpaceEmpty(Box.of((Vec3d)от, (double)0.25, (double)0.25, (double)0.25))) {
            return false;
        }
        for (int т = 0; т < тиков; ++т) {
            Vec3d стало = было.add(x, y -= 0.04, z);
            if (who.getWorld().raycast(new RaycastContext(было, стало, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (Entity)who)).getType() != HitResult.Type.MISS || !who.getWorld().isSpaceEmpty(Box.of((Vec3d)стало, (double)0.25, (double)0.25, (double)0.25))) {
                return false;
            }
            было = стало;
            x *= 0.98;
            y *= 0.98;
            z *= 0.98;
        }
        return true;
    }

    public static ItemEntity returnTo(LivingEntity who, ItemStack what, Vec3d where, java.util.UUID recipient) {
        double distance = Math.hypot(where.x - who.getX(), where.z - who.getZ());
        return бросить(who, what, where, (float)Math.min(0.5, distance / 11.1), 10, recipient);
    }

    private static ItemEntity бросить(LivingEntity who, ItemStack what, Vec3d where, float скорость, int ждать) {
        return бросить(who, what, where, скорость, ждать, null);
    }

    private static ItemEntity бросить(LivingEntity who, ItemStack what, Vec3d where, float скорость, int ждать, java.util.UUID recipient) {
        if (what == null || what.isEmpty()) {
            return null;
        }
        ItemEntity thrown = new ItemEntity(who.getWorld(), who.getX(), who.getEyeY() - 0.3, who.getZ(), what.copy());
        Vec3d aim = where == null ? who.getRotationVector() : where.subtract(who.getX(), who.getEyeY() - 0.3, who.getZ());
        Vec3d flat = new Vec3d(aim.x, 0.0, aim.z);
        Vec3d push = flat.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, (double)0.1f, 0.0) : flat.normalize().multiply((double)скорость).add(0.0, (double)0.1f, 0.0);
        thrown.setVelocity(push);
        thrown.setThrower((Entity)who);
        thrown.setPickupDelay(ждать);
        if (recipient != null) thrown.setOwner(recipient);
        if (!who.getWorld().spawnEntity(thrown)) return null;
        who.swingHand(Hand.MAIN_HAND);
        return thrown;
    }

    /**
     * Transfer matching items without consuming inventory on rejected entity spawn.
     * Caller runs on the logical server thread. Identical item components are required.
     */
    public static int returnMatching(LivingEntity who, Inventory bag, ItemStack like,
                                     Vec3d target, boolean includeMainHand) {
        return transferMatching(who, bag, like, includeMainHand,
                stack -> подНоги(who, stack, target) != null);
    }

    /** Same transfer accounting, with the intended recipient reserved on the spawned item. */
    public static int returnMatchingTo(LivingEntity who, Inventory bag, ItemStack like,
                                       net.minecraft.entity.player.PlayerEntity player, boolean includeMainHand) {
        if (player == null || !player.isAlive() || player.isSpectator() || player.getWorld() != who.getWorld()) return 0;
        return transferMatching(who, bag, like, includeMainHand,
                stack -> returnTo(who, stack, player.getPos(), player.getUuid()) != null);
    }

    /** Transfer callback must report success before inventory is consumed. */
    public static int transferMatching(LivingEntity who, Inventory bag, ItemStack like,
                                       boolean includeMainHand, java.util.function.Predicate<ItemStack> deliver) {
        if (like.isEmpty()) return 0;
        like = like.copy();
        int left = like.getCount();
        for (int slot = 0; slot < bag.size() && left > 0; slot++) {
            ItemStack stack = bag.getStack(slot);
            if (!ItemStack.areItemsAndComponentsEqual(stack, like)) continue;
            int count = Math.min(left, stack.getCount());
            if (!deliver.test(stack.copyWithCount(count))) return like.getCount() - left;
            bag.removeStack(slot, count);
            left -= count;
        }
        ItemStack held = who.getMainHandStack();
        if (includeMainHand && left > 0 && ItemStack.areItemsAndComponentsEqual(held, like)) {
            int count = Math.min(left, held.getCount());
            if (deliver.test(held.copyWithCount(count))) {
                held.decrement(count);
                who.setStackInHand(Hand.MAIN_HAND, held.isEmpty() ? ItemStack.EMPTY : held);
                left -= count;
            }
        }
        return like.getCount() - left;
    }

    public static ItemStack take(Inventory bag, ItemStack like, int howMany) {
        if (bag == null || like == null || like.isEmpty() || howMany <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = ItemStack.EMPTY;
        int left = howMany;
        for (int slot = 0; slot < bag.size() && left > 0; ++slot) {
            ItemStack there = bag.getStack(slot);
            if (there.isEmpty() || !ItemStack.areItemsAndComponentsEqual((ItemStack)there, (ItemStack)like)) continue;
            int taken = Math.min(left, there.getCount());
            if (out.isEmpty()) {
                out = there.copyWithCount(taken);
            } else {
                out.increment(taken);
            }
            there.decrement(taken);
            left -= taken;
            if (!there.isEmpty()) continue;
            bag.setStack(slot, ItemStack.EMPTY);
        }
        if (!out.isEmpty()) {
            bag.markDirty();
        }
        return out;
    }

    public static String name(ItemStack what) {
        if (what == null || what.isEmpty()) {
            return "ничего";
        }
        String label = what.getName().getString();
        return what.getCount() > 1 ? label + " ×" + what.getCount() : label;
    }
}

