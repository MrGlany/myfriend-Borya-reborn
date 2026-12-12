package net.donila.friend.move;

import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.Set;

/** Bounded, per-companion record of failing edges, including incomplete strikes. */
public final class RouteFailureMemory<K> {
    private static final int CAPACITY = 512;
    private static final int FAILS_TO_BAN = 3;
    private static final long MEMORY_TICKS = 1200L;
    private record Entry(int times, long expires, boolean banned) {}
    private final LinkedHashMap<K, Entry> entries = new LinkedHashMap<>();
    private long previousTick = Long.MIN_VALUE;

    private void prune(long now) {
        if (now < previousTick) entries.clear();
        previousTick = now;
        entries.values().removeIf(entry -> entry.expires() <= now);
    }

    /** Returns strike count; three failures within the memory period ban the edge. */
    public int record(K key, long now) {
        prune(now);
        Entry old = entries.remove(key);
        int times = old == null ? 1 : Math.min(Integer.MAX_VALUE - 1, old.times()) + 1;
        if (entries.size() >= CAPACITY) entries.remove(entries.keySet().iterator().next());
        entries.put(key, new Entry(times, now + MEMORY_TICKS, times >= FAILS_TO_BAN || (old != null && old.banned())));
        return times;
    }

    /** A hard execution rejection invalidates the edge immediately. */
    public void reject(K key, long now) {
        prune(now);
        Entry old = entries.remove(key);
        if (entries.size() >= CAPACITY) entries.remove(entries.keySet().iterator().next());
        entries.put(key, new Entry(old == null ? 1 : Math.min(Integer.MAX_VALUE - 1, old.times()) + 1,
                now + MEMORY_TICKS, true));
    }

    public Set<K> banned(long now) {
        prune(now);
        Set<K> result = new HashSet<>();
        entries.forEach((key, entry) -> { if (entry.banned()) result.add(key); });
        return Set.copyOf(result);
    }

    public int size() { return entries.size(); }
    public void clear() { entries.clear(); previousTick = Long.MIN_VALUE; }
}
