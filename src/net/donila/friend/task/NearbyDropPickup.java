package net.donila.friend.task;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.drop.Drops;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Shared bounded physical pickup for local work, with a task-specific item filter. */
class NearbyDropPickup {
    private final java.util.function.BiPredicate<BoryaEntity,ItemEntity> wanted;
    private final boolean inFront;
    NearbyDropPickup(Predicate<ItemEntity> wanted) { this((who,item) -> wanted.test(item), false); }
    NearbyDropPickup(java.util.function.BiPredicate<BoryaEntity,ItemEntity> wanted, boolean inFront) {
        this.wanted = wanted; this.inFront = inFront;
    }
    private static boolean clearToItem(BoryaEntity who, ItemEntity item) {
        return Sights.видноТочку(who,who.getEyePos(),item.getBoundingBox().getCenter());
    }
    private boolean visible(BoryaEntity who, ItemEntity item) {
        return clearToItem(who,item) && (!inFront || (Sights.видитЧастьСпереди(who,item)
                && (who.squaredDistanceTo(item)<=6.25 || Sights.передГлазами(who,item.getBoundingBox().getCenter()))));
    }
    static final int RADIUS = 8;
    private static final int SCAN_INTERVAL = 5;
    private static final int ROUTE_INTERVAL = 10;
    private static final int STALL_TICKS = 60;
    private static final int TARGET_TICKS = 200;
    private static final int RETRY_TICKS = 100;
    private static final int MAX_RETRIES = 128;
    private final Map<UUID, Integer> retryAfter = new HashMap<>();
    private ServerWorld world;
    private long revision;
    private int nextScan;
    private int nextRoute;
    private int targetSince;
    private int lastProgress;
    private int hiddenSince = -1;
    private double bestDistance;
    private int trip = -1;
    private ItemEntity target;
    private BlockPos destination;

    boolean active() { return target != null; }
    void scanNow() { nextScan = 0; }

    /** Retain cooldowns when another task briefly interrupts this one. */
    void suspend(BoryaEntity who) {
        finishTarget(who);
        scanNow();
    }

    boolean hasNearby(BoryaEntity who, ServerWorld world) {
        return world.getNonSpectatingEntities(ItemEntity.class, who.getBoundingBox().expand(RADIUS, 4, RADIUS))
                .stream().anyMatch(item -> eligible(who, item) && !item.cannotPickup()
                        && item.squaredDistanceTo(who) <= RADIUS * RADIUS
                        && (inFront ? visible(who,item) : Pickup.достаёт(who,item) || clearToItem(who,item)));
    }

