package net.donila.friend.entity;

import java.util.Arrays;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;

/** Transient anger causes and persistent sulking target; legacy NBT keys unchanged. */
final class CompanionGrievances {
    enum Cause { WALL, MINING, WATER, FURNACE }
    private static final long MAX_RESTORE_TICKS = 1200L;
    private long angryUntil = -1L, sulkUntil = -1L;
    private final long[] causes = new long[Cause.values().length];
    private UUID target;

    CompanionGrievances() { Arrays.fill(causes, -1L); }
    long until() { return angryUntil; }
    void until(long time) { angryUntil = time; }
    boolean angry(long now) { return now < angryUntil; }
    void anger(Cause cause, long time) { angryUntil = time; causes[cause.ordinal()] = time; }
    boolean angryAt(Cause cause, long now) { return angry(now) && angryUntil == causes[cause.ordinal()]; }
    void sulk(UUID who, long time) { target = who; sulkUntil = time; }
    UUID target(long now) { return now < sulkUntil ? target : null; }

    void read(NbtCompound nbt, long now) {
        angryUntil = nbt.contains("ОбиделсяДо") ? Math.min(nbt.getLong("ОбиделсяДо"), now + MAX_RESTORE_TICKS) : -1L;
        Arrays.fill(causes, -1L);
        if (nbt.getBoolean("ОбидаЗаСтену")) causes[Cause.WALL.ordinal()] = angryUntil;
        target = nbt.containsUuid("ДуетсяНа") ? nbt.getUuid("ДуетсяНа") : null;
        sulkUntil = nbt.contains("ДуетсяДо") ? Math.min(nbt.getLong("ДуетсяДо"), now + MAX_RESTORE_TICKS) : -1L;
    }

    void write(NbtCompound nbt) {
        nbt.putLong("ОбиделсяДо", angryUntil);
        nbt.putBoolean("ОбидаЗаСтену", angryUntil == causes[Cause.WALL.ordinal()]);
        if (target != null) { nbt.putUuid("ДуетсяНа", target); nbt.putLong("ДуетсяДо", sulkUntil); }
    }
}
