package net.donila.friend.debug;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import net.fabricmc.loader.api.FabricLoader;

/** Explicitly enabled, development-only loopback HTTP tools. */
public final class DebugHttp {
    private static final int MAX_REQUEST_BYTES = 1024 * 1024;
    private DebugHttp() {}

    public static boolean enabled() {
        return FabricLoader.getInstance().isDevelopmentEnvironment()
                && Boolean.getBoolean("mcfriend.debugHttp");
    }

    public static void route(HttpServer server, String path, HttpHandler handler) {
        server.createContext(path, exchange -> {
            try {
                if (!allowed(exchange, path)) {
                    exchange.sendResponseHeaders(403, -1);
                    return;
                }
                exchange.getResponseHeaders().set("Cache-Control", "no-store");
                exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
                exchange.getResponseHeaders().set("X-Frame-Options", "DENY");
                handler.handle(exchange);
            } finally {
                exchange.close();
            }
        });
    }

    private static boolean allowed(HttpExchange exchange, String path) {
        if (!enabled() || !exchange.getRemoteAddress().getAddress().isLoopbackAddress()) return false;
        String host = exchange.getRequestHeaders().getFirst("Host");
        int port = exchange.getLocalAddress().getPort();
        if (!("127.0.0.1:" + port).equals(host) && !("localhost:" + port).equals(host)) return false;
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        String site = exchange.getRequestHeaders().getFirst("Sec-Fetch-Site");
        if (origin != null && !origin.equals("http://" + host)) return false;
        if (site != null && !site.equals("same-origin") && !site.equals("none")) return false;
        if (!path.equals(exchange.getRequestURI().getPath())) return false;
        String method = exchange.getRequestMethod();
        boolean page = path.equals("/") || path.equals("/живое") || path.equals("/шкура")
                || path.equals("/pogoda") || path.equals("/navyki") || path.equals("/povyshenie");
        if (!(page && method.equals("GET")) && !"same-origin".equals(site)
                && !("http://" + host).equals(origin)
                && !"1".equals(exchange.getRequestHeaders().getFirst("X-McFriend-Debug"))) return false;
        if (!method.equals("GET") && !method.equals("POST")) return false;
        if (exchange.getRequestHeaders().getFirst("Transfer-Encoding") != null) return false;
        String length = exchange.getRequestHeaders().getFirst("Content-Length");
        if (length != null) {
            try {
                long n = Long.parseLong(length);
                if (n < 0 || n > MAX_REQUEST_BYTES) return false;
            } catch (NumberFormatException invalid) {
                return false;
            }
        }
        // Mutations are made by same-origin fetch calls in the developer UI.
        // Reject direct browser navigations to non-page paths.
        String mode = exchange.getRequestHeaders().getFirst("Sec-Fetch-Mode");
        if ("navigate".equals(mode) && exchange.getRequestURI().getRawQuery() != null) return false;
        return true;
    }
}
