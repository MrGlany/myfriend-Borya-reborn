package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;

/**
 * Дальний переход к хозяину. Поиском и исполнением дороги занимается
 * WalkerEntity: второй независимый Router здесь не нужен.
 */
public final class Маршрут implements Task {
    static final int RANK = 12;
    private static final double START_DISTANCE_SQ = 48.0 * 48.0;
    private static final double END_DISTANCE_SQ = 32.0 * 32.0;
    private static final int MAX_SESSION_TICKS = 2400;

    private LongFollowNavigation navigation;
    private int startedAt;

    @Override
    public String name() {
        return "строит маршрут";
    }

    @Override
    public int rank() {
        return RANK;
    }

    private static PlayerEntity owner(BoryaEntity who) {
        if (who.хозяин() == null) {
            return null;
        }
        PlayerEntity player = who.getWorld().getPlayerByUuid(who.хозяин());
        return player != null && player.isAlive() && !player.isSpectator()
                && player.getWorld() == who.getWorld() ? player : null;
    }

    private static boolean canTravel(BoryaEntity who) {
        return who.getWorld() instanceof ServerWorld
                && who.isAlive() && !who.isSleeping() && !who.вОбмороке()
                && !who.ordered() && !who.fleeing() && !who.выбирается()
                && !who.вПутиДомой() && !who.свояШахта().вПоходе()
                && !who.шахта().нельзяЗаТобой()
                && who.стройки().первый() == null
                && !who.заказДобычи().активен();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!canTravel(who)) {
            return false;
        }
        Task current = who.tasks().current();
        // Не прерываем добычу, строительство и другие реальные задачи.
        if (current != null && !(current instanceof NothingToDo)
                && !(current instanceof Follow) && !(current instanceof HomeIdle)
                && !(current instanceof УВхода)) {
            return false;
        }
        PlayerEntity player = owner(who);
        return player != null && player.squaredDistanceTo(who) > START_DISTANCE_SQ;
    }

    @Override
    public void begin(BoryaEntity who) {
        startedAt = who.age;
        navigation = new LongFollowNavigation();
        who.вплавь(true);
    }

    @Override
    public void tick(BoryaEntity who) {
        PlayerEntity player = owner(who);
        if (player == null || navigation == null) {
            return;
        }
        who.вплавь(true);
        who.вплавьДо(who.getWorld().getTime() + 40L);
        navigation.tick(who, player);
    }

    @Override
    public boolean done(BoryaEntity who) {
        PlayerEntity player = owner(who);
        return !canTravel(who) || player == null
                || player.squaredDistanceTo(who) <= END_DISTANCE_SQ
                || who.age - startedAt >= MAX_SESSION_TICKS;
    }

    @Override
    public void end(BoryaEntity who) {
        if (navigation != null) {
            navigation.release(who);
            navigation = null;
        }
        who.вплавь(false);
    }
}
