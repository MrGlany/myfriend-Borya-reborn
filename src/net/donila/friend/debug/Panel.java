/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.donila.friend.McFriend;
import net.donila.friend.task.RainTalk;
import net.fabricmc.loader.api.FabricLoader;

public final class Panel {
    private static final int PORT = 7654;
    private static final int TRIES = 5;
    private static HttpServer server;
    private static int port;
    private static final Map<Integer, String> snapshots;
    private static final java.util.concurrent.ArrayBlockingQueue<Edit> edits;
    private static final java.util.concurrent.ArrayBlockingQueue<Flip> flips;
    private static final java.util.concurrent.ArrayBlockingQueue<Forget> forgets;
    private static final String[] BROWSERS;

    private Panel() {
    }

    public static boolean running() {
        return server != null;
    }

    public static String address() {
        return "http://127.0.0.1:" + port + "/";
    }

    public static void start(boolean openBrowser) {
        if (!net.donila.friend.debug.DebugHttp.enabled()) {
            return;
        }
        for (int step = 0; step < 5 && server == null; ++step) {
            try {
                HttpServer fresh = HttpServer.create(new InetSocketAddress("127.0.0.1", 7654 + step), 0);
                net.donila.friend.debug.DebugHttp.route(fresh, "/", Panel::page);
                net.donila.friend.debug.DebugHttp.route(fresh, "/данные", Panel::data);
                net.donila.friend.debug.DebugHttp.route(fresh, "/правка", Panel::edit);
                net.donila.friend.debug.DebugHttp.route(fresh, "/выключатель", Panel::flip);
                net.donila.friend.debug.DebugHttp.route(fresh, "/забыть", Panel::forget);
                net.donila.friend.debug.DebugHttp.route(fresh, "/сброс", Panel::сброс);
                fresh.setExecutor(null);
                fresh.start();
                server = fresh;
                port = 7654 + step;
                continue;
            }
            catch (IOException iOException) {
                // empty catch block
            }
        }
        if (server == null) {
            McFriend.LOGGER.warn("Отладочное окно: не нашлось свободного порта, пропускаю");
            return;
        }
        McFriend.LOGGER.info("Отладочное окно: {}", Panel.address());
        if (openBrowser) {
            Panel.open();
        }
    }

