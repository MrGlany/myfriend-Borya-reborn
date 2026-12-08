package net.donila.friend.task;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

/** Bounded, physical collection of natural drops around the just-cut tree.
 * No global item scan, teleportation, or wait for complete leaf decay. */
final class TreeDropSweep {
    private static final int MAX_TICKS = 100;
    private static final int SCAN_INTERVAL = 5;
    private static final int QUIET_TICKS = 10;
    private static final int TARGET_TICKS = 40;
    private final Set<UUID> skipped = new HashSet<>();
    private ServerWorld world;
    private Box area;
    private int started = -1;
    private int lastScan;
    private int lastSeen;
    private int targetSince;
    private int trip = -1;
    private ItemEntity target;
    private BlockPos destination;

    void start(BoryaEntity who, ServerWorld world, Box area) {
        clear(who);
        this.world = world;
        this.area = area;
    }

    boolean tick(BoryaEntity who, ServerWorld world) {
        if (area == null) return false;
        if (this.world != world || who.getWorld() != world) {
            clear(who);
            return false;
        }
        int now = who.age;
        if (started < 0) {
            started = now;
            lastSeen = now;
            lastScan = now - SCAN_INTERVAL;
        }
        if (now - started >= MAX_TICKS) {
            clear(who);
            return false;
        }
        if (target != null) {
            if (!eligible(who, target) || now - targetSince >= TARGET_TICKS) {
                skipped.add(target.getUuid());
                stopRoute(who);
                target = null;
            } else if (Pickup.достаёт(who, target) && !target.cannotPickup()) {
                stopRoute(who);
                if (!who.притянуть(target)) skipped.add(target.getUuid());
                target = null;
                lastSeen = now;
            } else {
                // Use the ordinary walker, never pull a remote item into the bag.
                BlockPos pos = target.getBlockPos();
                if (now - lastScan >= SCAN_INTERVAL) {
                    lastScan = now;
                    if (trip < 0 || who.trip() != trip || destination == null
                            || destination.getSquaredDistance(pos) > 2.25) {
                        if (who.WalkTo(pos)) {
                            trip = who.trip();
                            destination = pos.toImmutable();
                        } else {
                            skipped.add(target.getUuid());
                            stopRoute(who);
                            target = null;
                        }
                    }
                }
                return true;
            }
        }
        if (now - lastScan < SCAN_INTERVAL) return true;
        lastScan = now;
        var items = world.getNonSpectatingEntities(ItemEntity.class, area).stream()
                .filter(item -> eligible(who, item))
                .sorted(Comparator.comparingDouble(item -> item.squaredDistanceTo(who)))
                .toList();
        if (!items.isEmpty()) lastSeen = now;
        for (ItemEntity item : items) {
            if (!Pickup.лежит(item) || item.cannotPickup()) continue;
            if (Pickup.достаёт(who, item)) {
                if (!who.притянуть(item)) skipped.add(item.getUuid());
                continue;
            }
            if (target == null) {
                target = item;
                targetSince = now;
            }
        }
        if (target != null) {
            if (who.WalkTo(target.getBlockPos())) {
                trip = who.trip();
                destination = target.getBlockPos().toImmutable();
            } else {
                skipped.add(target.getUuid());
                target = null;
            }
            return true;
        }
        if (now - lastSeen < QUIET_TICKS) return true;
        clear(who);
        return false;
    }

    private boolean eligible(BoryaEntity who, ItemEntity item) {
        return Drops.availableTo(who, item) && area.contains(item.getPos())
                && item.getOwner() == null && !skipped.contains(item.getUuid())
                && Wood.упавшееСДерева(item.getStack()) && fits(who.bag(), item.getStack());
    }

    static boolean fits(Inventory bag, ItemStack item) {
        if (item.isEmpty()) return false;
        for (int i = 0; i < bag.size(); i++) {
            ItemStack slot = bag.getStack(i);
            if (slot.isEmpty() || (ItemStack.areItemsAndComponentsEqual(slot, item)
                    && slot.getCount() < slot.getMaxCount())) return true;
        }
        return false;
    }

    private void stopRoute(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
        destination = null;
    }

    void clear(BoryaEntity who) {
        stopRoute(who);
        world = null;
        area = null;
        target = null;
        skipped.clear();
        started = -1;
    }
}
