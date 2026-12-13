package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;
import net.donila.friend.skills.MineProgress;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;

/** The building branch grants procurement, not tool training. */
final class ConstructionToolRules {
    private ConstructionToolRules() {}
    static boolean allows(BoryaEntity who,ItemStack stack) {
        if(stack.isEmpty())return false;
        WorldSkills.под(who.хозяин());
        try {
            if(stack.isIn(ItemTags.PICKAXES)) {
                int level=0;
                for(int i=1;i<=5;i++)if(MineProgress.взят("к"+i))level=i;
                return level>0 && МешокБори.ступень(stack)<=level
                    && ДеревянныеВещи.годна(ДеревянныеВещи.Вещь.КИРКА,stack);
            }
            if(stack.isIn(ItemTags.HOES))
                return ДеревянныеВещи.годна(ДеревянныеВещи.Вещь.МОТЫГА,stack);
            if(stack.isIn(ItemTags.AXES))
                return ДеревянныеВещи.годна(ДеревянныеВещи.Вещь.ТОПОР,stack);
            return МешокБори.поСилам(stack);
        } finally { WorldSkills.назад(); }
    }
    static boolean allows(BoryaEntity who,Item item){return allows(who,new ItemStack(item));}
    static boolean gearCraft(BoryaEntity who) {
        WorldSkills.под(who.хозяин());
        try { return OpenSkills.добыча(); } finally { WorldSkills.назад(); }
    }
    static boolean equipment(Item item) {
        var stack=new ItemStack(item);
        return stack.isIn(ItemTags.PICKAXES)||stack.isIn(ItemTags.AXES)||stack.isIn(ItemTags.HOES)
                ||item==Items.SHEARS||item==Items.BUCKET;
    }
    static boolean satisfies(BoryaEntity who,ItemStack stack,Item minimum) {
        if(stack.isEmpty()||!allows(who,stack))return false;
        var min=new ItemStack(minimum);
        if(min.isIn(ItemTags.PICKAXES))return stack.isIn(ItemTags.PICKAXES)
                && stack.isSuitableFor((minimum==Items.STONE_PICKAXE?net.minecraft.block.Blocks.IRON_ORE:net.minecraft.block.Blocks.STONE).getDefaultState());
        if(min.isIn(ItemTags.AXES))return stack.isIn(ItemTags.AXES);
        if(min.isIn(ItemTags.HOES))return stack.isIn(ItemTags.HOES);
        if(minimum==Items.BUCKET)return ConstructionRecipes.plain(stack,Items.BUCKET);
        return stack.isOf(minimum);
    }
    static boolean hasEquipment(BoryaEntity who,Item minimum) {
        if(minimum==Items.WOODEN_HOE)return hoe(who)!=null;
        if(minimum!=Items.SHEARS && minimum!=Items.BUCKET && satisfies(who,who.getMainHandStack(),minimum))return true;
        for(int i=0;i<who.bag().size();i++)if(satisfies(who,who.bag().getStack(i),minimum))return true;
        return false;
    }
    static Item missingForRaw(BoryaEntity who,Item raw) {
        Item minimum=net.donila.friend.build.WoodPalette.forLog(raw)!=null?Items.WOODEN_AXE:raw==Items.RAW_IRON?Items.STONE_PICKAXE
                :raw==Items.COBBLESTONE||raw==Items.COAL?Items.WOODEN_PICKAXE
                :raw==Items.WHITE_WOOL?Items.SHEARS:raw==Items.WATER_BUCKET?Items.BUCKET:null;
        return minimum!=null&&!hasEquipment(who,minimum)?minimum:null;
    }

    static final java.util.List<Item> HOES=java.util.List.of(Items.NETHERITE_HOE,Items.DIAMOND_HOE,
            Items.IRON_HOE,Items.STONE_HOE,Items.GOLDEN_HOE,Items.WOODEN_HOE);
    record Hoe(ItemStack stack, Hand hand) {}
    static Hoe hoe(BoryaEntity who) {
        for(Hand hand:Hand.values()) {
            var s=who.getStackInHand(hand);
            if(s.isIn(ItemTags.HOES)&&allows(who,s))return new Hoe(s,hand);
        }
        for(int i=0;i<who.bag().size();i++) {
            var s=who.bag().getStack(i);
            if(s.isIn(ItemTags.HOES)&&allows(who,s))return new Hoe(s,Hand.OFF_HAND);
        }
        return null;
    }
}
