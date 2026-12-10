package net.donila.friend.client;

/** Identity of a single client world/player/connection, not an account UUID or dimension key. */
public record ClientSession(Object player, Object world, Object connection) {
    public boolean live(Object player, Object world, Object connection) {
        return this.player != null && this.world != null && this.connection != null
                && this.player == player && this.world == world && this.connection == connection;
    }
}
