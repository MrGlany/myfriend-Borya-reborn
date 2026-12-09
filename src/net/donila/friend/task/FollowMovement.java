package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;

/** Shared priority and target policy for the independent follow-related systems. */
final class FollowMovement {
    private FollowMovement() {}

    static PlayerEntity target(BoryaEntity who) {
        PlayerEntity player = who.хозяин() == null ? who.свойРядом(-1.0)
                : who.getWorld().getPlayerByUuid(who.хозяин());
        return player != null && player.isAlive() && !player.isSpectator()
                && player.getWorld() == who.getWorld() ? player : null;
    }

    static final double MINE_NEAR_SQ = 8.0 * 8.0;
    static final double MINE_LIMIT_SQ = 16.0 * 16.0;

    static boolean escortMining(BoryaEntity who) {
        return who.switched("ходить за мной") && !who.свояШахта().вПоходе() && !who.кирка().сам();
    }

    static double ownerDistanceSq(BoryaEntity who) {
        PlayerEntity player = target(who);
        return player == null ? Double.POSITIVE_INFINITY : who.squaredDistanceTo(player);
    }

    static boolean mayStartOre(BoryaEntity who) {
        return !who.отозванКСебе() && (!escortMining(who)
                || ownerDistanceSq(who) <= (who.рудуПросили() ? MINE_LIMIT_SQ : MINE_NEAR_SQ));
    }

    static double oreTargetLimitSq(BoryaEntity who) {
        return !escortMining(who) ? Double.POSITIVE_INFINITY
                : who.рудуПросили() ? MINE_LIMIT_SQ : MINE_NEAR_SQ;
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
        return distance > MINE_LIMIT_SQ || (!who.рудуПросили() && !striking && distance > MINE_NEAR_SQ);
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
