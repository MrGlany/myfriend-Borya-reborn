package net.donila.friend.entity;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.donila.friend.drop.Drops;
import net.minecraft.entity.ItemEntity;

/** Short-lived pickup requests and bounded event history; per companion. */
final class CompanionPickupMemory {
    private static final int HISTORY_LIMIT = 32, INTERVAL = 10;
    private final Map<String, BoryaEntity.Хочет> requests = new HashMap<>();
    private final ArrayDeque<BoryaEntity.Подобрал> history = new ArrayDeque<>();
    private BoryaEntity.Подобрал last;
    private int elapsed;

    boolean due() {
        if (++elapsed < INTERVAL) return false;
        elapsed = 0;
        return true;
    }
    void record(Drops.Taken taken, long now) {
        last = new BoryaEntity.Подобрал(taken.what().copy(), taken.from(), now, now - taken.возраст(), taken.entityId());
        history.addLast(last);
        if (history.size() > HISTORY_LIMIT) history.removeFirst();
    }
    BoryaEntity.Подобрал last() { return last; }
    Collection<BoryaEntity.Подобрал> history() { return Collections.unmodifiableCollection(history); }
    void want(String reason, Predicate<ItemEntity> predicate, long until) { requests.put(reason, new BoryaEntity.Хочет(predicate, until)); }
    void cancel(String reason) { requests.remove(reason); }
    boolean wants(ItemEntity item, long now) {
        requests.values().removeIf(request -> request.до() < now);
        for (BoryaEntity.Хочет request : requests.values()) if (request.что().test(item)) return true;
        return false;
    }
    boolean wantsReturn(ItemEntity item, long now) {
        BoryaEntity.Хочет request = requests.get("обратно");
        return request != null && request.до() >= now && request.что().test(item);
    }
    void clear() { requests.clear(); history.clear(); last = null; elapsed = 0; }
}
