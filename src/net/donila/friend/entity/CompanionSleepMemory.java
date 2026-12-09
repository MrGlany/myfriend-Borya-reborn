package net.donila.friend.entity;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

/** Sleep interruptions, persisted independently of sleep task implementation. */
final class CompanionSleepMemory {
    private static final long HIT_WINDOW = 2400L;
    private long wokeAt = -1L, hitAt = -1L;
    private boolean untilMorning, exhausted;
    private int hits;

    long wokeAt() { return wokeAt; }
    boolean untilMorning() { return untilMorning; }
    boolean exhausted() { return exhausted; }
    void wake(long time, boolean morning, boolean tired) {
        wokeAt = time; untilMorning = morning; exhausted = tired;
    }
    void forgetWake() { wake(-1L, false, false); }
    int hit(long now) {
        if (hitAt < 0 || now < hitAt || now - hitAt > HIT_WINDOW) {
            hits = 0; hitAt = now;
        }
        if (hits < Integer.MAX_VALUE) hits++;
        return hits;
    }
    void forgetHits() { hits = 0; hitAt = -1L; }
    void read(NbtCompound nbt, long now) {
        long wake = timestamp(nbt, "РазбудилиВ");
        wokeAt = wake < 0 ? -1L : Math.min(wake, now);
        untilMorning = wokeAt >= 0 && nbt.getBoolean("РазбудилиДоУтра");
        exhausted = wokeAt >= 0 && nbt.getBoolean("РазбудилиБезСил");
        hitAt = timestamp(nbt, "УдарыВоСнеС");
        double count = nbt.getDouble("УдаровВоСне");
        if (hitAt < 0 || hitAt > now || now - hitAt > HIT_WINDOW
                || !nbt.contains("УдаровВоСне", NbtElement.NUMBER_TYPE)
                || !Double.isFinite(count) || count < 1) {
            forgetHits();
        } else {
            hits = (int)Math.min(count, Integer.MAX_VALUE);
        }
    }

    private static long timestamp(NbtCompound nbt, String key) {
        if (!nbt.contains(key, NbtElement.NUMBER_TYPE)) return -1L;
        double value = nbt.getDouble(key);
        return Double.isFinite(value) && value >= 0 ? nbt.getLong(key) : -1L;
    }
    void write(NbtCompound nbt) {
        nbt.putLong("РазбудилиВ", wokeAt);
        nbt.putBoolean("РазбудилиДоУтра", untilMorning);
        nbt.putBoolean("РазбудилиБезСил", exhausted);
        nbt.putInt("УдаровВоСне", hits);
        nbt.putLong("УдарыВоСнеС", hitAt);
    }
}
