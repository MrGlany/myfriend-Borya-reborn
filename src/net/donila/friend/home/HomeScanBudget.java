package net.donila.friend.home;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;

/** Fair server-tick quota. Participants are weakly held and inactive entries expire. */
final class HomeScanBudget<T> {
    private static final int SLICES_PER_TICK = 2;
    private static final class Entry<T> {
        final WeakReference<T> owner;
        int seen, granted;
        boolean hasGrant;
        Entry(T owner, int tick) { this.owner = new WeakReference<>(owner); seen = tick; }
    }
    private final ArrayDeque<Entry<T>> queue = new ArrayDeque<>();
    private int tick, used;
    private boolean started;

    boolean allow(T owner, int now) {
        if (!started || now != tick) {
            started = true; tick = now; used = 0;
            queue.removeIf(e -> e.owner.get() == null || now - e.seen > 2 || now - e.seen < 0);
        }
        Entry<T> entry = null;
        for (Entry<T> e : queue) if (e.owner.get() == owner) { entry = e; break; }
        if (entry == null) { entry = new Entry<>(owner, now); queue.addLast(entry); }
        entry.seen = now;
        if (used >= SLICES_PER_TICK || queue.peekFirst() != entry || entry.hasGrant && entry.granted == now) return false;
        entry.granted = now; entry.hasGrant = true;
        queue.removeFirst();
        queue.addLast(entry);
        used++;
        return true;
    }

    void release(T owner) { queue.removeIf(e -> e.owner.get() == null || e.owner.get() == owner); }
}
