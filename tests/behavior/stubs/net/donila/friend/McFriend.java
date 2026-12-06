package net.donila.friend;

/** Minimal logger facade for the standalone scheduler regression, never in the game JAR. */
public final class McFriend {
    public static final Logger LOGGER = new Logger();
    public static final class Logger {
        public void info(String message, Object... args) {}
        public void error(String message, Object... args) {}
    }
}
