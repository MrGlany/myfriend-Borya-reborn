package net.donila.friend.wheel;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.BoryaAccess;
import net.donila.friend.net.RequestGuard;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;

/** A single-use server-side interaction session, bound to the exact companion and world. */
public final class WheelSession {
    private static final int TIMEOUT_TICKS = 1200;
    private static final Map<ServerPlayerEntity, Session> OPEN = new WeakHashMap<>();

    private WheelSession() {}

    public static UUID open(ServerPlayerEntity player, BoryaEntity borya, long position, List<WheelShow.Ответ> answers) {
        UUID token = UUID.randomUUID();
        Set<String> allowed = answers.stream().filter(WheelShow.Ответ::можно)
                .map(WheelShow.Ответ::id).collect(Collectors.toUnmodifiableSet());
        OPEN.put(player, new Session(token, new java.lang.ref.WeakReference<>(borya), borya.getUuid(), borya.interactionRevision(), player.getServerWorld(),
                player.getServer().getTicks(), position, allowed));
        return token;
    }

    public static BoryaEntity consume(ServerPlayerEntity player, WheelPick pick) {
        Session session = OPEN.get(player);
        if (session == null || !session.token.equals(pick.session())) return null;
        OPEN.remove(player);
        if (!RequestGuard.connected(player) || session.world != player.getServerWorld() || !matches(session.token, pick.session(),
                session.position, pick.кровать(), session.allowed, pick.id(),
                session.opened, player.getServer().getTicks())) return null;
        if (!(session.world.getEntity(session.borya) instanceof BoryaEntity target)
                || session.instance.get() != target || session.revision != target.interactionRevision()
                || !BoryaAccess.owns(player, target) || target.squaredDistanceTo(player) > 16384.0) return null;
        return target;
    }

    public static void forget(ServerPlayerEntity player) { OPEN.remove(player); }

    static boolean matches(UUID token, UUID received, long position, long receivedPosition,
                           Set<String> allowed, String action, int opened, int now) {
        int age = now - opened;
        return token.equals(received) && position == receivedPosition && allowed.contains(action)
                && age >= 0 && age <= TIMEOUT_TICKS;
    }

    private record Session(UUID token, java.lang.ref.WeakReference<BoryaEntity> instance, UUID borya,
                           long revision, ServerWorld world, int opened,
                           long position, Set<String> allowed) {}
}
