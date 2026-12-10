package net.donila.friend.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.NetworkSide;
import net.minecraft.server.network.ConnectedClientData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;

/** Server-connected test fixture; unlike a detached mock, it exercises player lookup and packets. */
public final class ConnectedTestPlayer {
    private ConnectedTestPlayer() {}

    public static ServerPlayerEntity create(TestContext context) {
        return create(context, false, null);
    }

    /** Opt in to real game-mode predicates for spectator transition tests. */
    public static ServerPlayerEntity createWithGameMode(TestContext context) {
        return create(context, true, null);
    }

    public static ServerPlayerEntity createRecording(TestContext context,
            java.util.function.BiConsumer<net.minecraft.text.Text, Boolean> messages) {
        return create(context, false, messages);
    }

    private static ServerPlayerEntity create(TestContext context, boolean actualGameMode,
            java.util.function.BiConsumer<net.minecraft.text.Text, Boolean> messages) {
        var world = context.getWorld();
        UUID uuid = UUID.randomUUID();
        var data = ConnectedClientData.createDefault(new GameProfile(uuid, "test_" + uuid.toString().substring(0, 8)), false);
        var player = new ServerPlayerEntity(world.getServer(), world, data.gameProfile(), data.syncedOptions()) {
            @Override public void sendMessage(net.minecraft.text.Text message, boolean overlay) {
                if (messages != null) messages.accept(message, overlay);
                super.sendMessage(message, overlay);
            }
            @Override public boolean isSpectator() { return actualGameMode && super.isSpectator(); }
            @Override public boolean isCreative() { return !actualGameMode || super.isCreative(); }
        };
        var connection = new ClientConnection(NetworkSide.SERVERBOUND);
        new EmbeddedChannel(connection);
        world.getServer().getPlayerManager().onPlayerConnect(connection, player, data);
        return player;
    }
}
