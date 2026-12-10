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

    private LongFollowNavigation navigation;
    private PlayerEntity recipient;
    private ServerWorld sessionWorld;
    private long revision;

    @Override
    public String name() {
        return "строит маршрут";
    }

    @Override
    public int rank() {
        return RANK;
    }

    private static PlayerEntity owner(BoryaEntity who) {
        return who.хозяин() == null ? null : Threat.companionPlayer(who, -1.0);
    }

    static boolean canTravel(BoryaEntity who) {
        return who.getWorld() instanceof ServerWorld
                && who.isAlive() && !who.isSleeping() && !who.вОбмороке()
                && !who.ordered() && !who.fleeing() && !who.выбирается()
                && !who.уДома() && !Sleep.пораСпать(who) && !who.погода().вУкрытии()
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
        recipient = owner(who);
        sessionWorld = who.getWorld() instanceof ServerWorld world ? world : null;
        revision = who.interactionRevision();
        navigation = new LongFollowNavigation();
        who.вплавь(true);
    }

    @Override
    public void tick(BoryaEntity who) {
        PlayerEntity player = recipient;
        if (done(who) || navigation == null) {
            return;
        }
        who.вплавь(true);
        who.вплавьДо(who.getWorld().getTime() + 40L);
        navigation.tick(who, player);
        // Like regular Follow, notice/hear enemies without interrupting the route.
        Foe.заметилНаБегу(who, this);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !canTravel(who) || sessionWorld != who.getWorld() || revision != who.interactionRevision()
                || !Threat.validCompanionRecipient(who, recipient, -1.0)
                || recipient.squaredDistanceTo(who) <= END_DISTANCE_SQ;
    }

    @Override
    public void end(BoryaEntity who) {
        if (navigation != null) {
            navigation.release(who);
            navigation = null;
        }
        who.вплавь(false);
        recipient = null;
        sessionWorld = null;
    }
}
