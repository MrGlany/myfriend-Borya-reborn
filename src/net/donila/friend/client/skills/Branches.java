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
    static final String ЗАБАГОВАНО = "Пока очень забаговано";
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
        МАТЕРИАЛ = new String[]{"Деревянные", "Каменные и золотые", "Железные", "Алмазные", "Незеритовые"};
        ЧЕМ = new String[]{"деревянными", "каменными и золотыми", "железными", "алмазными", "незеритовыми"};
        ИНСТРУМЕНТЫ = new Item[][]{{Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_HOE}, {Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_HOE}, {Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE}, {Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE}, {Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE}};
        ArrayList<Узел> узлы = new ArrayList<Узел>();
        for (int i = 0; i < 5; ++i) {
            Item[] и = ИНСТРУМЕНТЫ[i];
            узлы.add(new Узел("и" + (i + 1), 0, i + 1, Вид.МОЖНО, new ItemStack((ItemConvertible)и[0]), -1.0f, -2.0f, -11.0f, 13.0f, List.of(new Веер(new ItemStack((ItemConvertible)и[1]), -38.0f), new Веер(new ItemStack((ItemConvertible)и[2]), 38.0f)), true, Знак.НИЧЕГО, net.donila.friend.talk.Язык.т(МАТЕРИАЛ[i]) + net.donila.friend.talk.Язык.т(" инструменты"), net.donila.friend.talk.Язык.т("Работает ") + net.donila.friend.talk.Язык.т(ЧЕМ[i]) + net.donila.friend.talk.Язык.т(" инструментами."), null));
        }
        узлы.add(new Узел("бой", 1, 1, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.IRON_SWORD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Бой", "Учится драться. Открывает ветку боя.", null));
        узлы.add(new Узел("шахта", 1, 2, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.LANTERN), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Шахта", "Ходит с тобой в шахту.", null));
        узлы.add(new Узел("добыча", 1, 4, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.CRAFTING_TABLE), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Добыча", "Сам делает себе вещи.", null));
        // Раньше здесь были семь пустых узлов «?» с подсказкой «что здесь будет — решим».
        // Теперь это настоящие навыки с эффектами.
        узлы.add(new Узел(BoryaSkills.ФОНАРИК, 1, 5, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.LANTERN), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Не боится темноты", "В шахте и ночью Боря не пугается.", null));
        узлы.add(new Узел(BoryaSkills.ГРЯДКА, 2, 1, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.WOODEN_HOE), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Грядки", "Боря быстрее помогает на грядках.", null));
        узлы.add(new Узел(BoryaSkills.ЗВЕРИ, 2, 3, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.WHEAT), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Звери", "Боря быстрее кормит зверей.", null));
        узлы.add(new Узел(BoryaSkills.УДАЧА, 2, 5, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.RABBIT_FOOT), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Удача", "К удаче в шахте добавляется ещё одна ступень.", null));
        узлы.add(new Узел(BoryaSkills.СИЛА, 3, 2, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.IRON_SWORD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Сила", "Боря сильнее бьёт и копает.", null));
        узлы.add(new Узел(BoryaSkills.БЫСТРО, 3, 3, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.FEATHER), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Быстрый", "Боря ходит быстрее.", null));
        узлы.add(new Узел(BoryaSkills.ДОЛГОЖИТЕЛЬ, 3, 5, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.GOLDEN_APPLE), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Долгожитель", "К максимальному здоровью добавляется 4 сердца.", null));
        узлы.add(new Узел(BoryaSkills.УЛОВ, 1, 3, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.COD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Богатый улов", "За один вылов Боря приносит две рыбы.", null));
        узлы.add(new Узел(BoryaSkills.ЗАЩИТА, 3, 1, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.IRON_CHESTPLATE), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Толстая шерсть", "Боря получает на 25 % меньше урона.", null));
        узлы.add(new Узел(BoryaSkills.ПОДАРКИ, 3, 4, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.POPPY), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Щедрый", "Боря дарит подарки вдвое чаще.", null));
        узлы.add(new Узел(BoryaSkills.РЫБАЛКА, 2, 2, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.FISHING_ROD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Рыбалка", "Боря научится ловить рыбу и приносить её тебе.", null));
        узлы.add(new Узел(BoryaSkills.ДОЗОР, 2, 4, Вид.МОЖНО, new ItemStack((ItemConvertible)Items.SHIELD), -1.0f, -2.0f, -11.0f, 13.0f, List.of(), true, Знак.НИЧЕГО, "Ночной дозор", "Ночью Боря ходит кругами у дома и отпугивает злых мобов. Когда ты ложишься спать, он идёт к своей кровати следом.", null));
        БОРЯ = new Ветка("borya", "Боря", McFriend.id("textures/gui/skills/branch_borya.png"), List.copyOf(узлы), List.of("Инструменты", "Ловкость", "Выносливость", "Мешок"), Set.of());
        ArrayList<Узел> ад = new ArrayList<>();
        for(int row=0;row<4;row++) for(int col=1;col<=5;col++) {
            boolean first=row==0 && col==1;
            ад.add(new Узел(first?BoryaSkills.NETHER_TRAVEL:"nether_reserved_"+row+"_"+col,row,col,
                    first?Вид.МОЖНО:Вид.ПУСТО,first?new ItemStack(Items.OBSIDIAN):ItemStack.EMPTY,
                    -1,-2,-11,13,List.of(),true,Знак.НИЧЕГО,
                    first?"Не боится Ада":"Неизвестный навык",first?"Боря больше не боится портала и может путешествовать с тобой в Ад.":"Навык ещё не добавлен.",null));
        }
        БОРЯ_АД = new Ветка("borya","Боря",БОРЯ.окно(),List.copyOf(ад),List.of("Ад","Ад","Ад","Ад"),Set.of());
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

