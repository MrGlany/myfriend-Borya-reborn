package net.donila.friend.net;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.network.ServerPlayerEntity;

/** Per-connection, per-action throttling; called only on the server thread. */
public final class RequestGuard {
    public enum Action {
        PLACED(10), WHEEL_OPEN(4), WHEEL_PICK(4), MINING_ORDER(10), REMOTE_WINDOW(10), WORLD_READY(20), BAG_OPEN(10), SKILL_QUERY(20), SKILL_BUY(2), SKILL_MINE_OPEN(5), SKILL_MINE_RETURN(5), BUILD_ORDER(10), REQUESTS(10), REQUESTS_QUERY(20), CRAFT(10), CRAFT_QUERY(20);
        final int ticks;
        Action(int ticks) { this.ticks = ticks; }
    }

    private static final Map<ServerPlayerEntity, EnumMap<Action, Integer>> LAST = new WeakHashMap<>();
    private RequestGuard() {}

    public static void forget(ServerPlayerEntity player) { LAST.remove(player); }

    public static boolean connected(ServerPlayerEntity player) {
        return player != null && player.getServer() != null
                && player.getServer().getPlayerManager().getPlayer(player.getUuid()) == player;
    }

    public static boolean allow(ServerPlayerEntity player, Action action) {
        if (!connected(player) || !player.isAlive() || player.isRemoved() || player.isSpectator()) return false;
        int now = player.getServer().getTicks();
        var times = LAST.computeIfAbsent(player, ignored -> new EnumMap<>(Action.class));
        Integer previous = times.get(action);
        if (!elapsed(previous, now, action.ticks)) return false;
        times.put(action, now);
        return true;
    }
    static boolean elapsed(Integer previous, int now, int interval) {
        return previous == null || now - previous < 0 || now - previous >= interval;
    }
}