    public static void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        snapshots.clear();
        edits.clear();
        flips.clear();
        forgets.clear();
    }

    private static void open() {
        for (String browser : BROWSERS) {
            boolean bare;
            if (browser == null) continue;
            boolean bl = bare = !browser.contains("\\") && !browser.contains("/");
            if (!bare && !Files.isExecutable(Path.of(browser, new String[0]))) continue;
            try {
                new ProcessBuilder(browser, "--app=" + Panel.address(), "--window-size=780,920").start();
                McFriend.LOGGER.info("Отладочное окно: открыл отдельным окном");
                return;
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
        try {
            Desktop desktop;
            Desktop desktop2 = desktop = Desktop.isDesktopSupported() ? Desktop.getDesktop() : null;
            if (desktop != null && desktop.isSupported(Desktop.Action.BROWSE)) {
                desktop.browse(URI.create(Panel.address()));
                McFriend.LOGGER.info("Отладочное окно: браузера для отдельного окна не нашлось, открыл вкладкой");
                return;
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        McFriend.LOGGER.info("Отладочное окно: открой сам — {}", Panel.address());
    }

    public static void publish(int who, String json) {
        if (server != null) snapshots.put(who, json);
    }

    public static void forget(int who) {
        snapshots.remove(who);
        edits.removeIf(e -> e.who() == who);
        flips.removeIf(e -> e.who() == who);
        forgets.removeIf(e -> e.who() == who);
    }

    public static List<Edit> take(int who) {
        Edit one;
        ArrayList<Edit> mine = null;
        for (int left = edits.size(); left > 0 && (one = edits.poll()) != null; --left) {
            if (one.who() != who) {
                edits.offer(one);
                continue;
            }
            if (mine == null) {
                mine = new ArrayList<Edit>(1);
            }
            mine.add(one);
        }
        return mine == null ? List.of() : mine;
    }

    public static List<Forget> forgets(int who) {
        Forget one;
        ArrayList<Forget> mine = null;
        for (int left = forgets.size(); left > 0 && (one = forgets.poll()) != null; --left) {
            if (one.who() != who) {
                forgets.offer(one);
                continue;
            }
            if (mine == null) {
                mine = new ArrayList<Forget>(1);
            }
            mine.add(one);
        }
        return mine == null ? List.of() : mine;
    }

    public static List<Flip> flips(int who) {
        Flip one;
        ArrayList<Flip> mine = null;
        for (int left = flips.size(); left > 0 && (one = flips.poll()) != null; --left) {
            if (one.who() != who) {
                flips.offer(one);
                continue;
            }
            if (mine == null) {
                mine = new ArrayList<Flip>(1);
            }
            mine.add(one);
        }
        return mine == null ? List.of() : mine;
    }

    private static void page(HttpExchange exchange) throws IOException {
        byte[] body;
        try (InputStream in = Panel.class.getResourceAsStream("/" + "assets/mcfriend/panel.html");){
            if (in == null) {
                Panel.send(exchange, 404, "text/plain; charset=utf-8", "panel.html не нашлась в моде".getBytes(StandardCharsets.UTF_8));
                return;
            }
            body = in.readAllBytes();
        }
        Panel.send(exchange, 200, "text/html; charset=utf-8", body);
    }

    private static void data(HttpExchange exchange) throws IOException {
        StringBuilder json = new StringBuilder("[");
        boolean first = true;
        for (String one : snapshots.values()) {
            if (!first) {
                json.append(',');
            }
            json.append(one);
            first = false;
        }
        json.append(']');
        Panel.send(exchange, 200, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void edit(HttpExchange exchange) throws IOException {
        Map<String, String> query = Panel.parse(exchange.getRequestURI().getRawQuery());
        try {
            int who = Integer.parseInt(query.getOrDefault("кто", ""));
            String what = query.getOrDefault("что", "");
            double much = Double.parseDouble(query.getOrDefault("сколько", ""));
            if (what.isEmpty() || !Double.isFinite(much) || !snapshots.containsKey(who)) {
                throw new IllegalArgumentException("invalid meter or entity");
            }
            if (!edits.offer(new Edit(who, what, much))) { exchange.sendResponseHeaders(429, -1); return; }
            Panel.send(exchange, 200, "text/plain; charset=utf-8", "принято".getBytes(StandardCharsets.UTF_8));
        }
        catch (RuntimeException wrong) {
            Panel.send(exchange, 400, "text/plain; charset=utf-8", ("не понял правку: " + wrong.getMessage()).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void forget(HttpExchange exchange) throws IOException {
        Map<String, String> query = Panel.parse(exchange.getRequestURI().getRawQuery());
        try {
            int who = Integer.parseInt(query.getOrDefault("кто", ""));
            long what = Long.parseLong(query.getOrDefault("что", ""));
            if (!snapshots.containsKey(who)) { exchange.sendResponseHeaders(400, -1); return; }
            if (!forgets.offer(new Forget(who, what))) { exchange.sendResponseHeaders(429, -1); return; }
            Panel.send(exchange, 200, "text/plain; charset=utf-8", "принято".getBytes(StandardCharsets.UTF_8));
        }
        catch (RuntimeException wrong) {
            Panel.send(exchange, 400, "text/plain; charset=utf-8", ("не понял крестик: " + wrong.getMessage()).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void flip(HttpExchange exchange) throws IOException {
        Map<String, String> query = Panel.parse(exchange.getRequestURI().getRawQuery());
        try {
            int who = Integer.parseInt(query.getOrDefault("кто", ""));
            String what = query.getOrDefault("что", "");
            String how = query.getOrDefault("как", "");
            if (what.isEmpty()) {
                throw new IllegalArgumentException("без имени выключателя");
            }
            if (!how.equals("0") && !how.equals("1")) {
                throw new IllegalArgumentException("«как» должно быть 0 или 1");
            }
            if (!snapshots.containsKey(who)) { exchange.sendResponseHeaders(400, -1); return; }
            if (!flips.offer(new Flip(who, what, how.equals("1")))) { exchange.sendResponseHeaders(429, -1); return; }
            Panel.send(exchange, 200, "text/plain; charset=utf-8", "принято".getBytes(StandardCharsets.UTF_8));
        }
        catch (RuntimeException wrong) {
            Panel.send(exchange, 400, "text/plain; charset=utf-8", ("не понял выключатель: " + wrong.getMessage()).getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void сброс(HttpExchange exchange) throws IOException {
        RainTalk.сброс();
        Panel.send(exchange, 200, "text/plain; charset=utf-8", "принято".getBytes(StandardCharsets.UTF_8));
    }

    private static Map<String, String> parse(String query) {
        HashMap<String, String> out = new HashMap<String, String>();
        if (query == null || query.isEmpty()) {
            return out;
        }
        for (String pair : query.split("&")) {
            int at = pair.indexOf(61);
            if (at <= 0) continue;
            out.put(URLDecoder.decode(pair.substring(0, at), StandardCharsets.UTF_8), URLDecoder.decode(pair.substring(at + 1), StandardCharsets.UTF_8));
        }
        return out;
    }

    private static void send(HttpExchange exchange, int code, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", type);
        exchange.getResponseHeaders().add("Cache-Control", "no-store");
        exchange.sendResponseHeaders(code, body.length);
        try (OutputStream out = exchange.getResponseBody();){
            out.write(body);
        }
    }

    public static String quote(String raw) {
        StringBuilder out = new StringBuilder("\"");
        block7: for (int i = 0; i < raw.length(); ++i) {
            char c = raw.charAt(i);
            switch (c) {
                case '\"': {
                    out.append("\\\"");
                    continue block7;
                }
                case '\\': {
                    out.append("\\\\");
                    continue block7;
                }
                case '\n': {
                    out.append("\\n");
                    continue block7;
                }
                case '\r': {
                    out.append("\\r");
                    continue block7;
                }
                case '\t': {
                    out.append("\\t");
                    continue block7;
                }
                default: {
                    if (c < ' ') {
                        out.append(String.format("\\u%04x", c));
                        continue block7;
                    }
                    out.append(c);
                }
            }
        }
        return out.append('\"').toString();
    }

    static {
        snapshots = new ConcurrentHashMap<Integer, String>();
        edits = new java.util.concurrent.ArrayBlockingQueue<>(128);
        flips = new java.util.concurrent.ArrayBlockingQueue<>(128);
        forgets = new java.util.concurrent.ArrayBlockingQueue<>(128);
        BROWSERS = new String[]{"C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe", "C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe", System.getenv("LOCALAPPDATA") + "\\Google\\Chrome\\Application\\chrome.exe", "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe", "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe", "chrome", "msedge"};
    }

    public record Edit(int who, String meter, double value) {
    }

    public record Forget(int who, long entry) {
    }

    public record Flip(int who, String name, boolean on) {
    }
}

