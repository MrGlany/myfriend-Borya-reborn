/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Task;
import net.donila.friend.task.Инструменты;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.Цветы;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

public final class Ценности {
    public static final long ПЕРЕРЫВ = 1200L;
    static final long ЖДАТЬ_СВОБОДЫ = 600L;
    static final String ЗОЛОТОЕ = "золотое яблоко";
    private final Deque<Подарок> ждут = new ArrayDeque<Подарок>();
    private final Map<String, Long> фразаВ = new HashMap<String, Long>();

    public static String метка(ItemStack s) {
        if (s.isEmpty()) {
            return null;
        }
        if (s.isOf(Items.ENCHANTED_GOLDEN_APPLE)) {
            return "зачарованное яблоко";
        }
        if (s.isOf(Items.GOLDEN_APPLE)) {
            return ЗОЛОТОЕ;
        }
        if (s.isOf(Items.DIAMOND)) {
            return "алмаз";
        }
        if (s.isOf(Items.EMERALD)) {
            return "изумруд";
        }
        if (s.isOf(Items.NETHERITE_INGOT)) {
            return "незерит";
        }
        if (s.isOf(Items.TOTEM_OF_UNDYING)) {
            return "тотем";
        }
        return s.isOf(Items.ELYTRA) ? "элитры" : null;
    }

    public void подобрал(BoryaEntity who, Drops.Taken взято) {
        Поесть п;
        Task task;
        boolean яблоко;
        String метка = Ценности.метка(взято.what());
        if (метка == null || !GiftReaction.donor(who, взято.from())) {
            return;
        }
        boolean bl = яблоко = взято.what().isOf(Items.GOLDEN_APPLE) || взято.what().isOf(Items.ENCHANTED_GOLDEN_APPLE);
        if (яблоко && (who.голод().ждётОтвета() || (task = who.tasks().current()) instanceof Поесть && (п = (Поесть)task).просит())) {
            return;
        }
        long сейчас = who.getWorld().getTime();
        if (Цветы.беда(who) || Инструменты.молча(who)) {
            McFriend.LOGGER.info("Боря: ценное {} от тебя — молча, беда", метка);
            return;
        }
        if (this.наПерерыве(метка, сейчас)) {
            who.eyes().выходка(9, 1.5f);
            McFriend.LOGGER.info("Боря: ценное {} от тебя — перерыв, молча и с улыбкой", метка);
            return;
        }
        prune(who);
        if (ждут.size() >= 128) ждут.poll();
        this.ждут.add(new Подарок(взято.what().copyWithCount(1), метка, взято.from(), сейчас));
        McFriend.LOGGER.info("Боря: ценное {} от тебя — поднял, скажу", метка);
    }

    private void prune(BoryaEntity who) {
        long now = who.getWorld().getTime();
        ждут.removeIf(p -> now < p.когда() || now - p.когда() > ЖДАТЬ_СВОБОДЫ
                || наПерерыве(p.метка(), now) || !GiftReaction.donor(who, p.от()));
    }

    Подарок первый(BoryaEntity who) {
        prune(who);
        return ждут.peek();
    }

    boolean contains(BoryaEntity who, Подарок gift) {
        prune(who);
        return gift != null && ждут.contains(gift);
    }

    public void clearPending() { ждут.clear(); }

    void сказал(Подарок п, long сейчас) {
        this.ждут.remove(п);
        this.фразаВ.put(п.метка(), сейчас);
    }

    void забыть(Подарок п) {
        this.ждут.remove(п);
    }

    static Identifier вид(Подарок п) {
        return ЗОЛОТОЕ.equals(п.метка()) ? Lines.ЕДА_ЗОЛОТО : Lines.ЦЕННОЕ;
    }

    static Set<String> метки(Подарок п) {
        return ЗОЛОТОЕ.equals(п.метка()) ? Set.of() : Set.of(п.метка());
    }

    private boolean наПерерыве(String метка, long сейчас) {
        Long было = this.фразаВ.get(метка);
        return было != null && сейчас >= было && сейчас - было < ПЕРЕРЫВ;
    }

    public void безПерерыва() {
        this.фразаВ.clear();
        this.ждут.clear();
    }

    record Подарок(ItemStack вещь, String метка, PlayerEntity от, long когда) {
    }
}

