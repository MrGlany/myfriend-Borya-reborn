/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Drops;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Afar;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fallen;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Grumble;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Tell;
import net.donila.friend.task.Блоки;
import net.donila.friend.task.Замурован;
import net.donila.friend.task.УВхода;
import net.donila.friend.task.Уступает;
import net.donila.friend.task.Цветок;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public final class Цветы {
    public static final int ОБЫЧНЫХ = 10;
    public static final int ОСОБЫХ = 3;
    public static final long ПАУЗА = 1200L;
    /** Не чаще одного очка дружбы за полминуты — иначе 5 цветов заполняют шкалу сразу. */
    public static final long ОЧКО_ПАУЗА = 600L;

    /**
     * Пауза между очками дружбы за цветы. «Щедрый» и открытое сердце
     * сокращают её вдвое — раньше они ускоряли только реплики, и игрок
     * с прокачкой «подарки вдвое чаще» не видел ни одного лишнего очка.
     */
    public static long очкоПауза() {
        long пауза = ОЧКО_ПАУЗА;
        if (BoryaSkills.есть(BoryaSkills.ПОДАРКИ)) {
            пауза /= 2L;
        }
        if (BranchPerks.есть("friend", "heart_4")) {
            пауза /= 2L;
        }
        return Math.max(100L, пауза);
    }

    /**
     * Пауза между повторами цветочных реплик, когда все обычные уже сказаны.
     * «Щедрый» и открытое сердце сокращают её вдвое.
     */
    public static long повтор() {
        long пауза = 6000L;
        if (BoryaSkills.есть(BoryaSkills.ПОДАРКИ)) {
            пауза /= 2L;
        }
        if (BranchPerks.есть("friend", "heart_4")) {
            пауза /= 2L;
        }
        return Math.max(600L, пауза);
    }

    /** Прокачка «Дружба»: чем ближе Боря, тем чаще дарит цветы и говорит. */
    public static long пауза() {
        // First three hearts affect the actual flower reaction cadence.
        // Heart IV halves the cooldown; V increases respect from a gift.
        int rank=0;
        for(int i=1;i<=3;i++)if(BranchPerks.есть("friend","heart_"+i))rank++;
        long пауза = switch(rank){case 1->1100L;case 2->1000L;case 3->800L;default->ПАУЗА;};
        if (net.donila.friend.skills.BoryaSkills.есть(net.donila.friend.skills.BoryaSkills.ПОДАРКИ)) {
            пауза /= 2L;
        }
        if (BranchPerks.есть("friend", "heart_4")) {
            пауза /= 2L;
        }
        return пауза;
    }
    public static final int ВМЕСТЕ = 30;
    static final long ЖДЁТ = 300L;
    public static final float ЛИЦО_СЕКУНД = 1.5f;
    private static final double РЯДОМ = 10.0;
    static final long НА_ХОДУ_ЖДЁТ = 200L;
    private final List<Подарок> ждут = new ArrayList<Подарок>();
    private int сказано;
    private final Map<Identifier, Integer> особые = new HashMap<Identifier, Integer>();
    private long фразаВ = -4611686018427387904L;
    private long очкоКогда = -4611686018427387904L;

    public int сказано() {
        return this.сказано;
    }

    public void сказано(int сколько) {
        this.сказано = сколько;
    }

    public int особых(String имя) {
        return this.особые.getOrDefault(Lines.цветок(имя), 0);
    }

    public void особых(String имя, int сколько) {
        this.особые.put(Lines.цветок(имя), сколько);
    }

    public void безПаузы() {
        this.фразаВ = -4611686018427387904L;
    }

    public static Identifier вид(ItemStack что) {
        Identifier имя = Registries.ITEM.getId(что.getItem());
        if (!"minecraft".equals(имя.getNamespace())) {
            return null;
        }
        String путь = имя.getPath();
        return Lines.ЦВЕТЫ_ОБЫЧНЫЕ.contains(путь) || Lines.ЦВЕТЫ_ОСОБЫЕ.contains(путь) ? Lines.цветок(путь) : null;
    }

    private static String имя(Identifier вид) {
        return вид.getPath().substring("flower_".length());
    }

    private static boolean особый(Identifier вид) {
        return Lines.ЦВЕТЫ_ОСОБЫЕ.contains(Цветы.имя(вид));
    }

    private boolean кончились(Identifier вид) {
        if (Цветы.особый(вид)) {
            return this.особые.getOrDefault(вид, 0) >= 3;
        }
        // Обычные цветы больше не заканчиваются: после десяти реплик Боря
        // повторяет их редко (см. выбрать), а не молчит до конца мира.
        return false;
    }

    public static int лицо(Identifier вид) {
        return switch (Цветы.имя(вид)) {
            case "wither_rose" -> 16;
            case "torchflower" -> 6;
            default -> 9;
        };
    }

    static boolean свободен(BoryaEntity who) {
        Task дело = who.tasks().current();
        return !who.isTouchingWater() && (дело == null || дело instanceof NothingToDo || дело instanceof HomeIdle || дело instanceof УВхода || дело instanceof Pickup || дело instanceof Tell || дело instanceof Afar || дело instanceof Цветок || дело instanceof Блоки || Follow.стоитСТобой(who));
    }

    static boolean беда(BoryaEntity who) {
        Task дело = who.tasks().current();
        return who.isSleeping() || who.злится() || дело instanceof Foe || дело instanceof Fight || дело instanceof Boom || дело instanceof Faint || дело instanceof Fallen || дело instanceof Fear || дело instanceof Замурован || дело instanceof Sleep;
    }

    public void подобрал(BoryaEntity who, Drops.Taken взято) {
        Identifier вид = Цветы.вид(взято.what());
        if (вид == null || !GiftReaction.ownerDonor(who, взято.from())) return;
        if (who.плохоОтносится()) {
            Remark.сказать(who, Lines.ОТНОШЕНИЯ_ПЛОХО, null);
            return;
        }
        who.уважить(BranchPerks.есть("friend", "heart_5") ? 0.4f : 0.2f);
        Toss.take(who.bag(), взято.what(), взято.what().getCount());
        long сейчас = who.getWorld().getTime();
        ждёт(who);
        // Пять цветов подряд больше не дают пять очков за секунды.
        if (сейчас - this.очкоКогда >= Цветы.очкоПауза()) {
            BranchPoints.заработать(who, "friend", 1);
            this.очкоКогда = сейчас;
        }
        Task дело = who.tasks().current();
        if (Цветы.беда(who)) {
            who.met().встретил(вид);
            McFriend.LOGGER.info("Боря: цветок {} молча, беда: {}", Цветы.имя(вид), (дело == null ? "-" : дело.name()));
            return;
        }
        if (дело instanceof Follow && !Цветы.свободен(who) && сейчас - this.фразаВ >= Цветы.пауза() && !this.кончились(вид)) {
            who.eyes().выходка(Цветы.лицо(вид), 1.5f);
            enqueue(new Подарок(взято.what().copyWithCount(1), вид, сейчас - (long)взято.возраст(), сейчас, взято.from(), сейчас + 200L));
            McFriend.LOGGER.info("Боря: цветок {} на ходу: улыбка, встанете за 10 с — фраза", Цветы.имя(вид));
            return;
        }
        if (сейчас - this.фразаВ < Цветы.пауза() || this.кончились(вид) || !Цветы.свободен(who) && !(дело instanceof Grumble) && !(дело instanceof Уступает)) {
            who.met().встретил(вид);
            who.eyes().выходка(Цветы.лицо(вид), 1.5f);
            McFriend.LOGGER.info("Боря: цветок {} молча, лицом: {}", Цветы.имя(вид), (дело == null ? "-" : дело.name()));
            return;
        }
        enqueue(new Подарок(взято.what().copyWithCount(1), вид, сейчас - (long)взято.возраст(), сейчас, взято.from(), сейчас + 300L));
        McFriend.LOGGER.info("Боря: цветок {} ждёт фразы", Цветы.имя(вид));
    }

    private void enqueue(Подарок gift) {
        if (ждут.size() >= 128) ждут.remove(0);
        ждут.add(gift);
    }

    boolean ждёт(BoryaEntity who) {
        long now = who.getWorld().getTime();
        this.ждут.removeIf(п -> now < п.взял() || now > п.до()
                || !GiftReaction.ownerDonor(who, п.от()));
        return !this.ждут.isEmpty();
    }

    boolean contains(BoryaEntity who, Подарок gift) {
        return ждёт(who) && gift != null && ждут.contains(gift);
    }

    private static boolean sameBatch(Подарок first, Подарок gift) {
        return first.от().getUuid().equals(gift.от().getUuid())
                && Math.abs(first.брошен() - gift.брошен()) <= ВМЕСТЕ;
    }

    void forgetBatch(Подарок first) {
        if (first != null) ждут.removeIf(gift -> sameBatch(first, gift));
    }

    Подарок первый() {
        return this.ждут.get(0);
    }

    public void забыть() {
        this.ждут.clear();
    }

    Выбор выбрать(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        if (!ждёт(who)) return null;
        Подарок первый = this.первый();
        LinkedHashSet<Identifier> виды = new LinkedHashSet<Identifier>();
        for (Подарок п : this.ждут) {
            if (!sameBatch(первый, п)) continue;
            виды.add(п.вид());
        }
        for (ItemEntity лежит : who.getWorld().getEntitiesByClass(ItemEntity.class, who.getBoundingBox().expand(10.0), e -> GiftReaction.ownerDrop(who, e)
                && e.getOwner() instanceof PlayerEntity donor && donor.getUuid().equals(первый.от().getUuid()))) {
            Identifier вид = Цветы.вид(лежит.getStack());
            if (вид == null || Math.abs(сейчас - (long)лежит.getItemAge() - первый.брошен()) > 30L) continue;
            виды.add(вид);
        }
        for (Identifier вид : виды) {
            if (!Цветы.особый(вид) || this.кончились(вид)) continue;
            return new Выбор(вид, Set.of("раз " + (this.особые.getOrDefault(вид, 0) + 1)), new ItemStack((ItemConvertible)Registries.ITEM.get(Identifier.ofVanilla((String)Цветы.имя(вид)))));
        }
        if (this.сказано >= 10) {
            // Все обычные цветы уже показаны по разу. Раньше Боря после этого
            // замолкал навсегда — и «Щедрый» («подарки вдвое чаще») не давал
            // ничего. Теперь редкий повтор: раз в пять минут, со скидкой.
            if (сейчас - this.фразаВ < Цветы.повтор()) {
                return null;
            }
            return new Выбор(первый.вид(), Set.of("снова"), первый.что());
        }
        if (виды.size() > 1) {
            return new Выбор(Lines.ЦВЕТЫ_РАЗНЫЕ, Set.of(), первый.что());
        }
        Identifier вид = первый.вид();
        if (Цветы.особый(вид)) {
            return null;
        }
        return new Выбор(вид, who.met().встреч(вид) == 0 ? Set.of("первый такой") : Set.of(), первый.что());
    }

    void сказал(BoryaEntity who, Выбор выбор) {
        this.фразаВ = who.getWorld().getTime();
        if (Цветы.особый(выбор.вид())) {
            this.особые.merge(выбор.вид(), 1, Integer::sum);
        } else {
            if (this.сказано < Integer.MAX_VALUE) ++this.сказано;
        }
        Подарок first = this.первый();
        for (Подарок п : this.ждут) {
            if (sameBatch(first, п)) who.met().встретил(п.вид());
        }
        McFriend.LOGGER.info("Боря: цветок, фраза из {}: обычных {} из {}, особые {}", new Object[]{выбор.вид().getPath(), this.сказано, 10, this.особые});
        forgetBatch(first);
    }

    public void save(NbtCompound tag) {
        NbtCompound ц = new NbtCompound();
        NbtCompound о = new NbtCompound();
        ц.putInt("Сказано", this.сказано);
        ц.putLong("ФразаВ", this.фразаВ);
        ц.putLong("ОчкоКогда", this.очкоКогда);
        for (Map.Entry<Identifier, Integer> одно : this.особые.entrySet()) {
            о.putInt(одно.getKey().toString(), одно.getValue().intValue());
        }
        ц.put("Особые", (NbtElement)о);
        tag.put("Цветы", (NbtElement)ц);
    }

    public void load(NbtCompound tag) {
        забыть();
        NbtCompound ц = tag.getCompound("Цветы");
        NbtCompound о = ц.getCompound("Особые");
        this.сказано = Math.max(0, ц.getInt("Сказано"));
        this.фразаВ = ц.contains("ФразаВ") ? ц.getLong("ФразаВ") : -4611686018427387904L;
        this.очкоКогда = ц.contains("ОчкоКогда") ? ц.getLong("ОчкоКогда") : -4611686018427387904L;
        this.особые.clear();
        for (String ключ : о.getKeys()) {
            Identifier вид = Identifier.tryParse((String)ключ);
            if (вид == null || !вид.getPath().startsWith("flower_") || !особый(вид)) continue;
            this.особые.put(вид, Math.max(0, Math.min(3, о.getInt(ключ))));
        }
    }

    record Подарок(ItemStack что, Identifier вид, long брошен, long взял, PlayerEntity от, long до) {
    }

    record Выбор(Identifier вид, Set<String> есть, ItemStack вРуке) {
    }
}

