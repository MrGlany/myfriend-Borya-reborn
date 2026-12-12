/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.skills.BoryaSkills;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

@Environment(value=EnvType.CLIENT)
final class Branches {
    static final Set<String> ЗАБАГОВАНЫ;
    static final String ЗАБАГОВАНО = "mcfriend.skill_text.very_buggy_for_now";
    static final int ЗАБАГОВАНО_ЦВЕТ = 0xFF5555;
    private static final String[] МАТЕРИАЛ;
    private static final String[] ЧЕМ;
    private static final Item[][] ИНСТРУМЕНТЫ;
    static final Ветка БОРЯ;
    static final Ветка БОРЯ_АД;

    private Branches() {
    }

    static {
        int[][] пустые;
        ЗАБАГОВАНЫ = Set.of("шахта", "добыча");
        МАТЕРИАЛ = new String[]{"mcfriend.skill_text.tools.wood.name", "mcfriend.skill_text.tools.stone_gold.name", "mcfriend.skill_text.tools.iron.name", "mcfriend.skill_text.tools.diamond.name", "mcfriend.skill_text.tools.netherite.name"};
        ЧЕМ = new String[]{"mcfriend.skill_text.tools.wood.description", "mcfriend.skill_text.tools.stone_gold.description", "mcfriend.skill_text.tools.iron.description", "mcfriend.skill_text.tools.diamond.description", "mcfriend.skill_text.tools.netherite.description"};
        ИНСТРУМЕНТЫ = new Item[][]{{Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_HOE}, {Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_HOE}, {Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE}, {Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE}, {Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE}};
        ArrayList<Узел> узлы = new ArrayList<Узел>();
        for (int i = 0; i < 5; ++i) {
            Item[] и = ИНСТРУМЕНТЫ[i];
            узлы.add(new Узел("и" + (i + 1), 0, i + 1, Вид.МОЖНО, new ItemStack((ItemConvertible)и[0]), -1.0f, -2.0f, -11.0f, 13.0f, List.of(new Веер(new ItemStack((ItemConvertible)и[1]), -38.0f), new Веер(new ItemStack((ItemConvertible)и[2]), 38.0f)), true, Знак.НИЧЕГО, МАТЕРИАЛ[i], ЧЕМ[i], null));
        }
        узлы.add(new Узел("бой", 1, 1, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.IRON_SWORD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.combat", "mcfriend.skill_text.learning_to_fight_unlocks_the_combat_branch", null));
        узлы.add(new Узел("шахта", 1, 2, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.LANTERN), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.mine", "mcfriend.skill_text.follows_you_into_the_mine", null));
        узлы.add(new Узел("добыча", 1, 4, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.CRAFTING_TABLE), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.mining", "mcfriend.skill_text.crafts_his_own_gear", null));
        // Раньше здесь были семь пустых узлов «?» с подсказкой «что здесь будет — решим».
        // Теперь это настоящие навыки с эффектами.
        узлы.add(new Узел(BoryaSkills.ФОНАРИК, 1, 5, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.LANTERN), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.unafraid_of_darkness", "mcfriend.skill_text.in_the_mine_and_at_night_borya_doesn_t_get_scared", null));
        узлы.add(new Узел(BoryaSkills.ГРЯДКА, 2, 1, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.WOODEN_HOE), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.farming", "mcfriend.skill_text.borya_helps_on_farmland_faster", null));
        узлы.add(new Узел(BoryaSkills.ЗВЕРИ, 2, 3, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.WHEAT), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.animals", "mcfriend.skill_text.borya_feeds_animals_faster", null));
        узлы.add(new Узел(BoryaSkills.УДАЧА, 2, 5, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.RABBIT_FOOT), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.luck", "mcfriend.skill_text.adds_one_extra_level_of_luck_in_the_mine", null));
        узлы.add(new Узел(BoryaSkills.СИЛА, 3, 2, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.IRON_SWORD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.strength", "mcfriend.skill_text.borya_hits_and_mines_harder", null));
        узлы.add(new Узел(BoryaSkills.БЫСТРО, 3, 3, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.FEATHER), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.swift", "mcfriend.skill_text.borya_moves_faster", null));
        узлы.add(new Узел(BoryaSkills.ДОЛГОЖИТЕЛЬ, 3, 5, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.GOLDEN_APPLE), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.long_lived", "mcfriend.skill_text.adds_4_hearts_to_maximum_health", null));
        узлы.add(new Узел(BoryaSkills.УЛОВ, 1, 3, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.COD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.rich_catch", "mcfriend.skill_text.borya_brings_two_fish_per_catch", null));
        узлы.add(new Узел(BoryaSkills.ЗАЩИТА, 3, 1, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.IRON_CHESTPLATE), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.thick_fur", "mcfriend.skill_text.borya_takes_25_less_damage", null));
        узлы.add(new Узел(BoryaSkills.ПОДАРКИ, 3, 4, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.POPPY), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.generous", "mcfriend.skill_text.borya_gives_gifts_twice_as_often", null));
        узлы.add(new Узел(BoryaSkills.РЫБАЛКА, 2, 2, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.FISHING_ROD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.fishing", "mcfriend.skill_text.borya_will_learn_to_catch_fish_and_bring_it_to_you", null));
        узлы.add(new Узел(BoryaSkills.ДОЗОР, 2, 4, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.SHIELD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "mcfriend.skill_text.night_watch", "mcfriend.skill_text.at_night_borya_patrols_around_the_house_and_scares_away_hostile_mobs_whe", null));
        БОРЯ = new Ветка("borya", "mcfriend.skill_text.borya", McFriend.id("textures/gui/skills/branch_borya.png"), List.copyOf(узлы), List.of("mcfriend.skill_text.tools", "mcfriend.skill_text.agility", "mcfriend.skill_text.endurance", "mcfriend.skill_text.bag"), Set.of());
        ArrayList<Узел> ад = new ArrayList<>();
        for(int row=0;row<4;row++) for(int col=1;col<=5;col++) {
            boolean first=row==0 && col==1;
            ад.add(new Узел(first?BoryaSkills.NETHER_TRAVEL:"nether_reserved_"+row+"_"+col,row,col,
                    first?Вид.МОЖНО:Вид.ПУСТО,first?new ItemStack(Items.OBSIDIAN):ItemStack.EMPTY,
                    -1,-2,-11,13,List.of(),true,Знак.НИЧЕГО,
                    first?"mcfriend.skill_text.not_afraid_of_the_nether":"mcfriend.skill_text.unknown_skill",first?"mcfriend.skill_text.borya_is_no_longer_afraid_of_the_portal_and_can_travel_to_the_nether_wit":"mcfriend.skill_text.this_skill_is_not_available_yet",null));
        }
        БОРЯ_АД = new Ветка("borya","mcfriend.skill_text.borya",БОРЯ.окно(),List.copyOf(ад),List.of("Ад","Ад","Ад","Ад"),Set.of());
    }

    @Environment(value=EnvType.CLIENT)
    record Узел(String id, int ряд, int ст, Вид вид, ItemStack значок, float sx, float sy, float рукX, float рукY, List<Веер> веер, boolean место, Знак знак, String имя, String что, Identifier иконка) {
        public String имя() {
            return net.donila.friend.talk.Язык.т(this.имя);
        }

        public String что() {
            return net.donila.friend.talk.Язык.т(this.что);
        }
    }

    @Environment(value=EnvType.CLIENT)
    static enum Вид {
        ЕСТЬ,
        МОЖНО,
        ПУСТО;

    }

    @Environment(value=EnvType.CLIENT)
    record Веер(ItemStack что, float угол) {
    }

    @Environment(value=EnvType.CLIENT)
    static enum Знак {
        НИЧЕГО,
        КРИТ,
        ВЗМАХ;

    }

    @Environment(value=EnvType.CLIENT)
    record Ветка(String id, String название, Identifier окно, List<Узел> узлы, List<String> ряды, Set<Integer> безСвязей) {
        public String название() {
            return net.donila.friend.talk.Язык.т(this.название);
        }
    }
}

