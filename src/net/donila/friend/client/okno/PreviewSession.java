package net.donila.friend.client.okno;

/** A preview accepts only the captured handler, player, world and connection.
 * The initial state chooses the entity; later frames cannot silently replace it.
 */
final class PreviewSession {
    private final Object handler, player, world, connection;
    private Integer entity;
    private boolean closed;

    PreviewSession(Object handler, Object player, Object world, Object connection) {
        this.handler = handler;
        this.player = player;
        this.world = world;
        this.connection = connection;
    }

    boolean live(Object handler, Object player, Object world, Object connection) {
        return !closed && this.handler != null && this.player != null && this.world != null
                && this.connection != null && this.handler == handler && this.player == player
                && this.world == world && this.connection == connection;
    }

    boolean state(int id) {
        if (closed) return false;
        if (entity == null) entity = id;
        return entity == id;
    }

    boolean frame(int id) { return !closed && entity != null && entity == id; }
    boolean hasEntity() { return !closed && entity != null; }
    void close() { closed = true; entity = null; }
}
