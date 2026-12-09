/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.diary;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.donila.friend.diary.Trifles;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

public final class Diary {
    public static final long СУТКИ = 24000L;
    private static final Map<String, Класс> КЛАССЫ = new ConcurrentHashMap<String, Класс>();
    private Supplier<Обстановка> обстановка = () -> Обстановка.НЕ_ЗНАЕМ;
    private final Deque<Entry> entries = new ArrayDeque<Entry>();
    private long nextId = 1L;
    private final Trifles мелочи = new Trifles();
    private Обстановка обстановкаМелочей = Обстановка.НЕ_ЗНАЕМ;

    public static void класс(String what, Класс класс) {
        КЛАССЫ.put(what, класс);
    }

    public static Класс классСобытия(String what) {
        return КЛАССЫ.getOrDefault(what, Класс.ПРОЧЕЕ);
    }

    public static long life(String what) {
        return Diary.классСобытия((String)what).срок;
    }

    public void обстановка(Supplier<Обстановка> откуда) {
        this.обстановка = откуда;
    }

    private Обстановка сейчас() {
        try {
            Обстановка о = this.обстановка.get();
            return о == null ? Обстановка.НЕ_ЗНАЕМ : о;
        }
        catch (RuntimeException беда) {
            return Обстановка.НЕ_ЗНАЕМ;
        }
    }

    public void write(long now, String what, String detail, String thing, int count, String chapter) {
        this.write(now, what, detail, thing, count, chapter, "");
    }

    public void write(long now, String what, String detail, String thing, int count, String chapter, String why) {
        this.write(now, what, detail, thing, count, chapter, why, "");
    }

    public void write(long now, String what, String detail, String thing, int count, String chapter, String why, String whom) {
        this.сводка();
        Обстановка о = this.сейчас();
        this.entries.addLast(new Entry(this.nextId++, now, what, detail == null ? "" : detail, thing == null ? "" : thing, Math.max(1, count), chapter == null ? "" : chapter, why == null ? "" : why, whom == null ? "" : whom, о.где(), о.когда()));
        this.forget(now);
    }

    public void write(long now, String what, String detail, String thing, String chapter) {
        this.write(now, what, detail, thing, 1, chapter);
    }

    public void мелочь(long now, String что, String про, String глава) {
        if (this.мелочи.начало() >= 0L && (now < this.мелочи.начало()
                || now - this.мелочи.начало() >= Trifles.ПОТОЛОК)) {
            this.сводка();
            // Continuous routine activity must age out the journal even when no
            // ordinary write()/all() call occurs for many in-game days.
            this.forget(now);
        }
        if (this.мелочи.начало() < 0L) {
            this.обстановкаМелочей = this.сейчас();
        }
        this.мелочи.тик(now, что, про, глава);
    }

    public void сводка() {
        long начало = this.мелочи.начало();
        String глава = this.мелочи.глава();
        String строка = this.мелочи.сжать();
        if (строка != null) {
            this.entries.addLast(new Entry(this.nextId++, начало, "мелочи", строка, "", 1, глава, "", "", this.обстановкаМелочей.где(), this.обстановкаМелочей.когда()));
        }
    }

    public boolean drop(long id) {
        return this.entries.removeIf(entry -> entry.id() == id);
    }

    public boolean happened(long now, String what, long within) {
        return this.times(now, what, within) > 0;
    }

    public boolean happened(long now, String what, long within, Predicate<Entry> fits) {
        return this.times(now, what, within, fits) > 0;
    }

    public int times(long now, String what, long within) {
        return this.times(now, what, within, entry -> true);
    }

    public int times(long now, String what, long within, Predicate<Entry> fits) {
        if (within > Diary.life(what)) {
            throw new IllegalArgumentException("спросили про «" + what + "» за " + within + " тиков, а журнал помнит его " + Diary.life(what) + ". Ответ был бы враньём — удлини память события");
        }
        long since = now - within;
        int count = 0;
        for (Entry entry : this.entries) {
            if (entry.when() > now || entry.when() < since || !entry.what().equals(what) || !fits.test(entry)) continue;
            ++count;
        }
        return count;
    }

    public int amount(long now, String what, long within) {
        long since = now - within;
        int sum = 0;
        for (Entry entry : this.entries) {
            if (entry.when() > now || entry.when() < since || !entry.what().equals(what)) continue;
            if (entry.count() >= Integer.MAX_VALUE - sum) return Integer.MAX_VALUE;
            sum += entry.count();
        }
        return sum;
    }

