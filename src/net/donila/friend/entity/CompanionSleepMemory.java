package net.donila.friend.entity;

import net.minecraft.nbt.NbtCompound;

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
        wokeAt = nbt.contains("РазбудилиВ") ? Math.min(nbt.getLong("РазбудилиВ"), now) : -1L;
        untilMorning = nbt.getBoolean("РазбудилиДоУтра");
        exhausted = nbt.getBoolean("РазбудилиБезСил");
        hits = Math.max(0, nbt.getInt("УдаровВоСне"));
        hitAt = nbt.contains("УдарыВоСнеС") ? Math.min(nbt.getLong("УдарыВоСнеС"), now) : -1L;
    }
    void write(NbtCompound nbt) {
        nbt.putLong("РазбудилиВ", wokeAt);
        nbt.putBoolean("РазбудилиДоУтра", untilMorning);
        nbt.putBoolean("РазбудилиБезСил", exhausted);
        nbt.putInt("УдаровВоСне", hits);
        nbt.putLong("УдарыВоСнеС", hitAt);
    }
}
