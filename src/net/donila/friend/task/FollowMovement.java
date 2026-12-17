package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Shared priority and target policy for the independent follow-related systems. */
final class FollowMovement {
    private FollowMovement() {}

    static PlayerEntity target(BoryaEntity who) {
        return Threat.companionPlayer(who, -1.0);
    }

    static final double MINE_NEAR_SQ = 25.0 * 25.0;
    static final double MINE_LIMIT_SQ = 40.0 * 40.0;

    static boolean escortMining(BoryaEntity who) {
        return !who.свояШахта().вПоходе() && !who.кирка().сам();
    }

    /** Only learned underground companions use the wider spacing. A recall,
     * emergency crossing or surface follow retains the ordinary close policy. */
    static boolean mineSpacing(BoryaEntity who, PlayerEntity owner) {
        return owner != null && !who.отозванКСебе() && escortMining(who) && Кирка.умеет()
                && !who.isTouchingWater() && !owner.isTouchingWater()
                && Теснота.подЗемлёй(who.getWorld(), who.getBlockPos())
                && Теснота.подЗемлёй(who.getWorld(), owner.getBlockPos());
    }

    static double ownerDistanceSq(BoryaEntity who) {
        PlayerEntity player = target(who);
        return player == null ? Double.POSITIVE_INFINITY : who.squaredDistanceTo(player);
    }

    static boolean mayStartOre(BoryaEntity who) {
        return !who.отозванКСебе() && (!escortMining(who)
                || ownerDistanceSq(who) <= MINE_LIMIT_SQ);
    }

    /** After a distance-triggered return, resume only inside the inner
     * radius; ordinary starts and explicit ore requests still use 40. */
    static boolean mayResumeOre(BoryaEntity who, boolean returning) {
        return mayStartOre(who) && (!returning || !escortMining(who)
                || who.рудуПросили() || ownerDistanceSq(who)<=MINE_NEAR_SQ);
    }

    static double oreTargetLimitSq(BoryaEntity who) {
        return !escortMining(who) ? Double.POSITIVE_INFINITY
                : MINE_LIMIT_SQ;
    }

    static boolean oreTargetAllowed(PlayerEntity owner, net.minecraft.util.math.BlockPos pos, double limitSq) {
        return Double.isInfinite(limitSq) || owner != null
                && net.minecraft.util.math.Vec3d.ofCenter(pos).squaredDistanceTo(owner.getPos()) <= limitSq;
    }

    static boolean oreTargetAllowed(BoryaEntity who, net.minecraft.util.math.BlockPos pos) {
        return oreTargetAllowed(target(who), pos, oreTargetLimitSq(who));
    }

    static boolean mustLeaveOre(BoryaEntity who, boolean striking) {
        if (who.отозванКСебе()) return true;
        if (!escortMining(who)) return false;
        double distance = ownerDistanceSq(who);
        return distance > MINE_LIMIT_SQ;
    }

    static boolean followTask(BoryaEntity who) {
        Task current = who.tasks().current();
        return current == null || current instanceof Follow || current instanceof Маршрут
                || current instanceof NothingToDo || current instanceof HomeIdle || current instanceof УВхода;
    }

    static boolean mayRecover(BoryaEntity who, PlayerEntity player) {
        return player != null && player == target(who) && who.isAlive() && !who.isSleeping()
                && !who.вОбмороке() && !who.ordered() && !who.fleeing() && !who.выбирается()
                && !who.вПутиДомой() && !who.уДома() && !who.свояШахта().вПоходе()
                && !who.шахта().нельзяЗаТобой() && !who.погода().вУкрытии()
                && who.стройки().первый() == null && !who.заказДобычи().активен()
                && followTask(who);
    }
}

