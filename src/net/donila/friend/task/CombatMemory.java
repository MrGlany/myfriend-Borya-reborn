package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Transient fight attribution; one instance per server world, no entity references. */
final class CombatMemory {
    static final long EXPIRY = 1200;
    record Credit(UUID companion, UUID owner) {}

    private static final class Entry {
        long touched;
        Credit credit;
        boolean dead;
        final Map<UUID, Float> damage = new HashMap<>();
    }

    private final Map<UUID, Entry> fights = new HashMap<>();
    private final Map<UUID, Long> creepers = new HashMap<>();

    private Entry entry(UUID mob, long now) {
        Entry entry = fights.computeIfAbsent(mob, ignored -> new Entry());
        if (now < entry.touched || now - entry.touched > EXPIRY) {
            entry = new Entry();
            fights.put(mob, entry);
        }
        entry.touched = now;
        return entry;
    }

    void playerHit(UUID mob, UUID player, float amount, long now) {
        if (!Float.isFinite(amount) || amount <= 0) return;
        Entry entry = entry(mob, now);
        if (!entry.dead) entry.damage.merge(player, amount, Float::sum);
    }

    void companionHit(UUID mob, UUID companion, UUID owner, long now) {
        Entry entry = entry(mob, now);
        if (!entry.dead) entry.credit = new Credit(companion, owner);
    }

    float damage(UUID mob, UUID player, long now) {
        Entry entry = fights.get(mob);
        return entry == null || player == null || now < entry.touched || now - entry.touched > EXPIRY
                ? 0 : entry.damage.getOrDefault(player, 0f);
    }

    Credit death(UUID mob, long now) {
        Entry entry = entry(mob, now);
        if (entry.dead) return null;
        entry.dead = true;
        Credit credit = entry.credit;
        entry.credit = null;
        return credit;
    }

    void creeper(UUID mob, long now) { creepers.put(mob, now); }

    boolean expectedExplosion(UUID mob, long now) {
        Long then = creepers.get(mob);
        return then != null && now >= then && now - then <= 100;
    }

    void expire(long now) {
        fights.values().removeIf(entry -> now < entry.touched || now - entry.touched > EXPIRY);
        creepers.values().removeIf(then -> now < then || now - then > 200);
    }

    void forget(UUID mob) { fights.remove(mob); }
}