    public Entry last(String what) {
        Entry found = null;
        for (Entry entry : this.entries) {
            if (!entry.what().equals(what)) continue;
            found = entry;
        }
        return found;
    }

    public List<Entry> all(long now) {
        this.forget(now);
        ArrayList<Entry> out = new ArrayList<Entry>(this.entries);
        Collections.reverse(out);
        return out;
    }

    public void forget(long now) {
        this.entries.removeIf(entry -> entry.when() > now || (double)now - entry.when() > Diary.life(entry.what()));
    }

    public boolean isEmpty() {
        return this.entries.isEmpty();
    }

    public void save(NbtCompound tag) {
        if (this.entries.isEmpty()) {
            return;
        }
        NbtList list = new NbtList();
        for (Entry entry : this.entries) {
            NbtCompound one = new NbtCompound();
            one.putLong("номер", entry.id());
            one.putLong("когда", entry.when());
            one.putString("что", entry.what());
            if (!entry.detail().isEmpty()) {
                one.putString("с", entry.detail());
            }
            if (!entry.thing().isEmpty()) {
                one.putString("вещь", entry.thing());
            }
            if (entry.count() > 1) {
                one.putInt("сколько", entry.count());
            }
            if (!entry.chapter().isEmpty()) {
                one.putString("дело", entry.chapter());
            }
            if (!entry.why().isEmpty()) {
                one.putString("почему", entry.why());
            }
            if (!entry.whom().isEmpty()) {
                one.putString("кому", entry.whom());
            }
            if (!entry.place().isEmpty()) {
                one.putString("где", entry.place());
            }
            if (!entry.daytime().isEmpty()) {
                // Отдельный ключ: раньше «пора суток» писалась в тот же
                // «когда», что и тик события, и затирала long. После
                // перезапуска все записи читались с when = 0 и журнал
                // вычищался как устаревший.
                one.putString("пора", entry.daytime());
            }
            list.add(one);
        }
        tag.put("Журнал", (NbtElement)list);
    }

    public void load(NbtCompound tag) {
        this.entries.clear();
        this.nextId = 1L;
        this.мелочи.clear();
        this.обстановкаМелочей = Обстановка.НЕ_ЗНАЕМ;
        java.util.HashSet<Long> ids = new java.util.HashSet<>();
        if (!tag.contains("Журнал")) {
            return;
        }
        NbtList list = tag.getList("Журнал", 10);
        for (int i = 0; i < list.size(); ++i) {
            NbtCompound one = list.getCompound(i);
            long id = one.getLong("номер");
            if (id <= 0L || id >= Long.MAX_VALUE - Integer.MAX_VALUE || !ids.add(id) || one.getString("что").isEmpty()) continue;
            // «пора» — новый ключ. У старых сохранений её может не быть,
            // тогда пробуем прежний «когда» (он там был строкой).
            String пора = one.contains("пора") ? one.getString("пора") : one.getString("когда");
            this.entries.addLast(new Entry(id, one.getLong("когда"), one.getString("что"), one.getString("с"), one.getString("вещь"), Math.max(1, one.getInt("сколько")), one.getString("дело"), one.getString("почему"), one.getString("кому"), one.getString("где"), пора));
            if (id < this.nextId) continue;
            this.nextId = id + 1L;
        }
    }

    static {
        КЛАССЫ.put("мелочи", Класс.ВПЕЧАТЛЕНИЯ);
    }

    public record Обстановка(String где, String когда) {
        public static final Обстановка НЕ_ЗНАЕМ = new Обстановка("", "");
    }

    public static enum Класс {
        ПРОЧЕЕ("прочее", 24000L),
        ТЫ_И_ОН("ты и он", 24000L),
        ВПЕЧАТЛЕНИЯ("впечатления", 24000L),
        ОПАСНОСТЬ("опасность", 24000L);

        public final String имя;
        public final long срок;

        private Класс(String имя, long срок) {
            if (срок > 24000L) {
                throw new IllegalArgumentException("«" + имя + "» помнит дольше суток, а можно не больше одного дня");
            }
            this.имя = имя;
            this.срок = срок;
        }
    }

    public record Entry(long id, long when, String what, String detail, String thing, int count, String chapter, String why, String whom, String place, String daytime) {
    }
}

