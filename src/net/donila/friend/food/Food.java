/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.food;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

public final class Food {
    public static final double SCALE = 2.0;

    private Food() {
    }

    public static boolean edible(ItemStack stack) {
        return !stack.isEmpty() && stack.contains(DataComponentTypes.FOOD);
    }

    public static double restores(ItemStack stack) {
        FoodComponent food = (FoodComponent)stack.get(DataComponentTypes.FOOD);
        if (food == null) return 0.0;
        // Borya uses a ten-point satiety meter; the player's vanilla nutrition remains 1.
        if (stack.isOf(net.donila.friend.item.ModItems.CATNIP)) return 3.0;
        return (double)food.nutrition() / 2.0;
    }

    public static ItemStack best(Inventory bag, double room) {
        ItemStack best = ItemStack.EMPTY;
        double most = 0.0;
        if (bag == null || room <= 0.0) {
            return best;
        }
        for (int slot = 0; slot < bag.size(); ++slot) {
            double gives;
            ItemStack stack = bag.getStack(slot);
            if (!Food.edible(stack) || !((gives = Food.restores(stack)) <= room) || !(gives > most)) continue;
            most = gives;
            best = stack;
        }
        return best;
    }

    public static ItemStack modest(Inventory bag, double room) {
        ItemStack best = ItemStack.EMPTY;
        double least = Double.MAX_VALUE;
        if (bag == null || room <= 0.0) {
            return best;
        }
        for (int slot = 0; slot < bag.size(); ++slot) {
            double gives;
            ItemStack stack = bag.getStack(slot);
            if (!Food.edible(stack) || !((gives = Food.restores(stack)) <= room) || !(gives < least)) continue;
            least = gives;
            best = stack;
        }
        return best;
    }

    public static ItemStack smallest(Inventory bag) {
        ItemStack best = ItemStack.EMPTY;
        double least = Double.MAX_VALUE;
        if (bag == null) {
            return best;
        }
        for (int slot = 0; slot < bag.size(); ++slot) {
            double gives;
            ItemStack stack = bag.getStack(slot);
            if (!Food.edible(stack) || !((gives = Food.restores(stack)) < least)) continue;
            least = gives;
            best = stack;
        }
        return best;
    }

    public static int chewTicks(ItemStack stack) {
        FoodComponent food = (FoodComponent)stack.get(DataComponentTypes.FOOD);
        if (food == null) {
            return 0;
        }
        return Math.max(1, Math.round(food.eatSeconds() * 20.0f));
    }

    /** Return the actual food container after confirmed consumption, including modded meals. */
    public static double eat(net.donila.friend.entity.BoryaEntity who,ItemStack stack){
        FoodComponent component=stack.get(DataComponentTypes.FOOD);
        if(component==null)return 0;
        // Refabricated's ConsumableItem returns its crafting remainder on eating,
        // rather than declaring FoodComponent.usingConvertsTo.
        ItemStack remainder=component.usingConvertsTo().orElse(ItemStack.EMPTY);
        if(remainder.isEmpty()&&net.minecraft.registry.Registries.ITEM.getId(stack.getItem()).getNamespace().equals("farmersdelight")){
            ItemStack nativeRemainder=stack.getRecipeRemainder();
            if(nativeRemainder.isOf(net.minecraft.item.Items.BOWL)||nativeRemainder.isOf(net.minecraft.item.Items.GLASS_BOTTLE))
                remainder=nativeRemainder;
        }
        double value=eat(who.bag(),stack);
        if(value<=0)return value;
        if(!remainder.isEmpty()){
            ItemStack container=remainder;
            ItemStack left=who.stow(container.copy());
            if(!left.isEmpty()&&who.getWorld() instanceof net.minecraft.server.world.ServerWorld world
                    &&!net.donila.friend.drop.DeathReturns.spawn(world,who.getBlockPos(),left,null))
                net.donila.friend.drop.DeathReturns.of(world).retain(who.getBlockPos(),left,null);
        }
        return value;
    }

    public static double eat(Inventory bag, ItemStack stack) {
        if (bag == null || !Food.edible(stack)) {
            return 0.0;
        }
        for (int slot = 0; slot < bag.size(); ++slot) {
            if (bag.getStack(slot) != stack) continue;
            double gives = Food.restores(stack);
            ItemStack removed = bag.removeStack(slot, 1);
            return removed.isEmpty() ? 0.0 : gives;
        }
        // The selected stack may have been removed or replaced during chewing.
        return 0.0;
    }
}

