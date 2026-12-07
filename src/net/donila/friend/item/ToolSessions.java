package net.donila.friend.item;

import java.util.List;
import java.util.UUID;
import net.donila.friend.debug.BoxReport;
import net.donila.friend.debug.RouteReport;
import net.donila.friend.debug.TraceMode;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;

/** Debug selections contain dimension-local coordinates, never a global player history. */
final class ToolSessions {
    private ToolSessions() {}

    static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> forget(handler.getPlayer().getUuid()));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> reset(player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> reset(newPlayer));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ModItems.Wand.clearAll();
            Marker.clearAll();
            Gauge.clearAll();
            Frame.clearAll();
            Stamp.clearAll();
            Recorder.clearAll();
        });
    }

    private static void forget(UUID id) {
        ModItems.Wand.forget(id);
        Marker.forget(id);
        Gauge.forget(id);
        Frame.forget(id);
        Stamp.forget(id);
        Recorder.forget(id);
    }

    private static void reset(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        boolean wand = ModItems.Wand.forget(id);
        boolean marker = Marker.forget(id);
        boolean frame = Frame.forget(id);
        boolean recording = Recorder.forget(id);
        Gauge.forget(id);
        Stamp.forget(id);
        if (ServerPlayNetworking.canSend(player, RouteReport.TYPE)) {
            if (wand) ModItems.Wand.clear(player);
            if (marker) Marker.draw(player, List.of());
        }
        if (frame && ServerPlayNetworking.canSend(player, BoxReport.TYPE)) Frame.show(player);
        if (recording && ServerPlayNetworking.canSend(player, TraceMode.TYPE)) {
            ServerPlayNetworking.send(player, new TraceMode(false));
        }
    }
}