    /** True only while pursuing a real item. Empty space never stalls the wood task. */
    boolean tick(BoryaEntity who, ServerWorld world, Runnable beforeTravel) {
        if (this.world != world || revision!=who.interactionRevision()) {
            clear(who);
            this.world = world;
            this.revision=who.interactionRevision();
        }
        int now = who.age;
        if (target != null) {
            if (!eligible(who, target) || target.squaredDistanceTo(who) > 144) {
                finishTarget(who);
            } else if (Pickup.достаёт(who, target) && !target.cannotPickup() && clearToItem(who,target)) {
                if (!who.притянуть(target)) defer(target, now);
                finishTarget(who);
                scanNow();
            } else if (!clearToItem(who,target)) {
                // Continue the last observed route briefly, never replan to a hidden live position.
                if(hiddenSince<0)hiddenSince=now;
                if(now-hiddenSince>=20){defer(target,now);finishTarget(who);}
                else return true;
            } else {
                hiddenSince=-1;
                double distance = target.squaredDistanceTo(who);
                if (Math.sqrt(distance) + 0.25 < Math.sqrt(bestDistance)) {
                    bestDistance = distance;
                    lastProgress = now;
                }
                if (now - targetSince >= TARGET_TICKS || now - lastProgress >= STALL_TICKS) {
                    defer(target, now);
                    finishTarget(who);
                } else if (now >= nextRoute) {
                    nextRoute = now + ROUTE_INTERVAL;
                    if (Pickup.достаёт(who, target) && clearToItem(who,target)) {
                        stopRoute(who);
                    } else if (trip < 0 || who.trip() != trip || who.цельХода() == null
                            || destination == null || destination.getSquaredDistance(target.getBlockPos()) > 4) {
                        if (!routeTo(who, world)) {
                            defer(target, now);
                            finishTarget(who);
                        }
                    }
                }
                if (target != null) return true;
            }
        }
        if (now < nextScan) return false;
        nextScan = now + SCAN_INTERVAL;
        retryAfter.values().removeIf(until -> until <= now);
        var items = world.getNonSpectatingEntities(ItemEntity.class, who.getBoundingBox().expand(RADIUS, 4, RADIUS))
                .stream().filter(item -> eligible(who, item) && item.squaredDistanceTo(who) <= RADIUS * RADIUS)
                .filter(item -> Pickup.лежит(item) && !item.cannotPickup())
                .sorted(Comparator.comparingDouble(item -> item.squaredDistanceTo(who))).toList();
        for (ItemEntity item : items) {
            if (Pickup.достаёт(who, item) && clearToItem(who,item) && (!inFront || visible(who,item))) {
                if (!who.притянуть(item)) defer(item, now);
                continue;
            }
            if (target == null && visible(who,item)) target = item;
        }
        if (target == null) return false;
        hiddenSince=-1;
        targetSince = lastProgress = now;
        bestDistance = target.squaredDistanceTo(who);
        nextRoute = now + ROUTE_INTERVAL;
        beforeTravel.run();
        if (routeTo(who, world)) return true;
        defer(target, now);
        finishTarget(who);
        return false;
    }

    private boolean routeTo(BoryaEntity who, ServerWorld world) {
        BlockPos at = target.getBlockPos();
        BlockPos best = null;
        double score = Double.MAX_VALUE;
        // Use the same partial-height footing as the router (farmland, slabs, etc.).
        for (BlockPos cell : BlockPos.iterate(at.add(-1, -1, -1), at.add(1, 1, 1))) {
            if (!net.donila.friend.net.WorldAccess.available(world, cell)
                    || !net.donila.friend.net.WorldAccess.available(world, cell.down())
                    || !net.donila.friend.move.Terrain.standable(world, cell, who.getHeight())) continue;
            var stand = FarmApproach.standingPosition(world, cell);
            if (who.getPos().squaredDistanceTo(stand) < 0.25) continue;
            double candidate = stand.squaredDistanceTo(target.getPos()) * 100 + stand.squaredDistanceTo(who.getPos());
            if (candidate < score) {
                best = cell.toImmutable();
                score = candidate;
            }
        }
        if (best == null || !who.WalkTo(best)) return false;
        trip = who.trip();
        destination = best;
        return true;
    }

    private boolean eligible(BoryaEntity who, ItemEntity item) {
        return Drops.availableTo(who, item) && item.getOwner() == null
                && retryAfter.getOrDefault(item.getUuid(), who.age) <= who.age
                && wanted.test(who,item) && fits(who.bag(), item.getStack());
    }

    private void defer(ItemEntity item, int now) {
        if (retryAfter.size() >= MAX_RETRIES) retryAfter.clear();
        retryAfter.put(item.getUuid(), now + RETRY_TICKS);
    }

    static boolean fits(Inventory bag, ItemStack item) {
        if (item.isEmpty()) return false;
        if (bag instanceof net.donila.friend.entity.МешокБори companionBag) return companionBag.canInsert(item);
        for (int i = 0; i < bag.size(); i++) {
            ItemStack slot = bag.getStack(i);
            if ((slot.isEmpty() && bag.isValid(i, item)) || (ItemStack.areItemsAndComponentsEqual(slot, item)
                    && slot.getCount() < slot.getMaxCount())) return true;
        }
        return false;
    }

    private void stopRoute(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
        destination = null;
    }

    private void finishTarget(BoryaEntity who) {
        stopRoute(who);
        target = null;
        hiddenSince=-1;
    }

    void clear(BoryaEntity who) {
        finishTarget(who);
        world = null;
        retryAfter.clear();
        scanNow();
    }
}
