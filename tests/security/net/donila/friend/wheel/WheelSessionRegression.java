package net.donila.friend.wheel;
import java.util.Set;
import java.util.UUID;

public final class WheelSessionRegression {
    public static void run() {
        UUID token = UUID.randomUUID(), other = UUID.randomUUID();
        Set<String> allowed = Set.of("follow");
        check(WheelSession.matches(token, token, 1, 1, allowed, "follow", 100, 101));
        check(!WheelSession.matches(token, other, 1, 1, allowed, "follow", 100, 101));
        check(!WheelSession.matches(token, token, 1, 2, allowed, "follow", 100, 101));
        check(!WheelSession.matches(token, token, 1, 1, allowed, "mine", 100, 101));
        check(!WheelSession.matches(token, token, 1, 1, allowed, "follow", 100, 1301));
        check(!WheelSession.matches(token, token, 1, 1, allowed, "follow", 100, 99));
    }
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("wheel session regression");
    }
}
