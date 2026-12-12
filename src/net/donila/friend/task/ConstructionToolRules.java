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
            return МешокБори.поСилам(stack);
        } finally { WorldSkills.назад(); }
    }
    static boolean allows(BoryaEntity who,Item item){return allows(who,new ItemStack(item));}
    static boolean gearCraft(BoryaEntity who) {
        WorldSkills.под(who.хозяин());
        try { return OpenSkills.добыча(); } finally { WorldSkills.назад(); }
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
