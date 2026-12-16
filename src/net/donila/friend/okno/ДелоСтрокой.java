/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.okno;

import java.util.Map;
import java.util.function.Function;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Task;
import net.donila.friend.task.Мастерит;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class ДелоСтрокой {
    public static final int БЕЗ = 0;
    public static final int СЕРДЦЕ = 1;
    public static final int МОЛНИЯ = 2;
    private static final Map<String, Как> ДЕЛА = Map.ofEntries(Map.entry("готовит блюда", ДелоСтрокой.вещь("mcfriend.status.delight_kitchen", Items.BOWL)), Map.entry("возвращение бори", ДелоСтрокой.вещь("mcfriend.status.reunion", Items.FERN)), Map.entry("nothing to do", ДелоСтрокой.вещь("mcfriend.status.idle", Items.CLOCK)), Map.entry("дома", ДелоСтрокой.вещь("mcfriend.status.at_home", Items.OAK_DOOR)), Map.entry("ходить за мной", ДелоСтрокой.вещь("mcfriend.status.following_you", Items.COMPASS)), Map.entry("строит маршрут", ДелоСтрокой.вещь("mcfriend.status.coming_to_you", Items.COMPASS)), Map.entry("добыть дерево", ДелоСтрокой.вещь("mcfriend.status.chopping_wood_for_you", Items.OAK_LOG)), Map.entry("Поесть", ДелоСтрокой.вещь("mcfriend.status.looking_for_food", Items.COOKED_BEEF)), Map.entry("спать", ДелоСтрокой.вещь("mcfriend.status.sleeping", Items.RED_BED)), Map.entry("нести кровать", ДелоСтрокой.вещь("mcfriend.status.carrying_a_bed", Items.RED_BED)), Map.entry("дерётся", ДелоСтрокой.вещь("mcfriend.status.fighting", Items.IRON_SWORD)), Map.entry("враг атакует", ДелоСтрокой.вещь("mcfriend.status.taking_cover_from_an_enemy", Items.SHIELD)), Map.entry("страх", ДелоСтрокой.вещь("mcfriend.status.scared", Items.RABBIT_FOOT)), Map.entry("грохот", ДелоСтрокой.вещь("mcfriend.status.startled_by_a_loud_noise", Items.GUNPOWDER)), Map.entry("укрыться", ДелоСтрокой.вещь("mcfriend.status.sheltering_from_rain", Items.WATER_BUCKET)), Map.entry("вылез из воды", ДелоСтрокой.вещь("mcfriend.status.climbed_out_of_water", Items.LILY_PAD)), Map.entry("цветок", ДелоСтрокой.вЛевой("mcfriend.status.looking_at_a_flower")), Map.entry("получил", ДелоСтрокой.вЛевой("mcfriend.status.examining_a_gift")), Map.entry("рыба", ДелоСтрокой.вЛевой("mcfriend.status.looking_at_a_fish")), Map.entry("отдаёт обратно", ДелоСтрокой.вЛевой("mcfriend.status.giving_you_an_item")), Map.entry("поднимает, что ты бросил", new Как("mcfriend.status.picking_up_your_dropped_item", ДелоСтрокой::брошено, 0)), Map.entry("замурован", ДелоСтрокой.вещь("mcfriend.status.escaping_a_trap", Items.IRON_PICKAXE)), Map.entry("уступает", ДелоСтрокой.вещь("mcfriend.status.making_room_for_you", Items.OAK_PLANKS)), Map.entry("ворчит на тебя", ДелоСтрокой.вещь("mcfriend.status.grumbling_at_you", Items.GOAT_HORN)), Map.entry("сказать тебе", ДелоСтрокой.вещь("mcfriend.status.wants_to_tell_you_something", Items.WRITABLE_BOOK)), Map.entry("издали", ДелоСтрокой.вещь("mcfriend.status.watching_from_afar", Items.SPYGLASS)), Map.entry("разобрать стройку", ДелоСтрокой.вещь("mcfriend.status.dismantling_his_structure", Items.COBBLESTONE)), Map.entry("копает себе землю", ДелоСтрокой.вещь("mcfriend.status.digging_dirt_for_himself", Items.DIRT)), Map.entry("рубит себе дерево", ДелоСтрокой.вещь("mcfriend.status.chopping_wood_for_himself", Items.OAK_LOG)), Map.entry("делает топор", ДелоСтрокой.делает("mcfriend.status.crafting_an_axe", Items.WOODEN_AXE)), Map.entry("делает кирку", ДелоСтрокой.делает("mcfriend.status.crafting_a_pickaxe", Items.WOODEN_PICKAXE)), Map.entry("делает лопату", ДелоСтрокой.делает("mcfriend.status.crafting_a_shovel", Items.WOODEN_SHOVEL)), Map.entry("делает мотыгу", ДелоСтрокой.делает("mcfriend.status.crafting_a_hoe", Items.WOODEN_HOE)), Map.entry("делает меч", ДелоСтрокой.делает("mcfriend.status.crafting_a_sword", Items.WOODEN_SWORD)), Map.entry("идёт за камнем", ДелоСтрокой.вещь("mcfriend.status.going_to_gather_stone", Items.COBBLESTONE)), Map.entry("копает себе камень", ДелоСтрокой.вещь("mcfriend.status.mining_stone_for_himself", Items.COBBLESTONE)), Map.entry("просит булыжник", ДелоСтрокой.вещь("mcfriend.status.asking_for_cobblestone", Items.COBBLESTONE)), Map.entry("берёт булыжник из сундука", ДелоСтрокой.вещь("mcfriend.status.taking_cobblestone_from_a_chest", Items.CHEST)), Map.entry("берёт дерево из сундука", ДелоСтрокой.вещь("mcfriend.status.taking_wood_from_a_chest", Items.CHEST)), Map.entry("кладёт дерево в сундук", ДелоСтрокой.вещь("mcfriend.status.storing_wood_in_a_chest", Items.CHEST)), Map.entry("берёт инструмент из сундука", ДелоСтрокой.вещь("mcfriend.status.taking_a_tool_from_a_chest", Items.CHEST)), Map.entry("ставит верстак", ДелоСтрокой.вещь("mcfriend.status.placing_a_crafting_table", Items.CRAFTING_TABLE)), Map.entry("забирает свой верстак", ДелоСтрокой.вещь("mcfriend.status.picking_up_his_crafting_table", Items.CRAFTING_TABLE)), Map.entry("делает себе вещи", ДелоСтрокой.вещь("mcfriend.status.crafting_items_for_himself", Items.CRAFTING_TABLE)), Map.entry("идёт за деревом", ДелоСтрокой.вещь("mcfriend.status.going_to_gather_wood", Items.OAK_LOG)), Map.entry("просит дерево", ДелоСтрокой.вещь("mcfriend.status.asking_for_wood", Items.OAK_LOG)), Map.entry("берёт железо из сундука", ДелоСтрокой.вещь("mcfriend.status.taking_iron_from_a_chest", Items.CHEST)), Map.entry("берёт топливо из сундука", ДелоСтрокой.вещь("mcfriend.status.taking_fuel_from_a_chest", Items.CHEST)), Map.entry("просит железо", ДелоСтрокой.вещь("mcfriend.status.asking_for_iron", Items.IRON_INGOT)), Map.entry("ставит печку", ДелоСтрокой.вещь("mcfriend.status.placing_a_furnace", Items.FURNACE)), Map.entry("плавит железо", ДелоСтрокой.вещь("mcfriend.status.smelting_iron", Items.FURNACE)), Map.entry("просит вернуть", ДелоСтрокой.вещь("mcfriend.status.asking_for_his_items_back", Items.FURNACE)), Map.entry("подбирает своё у печки", ДелоСтрокой.вещь("mcfriend.status.collecting_his_items_near_the_furnace", Items.FURNACE)), Map.entry("забирает свою печку", ДелоСтрокой.вещь("mcfriend.status.picking_up_his_furnace", Items.FURNACE)), Map.entry("делает нагрудник", ДелоСтрокой.делает("mcfriend.status.crafting_a_chestplate", Items.IRON_CHESTPLATE)), Map.entry("делает поножи", ДелоСтрокой.делает("mcfriend.status.crafting_leggings", Items.IRON_LEGGINGS)), Map.entry("делает ботинки", ДелоСтрокой.делает("mcfriend.status.crafting_boots", Items.IRON_BOOTS)), Map.entry("делает шлем", ДелоСтрокой.делает("mcfriend.status.crafting_a_helmet", Items.IRON_HELMET)), Map.entry("делает щит", ДелоСтрокой.делает("mcfriend.status.crafting_a_shield", Items.SHIELD)), Map.entry("берёт блоки из сундука", ДелоСтрокой.вещь("mcfriend.status.taking_blocks_from_a_chest", Items.CHEST)), Map.entry("кладёт лишние блоки в сундук", ДелоСтрокой.вещь("mcfriend.status.storing_spare_blocks", Items.CHEST)), Map.entry("собирает саженцы", ДелоСтрокой.вещь("mcfriend.status.collecting_saplings", Items.OAK_SAPLING)), Map.entry("кладёт саженцы в сундук", ДелоСтрокой.вещь("mcfriend.status.storing_saplings", Items.CHEST)), Map.entry("берёт саженцы из сундука", ДелоСтрокой.вещь("mcfriend.status.taking_saplings_from_a_chest", Items.CHEST)), Map.entry("сажает рощу", ДелоСтрокой.вещь("mcfriend.status.planting_a_grove", Items.OAK_SAPLING)), Map.entry("идёт домой", ДелоСтрокой.вещь("mcfriend.status.going_home", Items.OAK_DOOR)), Map.entry("ждёт у входа", ДелоСтрокой.вещь("mcfriend.status.waiting_for_you_at_the_entrance", Items.TORCH)), Map.entry("в своей шахте", ДелоСтрокой.вещь("mcfriend.status.in_his_own_mine", Items.IRON_PICKAXE)), Map.entry("обморок", new Как("mcfriend.status.fainted", б -> ItemStack.EMPTY, 2)), Map.entry("без сознания", new Как("mcfriend.status.unconscious", б -> ItemStack.EMPTY, 1)));
    private static final Как ПРИКАЗ = ДелоСтрокой.вещь("mcfriend.status.carrying_out_an_order", Items.MAP);
    private static final Как НИЧЕГО = ДЕЛА.get("nothing to do");

    private ДелоСтрокой() {
    }

    private static Как вещь(String строка, Item что) {
        return new Как(строка, б -> new ItemStack((ItemConvertible)что), 0);
    }

    private static Как вЛевой(String строка) {
        return new Как(строка, б -> б.getOffHandStack().copyWithCount(1), 0);
    }

    private static Как делает(String строка, Item обычно) {
        return new Как(строка, б -> {
            ItemStack itemStack;
            Task patt0$temp = б.tasks().current();
            if (patt0$temp instanceof Мастерит) {
                Мастерит м = (Мастерит)(patt0$temp);
                itemStack = м.мастерит();
            } else {
                itemStack = ItemStack.EMPTY;
            }
            ItemStack что = itemStack;
            return что.isEmpty() ? new ItemStack((ItemConvertible)обычно) : что.copyWithCount(1);
        }, 0);
    }

    private static ItemStack брошено(BoryaEntity б) {
        ItemEntity e = б.брошеноМне();
        if (e != null && e.isAlive()) {
            return e.getStack().copyWithCount(1);
        }
        return б.getMainHandStack().copyWithCount(1);
    }

    /** Display label, independent of the selected language and the active entity. */
    public static String названиеДля(String name) {
        Как entry = ДЕЛА.get(name);
        return entry != null ? net.donila.friend.talk.Язык.uiRussian(entry.строка()) : name.isEmpty() ? net.donila.friend.talk.Язык.uiRussian(НИЧЕГО.строка())
                : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    public static java.util.Set<String> основныеСтроки() {
        var labels = new java.util.HashSet<String>();
        for (Как entry : ДЕЛА.values()) labels.add(net.donila.friend.talk.Язык.uiRussian(entry.строка()));
        labels.add(net.donila.friend.talk.Язык.uiRussian(ПРИКАЗ.строка()));
        return java.util.Set.copyOf(labels);
    }

    public static Дело из(BoryaEntity б) {
        Task дело = б.tasks().current();
        String navigation=б.surfaceNavigationActivity();
        if(!navigation.isEmpty())return new Дело(Character.toUpperCase(navigation.charAt(0))+navigation.substring(1),new ItemStack(Items.COMPASS),0);
        if (!б.ordered() && дело instanceof net.donila.friend.task.HomeIdle home && home.returningHome()) {
            String phase = дело.doing().isBlank() ? "идёт домой" : дело.doing();
            return new Дело(Character.toUpperCase(phase.charAt(0))+phase.substring(1),
                    new ItemStack(б.ведётДомойИзШахты() ? Items.COMPASS : Items.OAK_DOOR),0);
        }
        if (!б.ordered() && дело instanceof net.donila.friend.task.Pickup && "подбирает вещи с земли".equals(дело.doing()))
            return new Дело("mcfriend.status.picking_up_loose_items", new ItemStack(Items.CHEST), 0);
        if (!б.ordered() && дело instanceof net.donila.friend.task.Добывает && "подбирает добычу".equals(дело.doing()))
            return new Дело("mcfriend.status.collecting_mined_drops", new ItemStack(Items.RAW_IRON), 0);
        if (!б.ordered() && дело instanceof net.donila.friend.task.КБлоку && !дело.doing().isBlank()) {
            return new Дело("mcfriend.status.waiting_at_the_requested_spot", new ItemStack(Items.COMPASS), 0);
        }
        if (дело instanceof net.donila.friend.task.ReunionTask)
            return new Дело(б.reunion().phase()==2?"mcfriend.status.reunion_eating":"mcfriend.status.reunion_approaching",new ItemStack(net.donila.friend.item.ModItems.CATNIP),0);
        if(!б.ordered() && дело instanceof net.donila.friend.task.Строит build)
            return new Дело(build.statusKey(),new ItemStack(build.statusItem()),0);
        if(!б.ordered() && дело instanceof net.donila.friend.task.DelightKitchen kitchen)
            return new Дело(kitchen.statusKey(),new ItemStack(kitchen.statusItem()),0);
        Как как = б.ordered() ? ПРИКАЗ : (дело == null ? НИЧЕГО : ДЕЛА.get(дело.name()));
        if (как == null) {
            String имя = дело == null ? "" : дело.name();
            return new Дело(названиеДля(имя), ItemStack.EMPTY, 0);
        }
        String status = как.строка();
        if (!б.ordered() && дело != null && ("в своей шахте".equals(дело.name())
                || "добыть дерево".equals(дело.name()) || "рубит себе дерево".equals(дело.name()))) {
            String phase = дело.doing();
            if (!phase.isBlank()) status = Character.toUpperCase(phase.charAt(0)) + phase.substring(1);
        }
        return new Дело(status, как.значок().apply(б), как.особый());
    }

    private record Как(String строка, Function<BoryaEntity, ItemStack> значок, int особый) {
    }

    public record Дело(String строка, ItemStack значок, int особый) {
    }
}

