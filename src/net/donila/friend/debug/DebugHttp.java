package net.donila.friend.debug;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

/** Explicitly enabled local developer HTTP tools, never available on dedicated servers. */
public final class DebugHttp {
    private DebugHttp() {}

    public static boolean enabled() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isDevelopmentEnvironment() && loader.getEnvironmentType() == EnvType.CLIENT
                && Boolean.getBoolean("mcfriend.debugHttp");
    }

    public static void route(HttpServer server, String path, HttpHandler handler) {
        server.createContext(path, exchange -> {
            try {
                var headers = exchange.getRequestHeaders();
                if (!enabled() || !DebugHttpPolicy.allowed(
                        exchange.getRemoteAddress().getAddress().isLoopbackAddress(),
                        exchange.getLocalAddress().getPort(), headers.getFirst("Host"),
                        headers.getFirst("Origin"), headers.getFirst("Sec-Fetch-Site"),
                        headers.getFirst("Sec-Fetch-Mode"), exchange.getRequestMethod(),
                        path, exchange.getRequestURI().getPath(), exchange.getRequestURI().getRawQuery(),
                        headers.getFirst("Transfer-Encoding"), headers.getFirst("Content-Length"))) {
                    exchange.sendResponseHeaders(403, -1);
                    return;
                }
                exchange.getResponseHeaders().set("Cache-Control", "no-store");
                exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
                exchange.getResponseHeaders().set("X-Frame-Options", "DENY");
                exchange.getResponseHeaders().set("Referrer-Policy", "no-referrer");
                exchange.getResponseHeaders().set("Content-Security-Policy",
                        "default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'; "
                                + "img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; form-action 'self'; base-uri 'none'");
                try {
                    handler.handle(exchange);
                } catch (IllegalArgumentException invalid) {
                    exchange.sendResponseHeaders(400, -1);
                }
            } finally {
                exchange.close();
            }
        });
    }
}
