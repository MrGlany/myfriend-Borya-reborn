/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.util.Identifier;

public final class Met {
    private final Map<Identifier, Integer> сколько = new LinkedHashMap<Identifier, Integer>();
    private final Set<String> сказаноРаз = new HashSet<String>();
    private final Map<Identifier, Set<String>> колода = new LinkedHashMap<Identifier, Set<String>>();
    private final Map<Identifier, String> прошлая = new LinkedHashMap<Identifier, String>();
    private boolean молчит;
    // Far above the shipped dialogue bank, but bounded for damaged/custom saves.
    private static final int MAX_TYPES = 32768, MAX_LINES = 65536, MAX_TEXT = 8192;

    public Set<String> колода(Identifier вид) {
        return this.колода.computeIfAbsent(вид, любой -> new HashSet<>());
    }

    public String прошлая(Identifier вид) {
        return this.прошлая.get(вид);
    }

    public void молчит(boolean да) {
        this.молчит = да;
    }

    public void прошлая(Identifier вид, String текст) {
        if (this.молчит) {
            return;
        }
        this.прошлая.put(вид, текст);
    }

    public int встреч(Identifier вид) {
        return this.сколько.getOrDefault(вид, 0);
    }

    public void встретил(Identifier вид) {
        if (this.молчит) {
            return;
        }
        this.сколько.merge(вид, 1, (a, b) -> a == Integer.MAX_VALUE ? a : a + 1);
    }

    public boolean сказанаРаз(Identifier вид, String текст) {
        return this.сказаноРаз.contains(Met.ключ(вид, текст));
    }

    public void сказалРаз(Identifier вид, String текст) {
        if (this.молчит) {
            return;
        }
        this.сказаноРаз.add(Met.ключ(вид, текст));
    }

    public void забыть(Identifier вид) {
        this.сколько.remove(вид);
        this.сказаноРаз.removeIf(к -> к.startsWith(String.valueOf(вид) + "|"));
        this.колода.remove(вид);
        this.прошлая.remove(вид);
    }

    public Map<Identifier, Integer> снимок() {
        return new LinkedHashMap<Identifier, Integer>(this.сколько);
    }

    private static String ключ(Identifier вид, String текст) {
        return String.valueOf(вид) + "|" + текст;
    }

    public void save(NbtCompound tag) {
        NbtCompound встречи = new NbtCompound();
        for (Map.Entry<Identifier, Integer> entry : this.сколько.entrySet()) {
            встречи.putInt(entry.getKey().toString(), entry.getValue().intValue());
        }
        NbtList раз = new NbtList();
        for (String string : this.сказаноРаз) {
            раз.add(NbtString.of((String)string));
        }
        NbtCompound nbtCompound = new NbtCompound();
        for (Map.Entry<Identifier, Set<String>> entry : this.колода.entrySet()) {
            NbtList nbtList = new NbtList();
            for (String текст : entry.getValue()) {
                nbtList.add(NbtString.of((String)текст));
            }
            nbtCompound.put(entry.getKey().toString(), (NbtElement)nbtList);
        }
        NbtCompound nbtCompound2 = new NbtCompound();
        for (Map.Entry<Identifier, String> entry : this.прошлая.entrySet()) {
            nbtCompound2.putString(entry.getKey().toString(), entry.getValue());
        }
        NbtCompound nbtCompound3 = new NbtCompound();
        nbtCompound3.put("сколько", (NbtElement)встречи);
        nbtCompound3.put("один раз", (NbtElement)раз);
        nbtCompound3.put("колода", (NbtElement)nbtCompound);
        nbtCompound3.put("прошлая", (NbtElement)nbtCompound2);
        tag.put("Встречи", (NbtElement)nbtCompound3);
    }

    public void load(NbtCompound tag) {
        this.сколько.clear();
        this.сказаноРаз.clear();
        this.колода.clear();
        this.прошлая.clear();
        this.молчит = false;
        if (!tag.contains("Встречи", NbtElement.COMPOUND_TYPE)) {
            return;
        }
        NbtCompound всё = tag.getCompound("Встречи");
        NbtCompound встречи = всё.getCompound("сколько");
        int scanned = 0;
        for (String вид : встречи.getKeys()) {
            if (++scanned > MAX_TYPES) break;
            Identifier кто = вид.length() <= MAX_TEXT ? Identifier.tryParse(вид) : null;
            if (кто == null || !встречи.contains(вид, NbtElement.NUMBER_TYPE)) continue;
            double count = встречи.getDouble(вид);
            if (Double.isFinite(count)) this.сколько.put(кто, (int)Math.max(0, Math.min(Integer.MAX_VALUE, count)));
        }
        NbtList раз = всё.getList("один раз", 8);
        for (int i = 0; i < Math.min(раз.size(), MAX_LINES); ++i) {
            String line = раз.getString(i);
            if (line.length() <= MAX_TEXT) this.сказаноРаз.add(line);
        }
        NbtCompound колоды = всё.getCompound("колода");
        scanned = 0;
        int remaining = MAX_LINES;
        for (String вид : колоды.getKeys()) {
            if (++scanned > MAX_TYPES || remaining <= 0) break;
            Identifier кто = вид.length() <= MAX_TEXT ? Identifier.tryParse(вид) : null;
            if (кто == null) continue;
            NbtList сказано = колоды.getList(вид, 8);
            int size = Math.min(сказано.size(), remaining);
            for (int i = 0; i < size; ++i) {
                String line = сказано.getString(i);
                if (line.length() <= MAX_TEXT) this.колода(кто).add(line);
            }
            remaining -= size;
        }
        NbtCompound последние = всё.getCompound("прошлая");
        scanned = 0;
        for (String вид : последние.getKeys()) {
            if (++scanned > MAX_TYPES) break;
            Identifier кто = вид.length() <= MAX_TEXT ? Identifier.tryParse(вид) : null;
            if (кто == null || !последние.contains(вид, NbtElement.STRING_TYPE)) continue;
            String line = последние.getString(вид);
            if (line.length() <= MAX_TEXT) this.прошлая.put(кто, line);
        }
    }
}

