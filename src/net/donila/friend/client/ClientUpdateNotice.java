package net.donila.friend.client;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.donila.friend.mind.Settings;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** A single public lookup per cache interval; only the client thread posts chat. */
final class ClientUpdateNotice {
    private static final long CACHE_NANOS = 30L * 60L * 1_000_000_000L;
    private static ClientPlayNetworkHandler connection;
    private static boolean handled;
    private static long completedAt;
    private static Optional<ReleaseUpdate.Release> cached = Optional.empty();
    private static CompletableFuture<Optional<ReleaseUpdate.Release>> pending;

    private ClientUpdateNotice() {}

    static void tick(MinecraftClient client) {
        // Settle a finished request even if the player left the world.
        if (pending != null && pending.isDone()) {
            cached = pending.getNow(Optional.empty());
            completedAt = System.nanoTime();
            pending = null;
        }
        var active = client.getNetworkHandler();
        if (active != connection) {
            connection = active;
            handled = false;
        }
        if (active == null || client.player == null || client.world == null || handled) return;
        if (!Settings.get().checkForUpdates) {
            handled = true;
            return;
        }
        if (pending != null) return;
        if (completedAt == 0L || System.nanoTime() - completedAt >= CACHE_NANOS) {
            var result = new CompletableFuture<Optional<ReleaseUpdate.Release>>();
            pending = result;
            Thread.ofVirtual().name("mcfriend-release-check").start(() -> {
                try { result.complete(ReleaseUpdate.fetch()); }
                catch (RuntimeException ex) { result.complete(Optional.empty()); }
            });
            return;
        }
        handled = true;
        String installed = FabricLoader.getInstance().getModContainer("mcfriend")
                .map(mod -> {
                    var meta = mod.getMetadata();
                    var releaseVersion = meta.getCustomValue("mcfriend:releaseVersion");
                    return releaseVersion != null && releaseVersion.getType() == net.fabricmc.loader.api.metadata.CustomValue.CvType.STRING
                            ? releaseVersion.getAsString() : meta.getVersion().getFriendlyString();
                }).orElse("");
        ReleaseUpdate.newer(installed, cached).ifPresent(release -> {
            client.player.sendMessage(Text.translatable(release.prerelease() ? "mcfriend.update.prerelease_title" : "mcfriend.update.title")
                    .formatted(Formatting.GOLD, Formatting.BOLD), false);
            client.player.sendMessage(Text.translatable("mcfriend.update.versions",
                    Text.literal(installed).formatted(Formatting.RED, Formatting.BOLD),
                    Text.literal(release.version().toString()).formatted(Formatting.GREEN, Formatting.BOLD)), false);
            client.player.sendMessage(Text.translatable("mcfriend.update.download").styled(style -> style
                    .withColor(Formatting.AQUA).withBold(true).withUnderline(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, release.url()))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.translatable("mcfriend.update.hover")))), false);
            client.player.sendMessage(Text.translatable("mcfriend.update.restart").formatted(Formatting.GRAY), false);
        });
    }
}
