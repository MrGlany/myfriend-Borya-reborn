/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.drop;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.donila.friend.mixin.ItemAgeAccess;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;

public final class Drops {
    public static final String MINED_ORE = "mcfriend_mined_ore", MINING_FIND = "mcfriend_mining_find";
    public static final String CONSTRUCTION_LOOT = "mcfriend_construction_loot";

    public static boolean publicWorkDrop(ItemEntity item) {
        return miningDrop(item)||item.getCommandTags().contains(CONSTRUCTION_LOOT);
    }

    /** Vanilla merges items with equal pickup recipients, but command tags
     * are entity metadata. Keep different work sources from losing provenance. */
    public static boolean sameWorkSource(ItemEntity a,ItemEntity b) {
        for(String tag:List.of(MINED_ORE,MINING_FIND,CONSTRUCTION_LOOT))
            if(a.getCommandTags().contains(tag)!=b.getCommandTags().contains(tag))return false;
        return true;
    }

    public static boolean ownConstructionDrop(Entity who,ItemEntity item) {
        return availableTo(who,item)&&who.getUuid().equals(((ItemAgeAccess)item).mcfriend$pickupRecipient())
                &&item.getCommandTags().contains(CONSTRUCTION_LOOT);
    }

    public static final Predicate<ItemEntity> ЛЮБОЕ = dropped -> true;
    public static final Predicate<ItemEntity> ОТЛЕЖАВШЕЕСЯ = dropped -> !dropped.cannotPickup();

    private Drops() {
    }

    public static List<Taken> gather(LivingEntity who, Box where, UnaryOperator<ItemStack> into, Predicate<ItemEntity> wanted) {
        List<Taken> took = new ArrayList<>();
        for (ItemEntity dropped : who.getWorld().getNonSpectatingEntities(ItemEntity.class, where)) {
            if (!availableTo(who, dropped) || !wanted.test(dropped)) continue;
            ItemStack original = dropped.getStack().copy();
            if (original.isEmpty()) continue;
            ItemStack left = into.apply(original.copy());
            int taken = original.getCount() - left.getCount();
            if (taken <= 0) continue;
            boolean ownOre = ownMiningDrop(who, dropped) && dropped.getCommandTags().contains(MINED_ORE);
            Entity owner = dropped.getOwner();
            int age = dropped.getItemAge();
            java.util.UUID entityId = dropped.getUuid();
            who.sendPickup(dropped, taken);
            if (left.isEmpty()) dropped.discard();
            else dropped.setStack(left);
            pop(who);
            took.add(new Taken(original.copyWithCount(taken), owner instanceof PlayerEntity player ? player : null, age, entityId, ownOre));
        }
        return took;
    }

    private static void pop(LivingEntity who) {
        float pitch = ((who.getRandom().nextFloat() - who.getRandom().nextFloat()) * 0.7f + 1.0f) * 2.0f;
        who.getWorld().playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.NEUTRAL, 0.2f, pitch);
    }

    /** The vanilla pickup recipient is not the thrower returned by getOwner(). */
    public static boolean availableTo(Entity who, ItemEntity dropped) {
        if (dropped == null || !dropped.isAlive() || who.getWorld() != dropped.getWorld()) return false;
        UUID recipient = ((ItemAgeAccess) dropped).mcfriend$pickupRecipient();
        return recipient == null || recipient.equals(who.getUuid());
    }

    /** Natural mining loot is public to players; the UUID remains the
     * companion's provenance for AI pickup and exact mining credit. */
    public static boolean miningDrop(ItemEntity item) {
        return item.getCommandTags().contains(MINED_ORE) || item.getCommandTags().contains(MINING_FIND);
    }

    public static boolean ownMiningDrop(Entity who, ItemEntity item) {
        return availableTo(who, item) && who.getUuid().equals(((ItemAgeAccess)item).mcfriend$pickupRecipient())
                && miningDrop(item);
    }

    public static Predicate<ItemEntity> notFrom(Entity who) {
        return dropped -> dropped.getOwner() != who;
    }

    public record Taken(ItemStack what, PlayerEntity from, int возраст, java.util.UUID entityId, boolean ownOre) {
        public Taken(ItemStack what, PlayerEntity from, int возраст, java.util.UUID entityId) {
            this(what, from, возраст, entityId, false);
        }
        public Taken(ItemStack what, PlayerEntity from, int возраст) {
            this(what, from, возраст, null, false);
        }
    }
}

