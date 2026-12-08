package net.donila.friend.debug;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Objects;

/** Conditional undo for replay-owned changes, independent of the Minecraft world. */
final class ReplayChanges<K,V> {
    interface Access<K,V> {
        V read(K key);
        boolean write(K key, V expected, V next);
    }
    private record Change<V>(V original, V current) {}
    private final Map<K,Change<V>> changes = new HashMap<>();
    private final Set<K> conflicts = new HashSet<>();

    boolean apply(Access<K,V> access, K key, V expected, V next) {
        if (conflicts.contains(key)) return false;
        V actual = access.read(key);
        Change<V> existing = changes.get(key);
        if (actual == null || !Objects.equals(actual, expected)
                || existing != null && !Objects.equals(existing.current(), actual)) {
            conflicts.add(key);
            return false;
        }
        if (Objects.equals(actual, next)) return false;
        if (!access.write(key, actual, next)) {
            conflicts.add(key);
            return false;
        }
        V original = existing == null ? actual : existing.original();
        if (Objects.equals(original, next)) changes.remove(key);
        else changes.put(key, new Change<>(original, next));
        return true;
    }

    int restore(Access<K,V> access) {
        int skipped = 0;
        for (var entry : changes.entrySet()) {
            K key = entry.getKey();
            Change<V> change = entry.getValue();
            if (conflicts.contains(key) || !Objects.equals(access.read(key), change.current())
                    || !access.write(key, change.current(), change.original())) skipped++;
        }
        changes.clear();
        conflicts.clear();
        return skipped;
    }
}
