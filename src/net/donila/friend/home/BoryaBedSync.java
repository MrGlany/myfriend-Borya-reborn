/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.BoryaBeds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class BoryaBedSync {
    private static final int КАЖДЫЕ = 20;
    private record Sent(ServerWorld world, long[] positions) {}
    private static final Map<UUID, Sent> ПОСЛАНО = new HashMap<>();

    public static void register() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.UNLOAD.register((server, world) ->
                ПОСЛАНО.values().removeIf(sent -> sent.world() == world));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> ПОСЛАНО.clear());
    }

    private BoryaBedSync() {
    }

    public static void тик(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) {
            return;
        }
        for (ServerWorld мир : server.getWorlds()) {
            List<ServerPlayerEntity> игроки = мир.getPlayers();
            if (игроки.isEmpty()) continue;
            for (ServerPlayerEntity игрок : игроки) {
                long[] кровати = BoryaBedSync.visibleBeds(мир, игрок);
                Sent sent = ПОСЛАНО.get(игрок.getUuid());
                if ((sent != null && sent.world() == мир && Arrays.equals(sent.positions(), кровати))
                        || !ServerPlayNetworking.canSend(игрок, BoryaBeds.TYPE)) continue;
                ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)new BoryaBeds(кровати));
                ПОСЛАНО.put(игрок.getUuid(), new Sent(мир, кровати));
            }
        }
    }

    public static void забыть(ServerPlayerEntity игрок) {
        ПОСЛАНО.remove(игрок.getUuid());
    }

    private static long[] visibleBeds(ServerWorld world, ServerPlayerEntity player) {
        // Nearby visible decorations stay available to everyone; do not broadcast distant private bed coordinates.
        return world.getEntitiesByType(ModEntities.BORYA, LivingEntity::isAlive).stream()
                .filter(b -> b.кровать().где() != null)
                .filter(b -> net.donila.friend.net.BoryaAccess.owns(player, b)
                        || player.squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(b.кровать().где())) <= 64 * 64)
                .map(b -> b.кровать().где())
                .filter(pos -> world.canSetBlock(pos) && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                        && BoryaBed.изголовье(world, pos))
                .mapToLong(BlockPos::asLong).sorted().distinct().toArray();
    }

    public static long[] кровати(ServerWorld мир) {
        return мир.getEntitiesByType(ModEntities.BORYA, LivingEntity::isAlive).stream().map(боря -> боря.кровать().где()).filter(где -> где != null && мир.canSetBlock(где) && BoryaBed.изголовье(мир, где)).mapToLong(BlockPos::asLong).sorted().distinct().toArray();
    }
}

