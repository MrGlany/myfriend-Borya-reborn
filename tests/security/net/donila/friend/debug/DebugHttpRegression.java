package net.donila.friend.debug;

public final class DebugHttpRegression {
    public static void run() {
        String host = "127.0.0.1:7654", origin = "http://" + host;
        check(DebugHttpPolicy.allowed(true, 7654, host, null, "none", "navigate", "GET", "/", "/", null, null, null));
        check(DebugHttpPolicy.allowed(true, 7654, host, null, "same-origin", "cors", "GET", "/правка", "/правка", "x=1", null, null));
        check(!DebugHttpPolicy.allowed(false, 7654, host, origin, "same-origin", "cors", "GET", "/", "/", null, null, null));
        check(!DebugHttpPolicy.allowed(true, 7654, "evil.test:7654", null, "same-origin", "cors", "GET", "/", "/", null, null, null));
        check(!DebugHttpPolicy.allowed(true, 7654, host, "https://evil.test", "cross-site", "cors", "GET", "/правка", "/правка", "x=1", null, null));
        check(!DebugHttpPolicy.allowed(true, 7654, host, null, "none", "navigate", "GET", "/правка", "/правка", "x=1", null, null));
        check(!DebugHttpPolicy.allowed(true, 7654, host, null, null, null, "GET", "/правка", "/правка", "x=1", null, null));
        check(!DebugHttpPolicy.allowed(true, 7654, host, origin, "same-origin", "cors", "POST", "/шкура.png", "/шкура.png", null, null, "1048577"));
        check(!DebugHttpPolicy.allowed(true, 7654, host, origin, "same-origin", "cors", "POST", "/шкура.png", "/шкура.png", null, "chunked", null));
        check(!DebugHttpPolicy.allowed(true, 7654, host, origin, "same-origin", "cors", "GET", "/", "/unexpected", null, null, null));
        check(!DebugHttpPolicy.allowed(true, 7654, host, origin, "same-origin", "cors", "GET", "/правка", "/правка", "x".repeat(8193), null, null));
    }
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("debug HTTP policy regression");
    }
}
