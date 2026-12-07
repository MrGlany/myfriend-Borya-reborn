package net.donila.friend.okno;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

/** Membership scans share the global window budget; animation snapshots still run every tick. */
final class WindowNearbyEntities {
    private List<Entity> selected = List.of();
    private World world;
    private long refreshed = Long.MIN_VALUE;

    void refresh(BoryaEntity who, boolean visibilityReady) {
        long time = who.getWorld().getTime();
        if (!visibilityReady) { clear(); return; }
        if (world == who.getWorld() && time >= refreshed && time - refreshed < 5L) return;
        world = who.getWorld();
        refreshed = time;
        selected = ОкноБориСущества.select(who);
    }

    ОкноБориСущества snapshot(BoryaEntity who) {
        if (who.getWorld() != world) { clear(); return new ОкноБориСущества(List.of()); }
        return ОкноБориСущества.snapshot(who, selected);
    }

    void clear() { selected = List.of(); world = null; refreshed = Long.MIN_VALUE; }
}
