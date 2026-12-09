package net.donila.friend.task;

import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.world.ServerWorld;

/** A bounded physical collection phase after each completed mining strike. */
final class MiningDropSweep {
    private final NearbyDropPickup pickup = new NearbyDropPickup(Drops::ownMiningDrop, false);
    private int started;
    private boolean active;
    boolean active() { return active; }
    void begin(BoryaEntity who) { started=who.age; active=true; pickup.scanNow(); }
    boolean tick(BoryaEntity who, ServerWorld world) {
        if (!active) return false;
        int elapsed=who.age-started;
        if (elapsed < 100) {
            // Let the freshly spawned item settle and its vanilla pickup delay expire.
            if (elapsed < 12 || pickup.tick(who,world,()->{})) return true;
            if (elapsed < 20 && pickup.hasNearby(who,world)) return true;
        }
        clear(who);
        return false;
    }
    void clear(BoryaEntity who) { active=false; pickup.suspend(who); }
}
