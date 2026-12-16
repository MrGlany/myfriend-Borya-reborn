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
        var world=player.getServerWorld();
        var stock=new java.util.LinkedHashMap<net.minecraft.util.math.BlockPos,UUID>();
        if(position!=Long.MIN_VALUE&&(allowed.contains("stock_deny")||allowed.contains("stock_allow")))
            for(var p:net.donila.friend.home.StockAccess.cells(world,net.minecraft.util.math.BlockPos.fromLong(position)))
                stock.put(p,net.donila.friend.home.Placed.of(world).trackIdentity(p));
        OPEN.put(player, new Session(token, new java.lang.ref.WeakReference<>(borya), borya.getUuid(), borya.interactionRevision(), player.getServerWorld(),
                player.getServer().getTicks(), position, allowed,java.util.Map.copyOf(stock)));
        return token;
    }

    public static BoryaEntity consume(ServerPlayerEntity player, WheelPick pick) {
        Session session = OPEN.get(player);
        if (session == null || !session.token.equals(pick.session())) return null;
        OPEN.remove(player);
        if (!RequestGuard.connected(player) || session.world != player.getServerWorld() || !matches(session.token, pick.session(),
                session.position, pick.кровать(), session.allowed, pick.id(),
                session.opened, player.getServer().getTicks())) return null;
        if(pick.id().equals("stock_allow")||pick.id().equals("stock_deny")){
            var cells=net.donila.friend.home.StockAccess.cells(session.world,net.minecraft.util.math.BlockPos.fromLong(session.position));
            if(cells.isEmpty()||!session.stock.keySet().equals(java.util.Set.copyOf(cells))
                    ||session.stock.entrySet().stream().anyMatch(e->!net.donila.friend.home.Placed.of(session.world).matchesIdentity(e.getKey(),e.getValue())))return null;
        }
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
                           long position, Set<String> allowed, Map<net.minecraft.util.math.BlockPos,UUID> stock) {}
}
