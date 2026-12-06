package net.donila.friend.debug;

import java.util.Set;

/** Pure HTTP boundary rules; independent from Minecraft and covered by regression tests. */
final class DebugHttpPolicy {
    private static final Set<String> PAGES = Set.of("/", "/живое", "/шкура", "/pogoda", "/navyki", "/povyshenie");
    private static final long MAX_BODY = 1024 * 1024;
    private static final int MAX_QUERY = 8192;

    private DebugHttpPolicy() {}

    static boolean allowed(boolean loopback, int port, String host, String origin, String site, String mode,
                           String method, String route, String path, String query, String transfer, String length) {
        if (!loopback || (!("127.0.0.1:" + port).equals(host) && !("localhost:" + port).equals(host))) return false;
        if (!route.equals(path) || (query != null && query.length() > MAX_QUERY)) return false;
        if (origin != null && !("http://" + host).equals(origin)) return false;
        if (site != null && !site.equals("same-origin") && !site.equals("none")) return false;
        if (!"GET".equals(method) && !("POST".equals(method) && route.equals("/шкура.png"))) return false;
        if (transfer != null) return false;
        if (length != null) {
            try {
                long bytes = Long.parseLong(length);
                if (bytes < 0 || bytes > MAX_BODY || ("GET".equals(method) && bytes != 0)) return false;
            } catch (NumberFormatException invalid) {
                return false;
            }
        }
        // Only top-level HTML pages are public to the local browser; no cross-site navigation to actions.
        if (PAGES.contains(route) && "GET".equals(method) && query == null) return true;
        if ("navigate".equals(mode)) return false;
        return "same-origin".equals(site) || ("http://" + host).equals(origin);
    }
}
