package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.RouteProgress;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;

/** Контролирует один поход WalkerEntity и восстанавливает его при остановке. */
final class LongFollowNavigation {
    private static final int RETRY_TICKS = 40;
    private static final int STUCK_RETRY_TICKS = 100;
    private static final int RECOVERY_INTERVAL_TICKS = 100;
    private static final double RETARGET_DISTANCE_SQ = 8.0 * 8.0;

    private final RouteProgress progress = new RouteProgress();
    private BlockPos requestedTarget;
    private int trip = -1;
    private int nextRequest;
    private int nextRecovery;

    void tick(BoryaEntity who, PlayerEntity owner) {
        int now = who.age;
        BlockPos target = owner.getBlockPos().toImmutable();
        progress.observe(now, who.getX(), who.getY(), who.getZ(),
                owner.getX(), owner.getY(), owner.getZ());

        boolean ownWalk = ownsWalk(who);
        boolean stalled = progress.shouldRetry(now);
        // Телепорт — только прежний безопасный fallback, с его ограничениями.
        // Не отменяем видимый игроку путь и не выполняем его каждый тик.
        if (progress.shouldRecover(now) && now >= nextRecovery) {
            nextRecovery = now + RECOVERY_INTERVAL_TICKS;
            if (Teleport.кТебеНетДороги(who, owner, "дальний переход без прогресса")) {
                requestedTarget = null;
                trip = -1;
                progress.reset();
                nextRequest = now + RETRY_TICKS;
                return;
            }
        }

        if (now < nextRequest) {
            return;
        }

        if (ownWalk && who.ищетДорогу() && !progress.shouldRecover(now)) {
            // Не сбрасываем ещё не завершённый асинхронный поиск.
            return;
        }

        boolean moved = requestedTarget == null
                || requestedTarget.getSquaredDistance(target) >= RETARGET_DISTANCE_SQ;

        if (ownWalk && !stalled && !moved) {
            return;
        }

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
            McFriend.LOGGER.info("Боря {}: дальний переход без прогресса, пересчёт от {} к {}",
                    who.getUuid(), who.getBlockPos().toShortString(), target.toShortString());
            who.stop();
        }

        boolean accepted = who.WalkTo(target);
        if (accepted) {
            requestedTarget = target;
            trip = who.trip();
        } else {
            requestedTarget = null;
            trip = -1;
            McFriend.LOGGER.debug("Боря {}: цель дальнего перехода {} пока не принята",
                    who.getUuid(), target.toShortString());
        }
        nextRequest = now + (stalled ? STUCK_RETRY_TICKS : RETRY_TICKS);
    }

    private boolean ownsWalk(BoryaEntity who) {
        return requestedTarget != null && trip == who.trip() && who.цельХода() != null;
    }

    void release(BoryaEntity who) {
        // Не останавливаем новый приказ игрока либо аварийное отступление.
        if (ownsWalk(who) && !who.ordered() && !who.fleeing() && !who.выбирается()) {
            who.stop();
        }
        requestedTarget = null;
        trip = -1;
    }
}
