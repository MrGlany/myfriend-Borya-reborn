package net.donila.friend.net;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.task.Foe;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Owner-only emergency positions, independent of entity tracking/render distance. */
public record RescueMarkers(Identifier dimension, List<Marker> markers) implements CustomPayload {
    public static final int MAX_MARKERS = 8;
    public static final CustomPayload.Id<RescueMarkers> TYPE = new CustomPayload.Id<>(McFriend.id("rescue_markers"));
    public static final PacketCodec<PacketByteBuf, RescueMarkers> CODEC = CustomPayload.codecOf(RescueMarkers::write, RescueMarkers::read);

    public record Marker(BlockPos pos, boolean faint) {}
    public RescueMarkers { markers = List.copyOf(markers); }

    @Override public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }

    private void write(PacketByteBuf buf) {
        buf.writeIdentifier(dimension);
        buf.writeVarInt(markers.size());
        for (Marker marker : markers) {
            buf.writeBlockPos(marker.pos());
            buf.writeBoolean(marker.faint());
        }
    }

    private static RescueMarkers read(PacketByteBuf buf) {
        Identifier dim = buf.readIdentifier();
        int n = PacketBounds.count(buf, MAX_MARKERS, 9, "rescue markers");
        List<Marker> markers = new ArrayList<>(n);
        for (int i = 0; i < n; i++) markers.add(new Marker(buf.readBlockPos(), buf.readBoolean()));
        return new RescueMarkers(dim, markers);
    }

    public static Marker markerFor(ServerPlayerEntity player, BoryaEntity who) {
        if (!BoryaAccess.owns(player, who) || player.getWorld() != who.getWorld()) return null;
        boolean faint = who.погиб() || who.вОбмороке() || who.обморокСохранён();
        if (!faint && !(who.tasks().current() instanceof Foe foe && foe.hidingForRescue())) return null;
        return new Marker(who.getBlockPos().toImmutable(), faint);
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        ServerTickEvents.END_SERVER_TICK.register(RescueMarkers::tick);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 10 != 0) return;
        for (var world : server.getWorlds()) {
            if (world.getPlayers().isEmpty()) continue;
            var grouped = new HashMap<UUID, List<Marker>>();
            for (BoryaEntity who : world.getEntitiesByType(ModEntities.BORYA, b -> b.isAlive() && b.хозяин() != null)) {
                var player = server.getPlayerManager().getPlayer(who.хозяин());
                Marker marker = markerFor(player, who);
                if (marker == null) continue;
                var list = grouped.computeIfAbsent(player.getUuid(), id -> new ArrayList<>());
                list.add(marker);
                if (list.size() > MAX_MARKERS) {
                    list.sort(Comparator.comparingDouble(m -> player.squaredDistanceTo(
                            net.minecraft.util.math.Vec3d.ofCenter(m.pos()))));
                    list.removeLast();
                }
            }
            // Empty snapshots explicitly clear finished/removed/changed-owner emergencies.
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (ServerPlayNetworking.canSend(player, TYPE))
                    ServerPlayNetworking.send(player, new RescueMarkers(world.getRegistryKey().getValue(),
                            grouped.getOrDefault(player.getUuid(), List.of())));
            }
        }
    }
}
