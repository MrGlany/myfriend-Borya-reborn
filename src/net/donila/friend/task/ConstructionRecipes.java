package net.donila.friend.task;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.build.BuildSkills;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.server.world.ServerWorld;

/** Bounded recipe dependency planner for the vanilla blueprint palette.
 * Never manufactures a result absent from the world's actual recipe manager. */
final class ConstructionRecipes {
    private ConstructionRecipes() {}

    record Need(Item item, int count) {}
    private record Pattern(int width, int height, List<Item> grid) {
        Map<Item,Integer> counts() {
            Map<Item,Integer> result = new LinkedHashMap<>();
            for (Item item : grid) if (item != Items.AIR) result.merge(item,1,Integer::sum);
            return result;
        }
        boolean needsTable() { return width > 2 || height > 2; }
    }

    private static Pattern pattern(int width, int height, Item... items) {
        return new Pattern(width,height,List.of(items));
    }

    private static Pattern recipe(Item item, Inventory bag,net.donila.friend.build.WoodPalette preferred) {
        var family=net.donila.friend.build.WoodPalette.forItem(item);
        if(family==null)family=preferred;
        Item p=family.planks, s=Items.STICK, a=Items.AIR, slab=family.slab;
        if (item==p) return pattern(1,1,family.log);
        if (item==s) return pattern(1,2,p,p);
        if (item==Items.CRAFTING_TABLE) return pattern(2,2,p,p,p,p);
        if (item==family.slab) return pattern(3,1,p,p,p);
        if (item==family.fence) return pattern(3,2,p,s,p,p,s,p);
        if (item==family.gate) return pattern(3,2,s,p,s,s,p,s);
        if (item==family.door) return pattern(2,3,p,p,p,p,p,p);
        if (item==Items.CHEST) return pattern(3,3,p,p,p,p,a,p,p,p,p);
        if (item==Items.BARREL) return pattern(3,3,p,slab,p,p,a,p,p,slab,p);
        if (item==Items.TORCH) return pattern(1,2,count(bag,Items.CHARCOAL)>0?Items.CHARCOAL:Items.COAL,s);
        if (item==Items.FURNACE) { Item c=Items.COBBLESTONE; return pattern(3,3,c,c,c,c,a,c,c,c,c); }
        if (item==Items.WOODEN_AXE) return pattern(2,3,p,p,p,s,a,s);
        if (item==Items.WOODEN_HOE) return pattern(2,3,p,p,s,a,s,a);
        if (item==Items.STONE_HOE) { Item c=Items.COBBLESTONE; return pattern(2,3,c,c,s,a,s,a); }
        if (item==Items.WOODEN_PICKAXE) return pattern(3,3,p,p,p,a,s,a,a,s,a);
        if (item==Items.STONE_PICKAXE) { Item c=Items.COBBLESTONE; return pattern(3,3,c,c,c,a,s,a,a,s,a); }
        if (item==Items.SHEARS) return pattern(2,2,a,Items.IRON_INGOT,Items.IRON_INGOT,a);
        if (item==Items.RED_DYE) return pattern(1,1,Items.POPPY);
        if (item==Items.BLUE_DYE) return pattern(1,1,count(bag,Items.LAPIS_LAZULI)>0?Items.LAPIS_LAZULI:Items.CORNFLOWER);
        if (item==Items.RED_WOOL) return pattern(2,1,Items.WHITE_WOOL,Items.RED_DYE);
        if (item==Items.BLUE_WOOL) return pattern(2,1,Items.WHITE_WOOL,Items.BLUE_DYE);
        if (item==Items.BUCKET) return pattern(3,2,Items.IRON_INGOT,a,Items.IRON_INGOT,a,Items.IRON_INGOT,a);
        if (item==Items.IRON_NUGGET) return pattern(1,1,Items.IRON_INGOT);
        if (item==Items.LANTERN) {
            Item n=Items.IRON_NUGGET;
            return pattern(3,3,n,n,n,n,Items.TORCH,n,n,n,n);
        }
        if (item==Items.RED_CARPET) return pattern(2,1,Items.RED_WOOL,Items.RED_WOOL);
        if (item==Items.BLUE_CARPET) return pattern(2,1,Items.BLUE_WOOL,Items.BLUE_WOOL);
        return null;
    }

    static boolean plain(ItemStack stack, Item item) {
        return stack.isOf(item) && ItemStack.areItemsAndComponentsEqual(stack,new ItemStack(item));
    }

    static int count(Inventory bag, Item item) {
        return net.donila.friend.box.Box.count(bag,stack->plain(stack,item));
    }

    private static boolean table(BoryaEntity who, ServerWorld world) {
        if (count(who.bag(),Items.CRAFTING_TABLE)>0) return true;
        for (var pos:net.minecraft.util.math.BlockPos.iterateOutwards(who.getBlockPos(),3,2,3)) {
            if (net.donila.friend.net.WorldAccess.available(world,pos)
                    && world.getBlockState(pos).isOf(net.minecraft.block.Blocks.CRAFTING_TABLE)
                    && FarmApproach.reachable(who,world,net.minecraft.util.math.Vec3d.ofCenter(pos),pos)) return true;
        }
        return false;
    }

