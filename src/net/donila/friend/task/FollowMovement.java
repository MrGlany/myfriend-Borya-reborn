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
