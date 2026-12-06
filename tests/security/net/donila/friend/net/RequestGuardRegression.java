package net.donila.friend.net;

public final class RequestGuardRegression {
    public static void run() {
        check(RequestGuard.elapsed(null, 100, 10));
        check(!RequestGuard.elapsed(100, 100, 10));
        check(!RequestGuard.elapsed(100, 109, 10));
        check(RequestGuard.elapsed(100, 110, 10));
        check(RequestGuard.elapsed(100, 0, 10));
        check(!RequestGuard.elapsed(Integer.MAX_VALUE, Integer.MIN_VALUE, 10));
    }
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("request cooldown");
    }
}
