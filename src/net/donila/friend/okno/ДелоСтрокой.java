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
    private static final Map<String, Как> ДЕЛА = Map.ofEntries(Map.entry("nothing to do", ДелоСтрокой.вещь("Ничего не делает", Items.CLOCK)), Map.entry("дома", ДелоСтрокой.вещь("Дома", Items.OAK_DOOR)), Map.entry("ходить за мной", ДелоСтрокой.вещь("Идёт за тобой", Items.COMPASS)), Map.entry("строит маршрут", ДелоСтрокой.вещь("Идёт к тебе", Items.COMPASS)), Map.entry("добыть дерево", ДелоСтрокой.вещь("Рубит дерево для тебя", Items.OAK_LOG)), Map.entry("Поесть", ДелоСтрокой.вещь("Ищет, что поесть", Items.COOKED_BEEF)), Map.entry("спать", ДелоСтрокой.вещь("Спит", Items.RED_BED)), Map.entry("нести кровать", ДелоСтрокой.вещь("Несёт кровать", Items.RED_BED)), Map.entry("дерётся", ДелоСтрокой.вещь("Дерётся", Items.IRON_SWORD)), Map.entry("враг атакует", ДелоСтрокой.вещь("Прячется от врага", Items.SHIELD)), Map.entry("страх", ДелоСтрокой.вещь("Боится", Items.RABBIT_FOOT)), Map.entry("грохот", ДелоСтрокой.вещь("Испугался грохота", Items.GUNPOWDER)), Map.entry("укрыться", ДелоСтрокой.вещь("Прячется от дождя", Items.WATER_BUCKET)), Map.entry("вылез из воды", ДелоСтрокой.вещь("Вылез из воды", Items.LILY_PAD)), Map.entry("цветок", ДелоСтрокой.вЛевой("Рассматривает цветок")), Map.entry("получил", ДелоСтрокой.вЛевой("Рассматривает подарок")), Map.entry("рыба", ДелоСтрокой.вЛевой("Рассматривает рыбу")), Map.entry("отдаёт обратно", ДелоСтрокой.вЛевой("Отдаёт тебе вещь")), Map.entry("поднимает, что ты бросил", new Как("Подбирает, что ты бросил", ДелоСтрокой::брошено, 0)), Map.entry("замурован", ДелоСтрокой.вещь("Выбирается из ловушки", Items.IRON_PICKAXE)), Map.entry("уступает", ДелоСтрокой.вещь("Уступает тебе место", Items.OAK_PLANKS)), Map.entry("ворчит на тебя", ДелоСтрокой.вещь("Ворчит на тебя", Items.GOAT_HORN)), Map.entry("сказать тебе", ДелоСтрокой.вещь("Хочет тебе что-то сказать", Items.WRITABLE_BOOK)), Map.entry("издали", ДелоСтрокой.вещь("Смотрит издали", Items.SPYGLASS)), Map.entry("разобрать стройку", ДелоСтрокой.вещь("Разбирает свою стройку", Items.COBBLESTONE)), Map.entry("копает себе землю", ДелоСтрокой.вещь("Копает себе землю", Items.DIRT)), Map.entry("рубит себе дерево", ДелоСтрокой.вещь("Рубит себе дерево", Items.OAK_LOG)), Map.entry("делает топор", ДелоСтрокой.делает("Делает топор", Items.WOODEN_AXE)), Map.entry("делает кирку", ДелоСтрокой.делает("Делает кирку", Items.WOODEN_PICKAXE)), Map.entry("делает лопату", ДелоСтрокой.делает("Делает лопату", Items.WOODEN_SHOVEL)), Map.entry("делает мотыгу", ДелоСтрокой.делает("Делает мотыгу", Items.WOODEN_HOE)), Map.entry("делает меч", ДелоСтрокой.делает("Делает меч", Items.WOODEN_SWORD)), Map.entry("идёт за камнем", ДелоСтрокой.вещь("Идёт за камнем", Items.COBBLESTONE)), Map.entry("копает себе камень", ДелоСтрокой.вещь("Копает себе камень", Items.COBBLESTONE)), Map.entry("просит булыжник", ДелоСтрокой.вещь("Просит булыжник", Items.COBBLESTONE)), Map.entry("берёт булыжник из сундука", ДелоСтрокой.вещь("Берёт булыжник из сундука", Items.CHEST)), Map.entry("берёт дерево из сундука", ДелоСтрокой.вещь("Берёт дерево из сундука", Items.CHEST)), Map.entry("кладёт дерево в сундук", ДелоСтрокой.вещь("Кладёт дерево в сундук", Items.CHEST)), Map.entry("берёт инструмент из сундука", ДелоСтрокой.вещь("Берёт инструмент из сундука", Items.CHEST)), Map.entry("ставит верстак", ДелоСтрокой.вещь("Ставит верстак", Items.CRAFTING_TABLE)), Map.entry("забирает свой верстак", ДелоСтрокой.вещь("Забирает свой верстак", Items.CRAFTING_TABLE)), Map.entry("делает себе вещи", ДелоСтрокой.вещь("Делает себе вещи", Items.CRAFTING_TABLE)), Map.entry("идёт за деревом", ДелоСтрокой.вещь("Идёт за деревом", Items.OAK_LOG)), Map.entry("просит дерево", ДелоСтрокой.вещь("Просит дерево", Items.OAK_LOG)), Map.entry("берёт железо из сундука", ДелоСтрокой.вещь("Берёт железо из сундука", Items.CHEST)), Map.entry("берёт топливо из сундука", ДелоСтрокой.вещь("Берёт топливо из сундука", Items.CHEST)), Map.entry("просит железо", ДелоСтрокой.вещь("Просит железо", Items.IRON_INGOT)), Map.entry("ставит печку", ДелоСтрокой.вещь("Ставит печку", Items.FURNACE)), Map.entry("плавит железо", ДелоСтрокой.вещь("Плавит железо", Items.FURNACE)), Map.entry("просит вернуть", ДелоСтрокой.вещь("Просит вернуть своё", Items.FURNACE)), Map.entry("подбирает своё у печки", ДелоСтрокой.вещь("Подбирает своё у печки", Items.FURNACE)), Map.entry("забирает свою печку", ДелоСтрокой.вещь("Забирает свою печку", Items.FURNACE)), Map.entry("делает нагрудник", ДелоСтрокой.делает("Делает нагрудник", Items.IRON_CHESTPLATE)), Map.entry("делает поножи", ДелоСтрокой.делает("Делает поножи", Items.IRON_LEGGINGS)), Map.entry("делает ботинки", ДелоСтрокой.делает("Делает ботинки", Items.IRON_BOOTS)), Map.entry("делает шлем", ДелоСтрокой.делает("Делает шлем", Items.IRON_HELMET)), Map.entry("делает щит", ДелоСтрокой.делает("Делает щит", Items.SHIELD)), Map.entry("берёт блоки из сундука", ДелоСтрокой.вещь("Берёт блоки из сундука", Items.CHEST)), Map.entry("кладёт лишние блоки в сундук", ДелоСтрокой.вещь("Кладёт лишние блоки в сундук", Items.CHEST)), Map.entry("собирает саженцы", ДелоСтрокой.вещь("Собирает саженцы", Items.OAK_SAPLING)), Map.entry("кладёт саженцы в сундук", ДелоСтрокой.вещь("Кладёт саженцы в сундук", Items.CHEST)), Map.entry("берёт саженцы из сундука", ДелоСтрокой.вещь("Берёт саженцы из сундука", Items.CHEST)), Map.entry("сажает рощу", ДелоСтрокой.вещь("Сажает рощу", Items.OAK_SAPLING)), Map.entry("идёт домой", ДелоСтрокой.вещь("Идёт домой", Items.OAK_DOOR)), Map.entry("ждёт у входа", ДелоСтрокой.вещь("Ждёт тебя у входа", Items.TORCH)), Map.entry("в своей шахте", ДелоСтрокой.вещь("В своей шахте", Items.IRON_PICKAXE)), Map.entry("обморок", new Как("В обмороке", б -> ItemStack.EMPTY, 2)), Map.entry("без сознания", new Как("Без сознания", б -> ItemStack.EMPTY, 1)));
    private static final Как ПРИКАЗ = ДелоСтрокой.вещь("Выполняет приказ", Items.MAP);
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
        return entry != null ? entry.строка() : name.isEmpty() ? НИЧЕГО.строка()
                : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    public static java.util.Set<String> основныеСтроки() {
        var labels = new java.util.HashSet<String>();
        for (Как entry : ДЕЛА.values()) labels.add(entry.строка());
        labels.add(ПРИКАЗ.строка());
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
            return new Дело("Подбирает вещи с земли", new ItemStack(Items.CHEST), 0);
        if (!б.ordered() && дело instanceof net.donila.friend.task.Добывает && "подбирает добычу".equals(дело.doing()))
            return new Дело("Подбирает добычу", new ItemStack(Items.RAW_IRON), 0);
        if (!б.ordered() && дело instanceof net.donila.friend.task.КБлоку && !дело.doing().isBlank()) {
            return new Дело("Ждёт у указанного места", new ItemStack(Items.COMPASS), 0);
        }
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

