package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.RouteProgress;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;

/** Owns only the trip started by the long-follow task; never cancels a newer task or escape. */
final class LongFollowNavigation {
    private static final int RETRY_TICKS = 40, STUCK_RETRY_TICKS = 100, RECOVERY_INTERVAL_TICKS = 100;
    private static final double RETARGET_DISTANCE_SQ = 64.0;
    private final RouteProgress progress = new RouteProgress();
    private BlockPos requestedTarget;
    private int trip = -1, nextRequest, nextRecovery;
    private int lastStep = -1;
    private Object lastRoute;

    void tick(BoryaEntity who, PlayerEntity owner) {
        if (!Маршрут.canTravel(who) || !(who.tasks().current() instanceof Маршрут)) return;
        int now = who.age;
        BlockPos target = owner.getBlockPos().toImmutable();
        boolean ownWalk = ownsWalk(who);
        if (who.цельХода() != null && !ownWalk) {
            progress.reset(); // another movement owner, wait rather than overwrite
            return;
        }
        progress.observe(now, who.getX(), who.getY(), who.getZ(), owner.getX(), owner.getY(), owner.getZ());
        if (ownWalk && lastRoute == who.plan() && who.planStep() > lastStep) progress.routeAdvanced(now);
        lastRoute = who.plan();
        lastStep = who.planStep();
        boolean searching = ownWalk && who.ищетДорогу();
        boolean executing = ownWalk && who.planStep() < who.plan().size();
        boolean stalled = progress.shouldRetry(now, executing);
        // Never teleport while a search is pending or a real route is advancing around a wall.
        if (!searching && progress.shouldRecover(now, executing) && now >= nextRecovery) {
            nextRecovery = now + RECOVERY_INTERVAL_TICKS;
            if (Teleport.кТебеНетДороги(who, owner, "дальний переход без прогресса")) {
                requestedTarget = null;
                trip = -1;
                progress.reset();
                nextRequest = now + RETRY_TICKS;
                return;
            }
        }
        if (now < nextRequest || searching) return;
        boolean moved = requestedTarget == null || requestedTarget.getSquaredDistance(target) >= RETARGET_DISTANCE_SQ;
        if (ownWalk && !stalled && !moved) return;
        if (!who.getWorld().isChunkLoaded(target.getX() >> 4, target.getZ() >> 4)) {
            nextRequest = now + RETRY_TICKS;
            return;
        }
        if (ownWalk && !stalled && moved && who.перецелиться(target, false)) {
            requestedTarget = target;
            trip = who.trip();
            nextRequest = now + RETRY_TICKS;
            return;
        }
        if (ownWalk && stalled) {
            McFriend.LOGGER.debug("Long follow stalled: {} -> {}", who.getUuid(), target);
            who.stop();
        }
        if (who.WalkTo(target)) {
            requestedTarget = target;
            trip = who.trip();
        } else {
            requestedTarget = null;
            trip = -1;
        }
        nextRequest = now + (stalled ? STUCK_RETRY_TICKS : RETRY_TICKS);
    }

    private boolean ownsWalk(BoryaEntity who) {
        return requestedTarget != null && trip == who.trip() && who.цельХода() != null;
    }

    void release(BoryaEntity who) {
        if (ownsWalk(who) && !who.ordered() && !who.fleeing() && !who.выбирается()) who.stop();
        requestedTarget = null;
        trip = -1;
        progress.reset();
    }
}
