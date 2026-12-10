package net.donila.friend.entity;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;

/** Owner's food search request and acknowledgement; original save format. */
final class CompanionFoodRequest {
    private UUID owner;
    private long since;
    private boolean follow, called;
    UUID owner() { return owner; }
    long since() { return since; }
    boolean follow() { return follow; }
    boolean called() { return called; }
    boolean followingRequest() { return owner != null && follow; }
    void set(UUID who, long time, boolean followOwner) {
        owner = who; since = who == null ? 0L : time; follow = who != null && followOwner; called = false;
    }
    void call() { if (owner != null) { called = true; follow = true; } }
    void clearIfForeign(UUID currentOwner) {
        if (owner != null && !owner.equals(currentOwner)) set(null, 0L, false);
    }
    void read(NbtCompound nbt, long now) {
        double time = nbt.getDouble("НайдиЕдыС");
        if (!nbt.containsUuid("НайдиЕды") || !nbt.contains("НайдиЕдыС", net.minecraft.nbt.NbtElement.NUMBER_TYPE)
                || !Double.isFinite(time) || time < 0 || nbt.getLong("НайдиЕдыС") < 0) {
            set(null,0,false);
            return;
        }
        set(nbt.getUuid("НайдиЕды"), Math.min(now,nbt.getLong("НайдиЕдыС")), nbt.getBoolean("НайдиЕдыЗаМной"));
    }
    void write(NbtCompound nbt) {
        if (owner == null) return;
        nbt.putUuid("НайдиЕды", owner);
        nbt.putLong("НайдиЕдыС", since);
        nbt.putBoolean("НайдиЕдыЗаМной", follow);
    }
}
