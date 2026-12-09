package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;

/** A short reciprocal greeting; no task, route, or movement-control ownership. */
public final class SneakGreeting {
    private static final double RANGE = 6.0;
    private static final int HOLD = 3, COOLDOWN = 120, PULSE = 5, DURATION = 3 * PULSE * 2;
    private UUID player;
    private int held, elapsed = DURATION, cooldown;
    private boolean consumed, ownsPose;

    public void tick(BoryaEntity who) {
        if (who.getWorld().isClient()) return;
        if (cooldown > 0) cooldown--;
        PlayerEntity target = Threat.companionPlayer(who, RANGE);
        UUID id = target == null ? null : target.getUuid();
        if (!java.util.Objects.equals(player, id)) {
            stop(who);
            player = id;
            held = 0;
            consumed = false;
        }
        if (target == null || !target.isSneaking()) {
            held = 0;
            consumed = false;
        }
        if (elapsed < DURATION) {
            if (target == null || !safe(who) || (who.getPose() != EntityPose.STANDING
                    && !(ownsPose && who.getPose() == EntityPose.CROUCHING))) {
                stop(who);
                return;
            }
            elapsed++;
            if (elapsed >= DURATION) { stop(who); return; }
            pose(who, elapsed / PULSE % 2 == 0);
            return;
        }
        if (target == null || !target.isSneaking() || consumed || cooldown > 0
                || !safe(who) || who.getPose() != EntityPose.STANDING || who.bubble().говорит()) {
            held = 0;
            return;
        }
        // Both directions of sight are required, not just a nearby crouching player.
        if (!Watched.смотритНа(target, who) || !seesPlayer(who, target)) {
            held = 0;
            return;
        }
        if (++held < HOLD) return;
        held = 0;
        if (!Remark.сказать(who, Lines.SHIFT_HELLO, this)) { cooldown = 10; return; }
        consumed = true;
        cooldown = COOLDOWN;
        elapsed = 0;
        pose(who, true);
    }

    private static boolean seesPlayer(BoryaEntity who, PlayerEntity target) {
        var direction = target.getEyePos().subtract(who.getEyePos()).normalize();
        var head = net.minecraft.util.math.Vec3d.fromPolar(who.getPitch(), who.getHeadYaw());
        return head.dotProduct(direction) >= 0.5 && Sights.видно(who, target);
    }

    static boolean safe(BoryaEntity who) {
        Task current = who.tasks().current();
        boolean idle = current == null || current.getClass() == NothingToDo.class
                || current instanceof HomeIdle || current instanceof КБлоку || who.tasks().стоитЗаТобой(who);
        return idle && who.isAlive() && !who.isRemoved() && who.isOnGround()
                && who.getVelocity().horizontalLengthSquared() < 0.0025
                && !who.isSleeping() && !who.вОбмороке() && !who.ordered()
                && !who.fleeing() && !who.выбирается() && !who.дерётсяСейчас()
                && !who.злится() && !who.враги().настороже()
                && !who.isTouchingWater() && !who.isClimbing() && !who.isUsingItem()
                && !who.isOnFire() && !who.isInLava();
    }

    private void pose(BoryaEntity who, boolean crouch) {
        if (crouch) {
            if (who.getPose() == EntityPose.STANDING) {
                who.setPose(EntityPose.CROUCHING);
                ownsPose = true;
            }
        } else if (ownsPose) {
            // Never replace a sleeping/swimming/other pose established in the meantime.
            if (who.getPose() == EntityPose.CROUCHING) who.setPose(EntityPose.STANDING);
            ownsPose = false;
        }
    }

    private void stop(BoryaEntity who) {
        pose(who, false);
        elapsed = DURATION;
    }

    public void reset(BoryaEntity who) {
        stop(who);
        player = null;
        held = cooldown = 0;
        consumed = false;
    }
}