    /** Ordered needs from the final component down to the first missing raw ingredient.
     * Each intermediate is offered to authorized storage before creating or mining it. */
    static List<Need> needs(BoryaEntity who, ServerWorld world, Item item) {
        return needs(who,world,item,net.donila.friend.build.WoodPalette.OAK);
    }
    static List<Need> needs(BoryaEntity who, ServerWorld world, Item item,net.donila.friend.build.WoodPalette wood) {
        List<Need> chain=new ArrayList<>();
        needs(who,world,item,1,chain,0,wood);
        return chain;
    }

    private static void needs(BoryaEntity who, ServerWorld world, Item item, int amount,
                              List<Need> chain, int depth,net.donila.friend.build.WoodPalette wood) {
        boolean cycle=chain.stream().anyMatch(need->need.item()==item);
        chain.add(new Need(item,amount));
        if (cycle || depth>=14 || count(who.bag(),item)>=amount) return;
        Item tool=ConstructionToolRules.missingForRaw(who,item);
        if(tool!=null) {
            if(ConstructionToolRules.allows(who,tool))needs(who,world,tool,1,chain,depth+1,wood);
            return;
        }
        Item raw=ConstructionSmelting.input(who,item);
        if (raw!=null) {
            if (count(who.bag(),raw)==0) needs(who,world,raw,1,chain,depth+1,wood);
            else if (!ConstructionSmelting.hasFuel(who)) needs(who,world,wood.planks,1,chain,depth+1,wood);
            else if (count(who.bag(),Items.FURNACE)==0 && ConstructionSmelting.find(who,world)==null)
                needs(who,world,Items.FURNACE,1,chain,depth+1,wood);
            return;
        }
        Pattern plan=recipe(item,who.bag(),wood);
        if (plan==null) return;
        if (plan.needsTable() && !table(who,world)) {
            needs(who,world,Items.CRAFTING_TABLE,1,chain,depth+1,wood);
            return;
        }
        for (var ingredient:plan.counts().entrySet()) {
            if (count(who.bag(),ingredient.getKey())<ingredient.getValue()) {
                needs(who,world,ingredient.getKey(),ingredient.getValue(),chain,depth+1,wood);
                return;
            }
        }
    }

    static boolean craft(BoryaEntity who, ServerWorld world, Item item) {
        return craft(who,world,item,false);
    }

    static boolean craft(BoryaEntity who, ServerWorld world, Item item,boolean gear) {
        return craft(who,world,item,gear,net.donila.friend.build.WoodPalette.OAK);
    }
    static boolean craft(BoryaEntity who, ServerWorld world, Item item,boolean gear,net.donila.friend.build.WoodPalette wood) {
        if ((!BuildSkills.procurement(who) && !(gear && ConstructionToolRules.gearCraft(who)
                && (item==Items.WOODEN_HOE||item==Items.STONE_HOE||net.donila.friend.build.WoodPalette.forItem(item)!=null && item==net.donila.friend.build.WoodPalette.forItem(item).planks
                    ||item==Items.STICK||item==Items.CRAFTING_TABLE))) || who.getWorld()!=world) return false;
        var tool=new ItemStack(item);
        if(ConstructionToolRules.equipment(item)&&!ConstructionToolRules.allows(who,tool))return false;
        Pattern plan=recipe(item,who.bag(),wood);
        if (plan==null || plan.needsTable() && !table(who,world)) return false;
        var pending=who.снаряжение().returns();
        if (!pending.hasRoom()) return false;
        Inventory bag=who.bag();
        Map<Integer,Integer> used=new LinkedHashMap<>();
        List<ItemStack> grid=new ArrayList<>();
        for (Item ingredient:plan.grid()) {
            if (ingredient==Items.AIR) { grid.add(ItemStack.EMPTY); continue; }
            int selected=-1;
            for (int i=0;i<bag.size();i++) {
                ItemStack stack=bag.getStack(i);
                if (plain(stack,ingredient) && stack.getCount()>used.getOrDefault(i,0)) {
                    selected=i; break;
                }
            }
            if (selected<0) return false;
            used.merge(selected,1,Integer::sum);
            grid.add(bag.getStack(selected).copyWithCount(1));
        }
        var input=CraftingRecipeInput.create(plan.width(),plan.height(),grid);
        var match=world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING,input,world);
        if (match.isEmpty()) return false;
        var actual=match.get().value();
        ItemStack output=actual.craft(input,world.getRegistryManager());
        if (!output.isOf(item) || actual.getRemainder(input).stream().anyMatch(stack->!stack.isEmpty())) return false;
        // Reserve the actual recipe output before consuming ingredients on the server thread.
        var reserved=pending.accept(output,null,who.age);
        if (reserved==null) return false;
        used.forEach((slot,amount)->bag.removeStack(slot,amount));
        bag.markDirty();
        pending.stowReserved(who,reserved);
        return true;
    }
}
