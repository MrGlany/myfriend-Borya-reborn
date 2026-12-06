package net.donila.friend.task;

import java.util.IdentityHashMap;
import java.util.Map;

/** Retry deadlines belong to one scheduler and one task instance, not the entity globally. */
final class TaskBackoff<T> {
    private final Map<T, Long> retryAt = new IdentityHashMap<>();
    private long tick;

    void advance() {
        ++tick;
    }

    boolean available(T task) {
        Long deadline = retryAt.get(task);
        if (deadline == null) return true;
        if (tick < deadline) return false;
        retryAt.remove(task);
        return true;
    }

    void failed(T task, int delay) {
        if (delay < 1) throw new IllegalArgumentException("delay");
        retryAt.put(task, tick + delay);
    }
}
