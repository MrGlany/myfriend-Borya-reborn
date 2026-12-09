/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import net.donila.friend.McFriend;
import net.donila.friend.debug.SkillsPanel;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;

public final class TalkPanel {
    private static final int PORT = 7670;
    private static final int TRIES = 20;
    private static HttpServer server;
    private static int port;
    private static final AtomicReference<String[]> СКАЗАТЬ;
    private static final AtomicReference<Boolean> ЗА_МНОЙ;
    private static final AtomicReference<Identifier> ВНИМАНИЕ;
    private static final AtomicReference<String> ЗАБЫТЬ;
    private static final AtomicReference<String> СБРОСИТЬ;
    private static volatile Map<Identifier, Integer> ВСТРЕЧИ;
    private static volatile Map<Identifier, Long> МОЛЧИТ;

    private TalkPanel() {
    }

    public static void take(BoryaEntity who) {
        if (server == null) return;
        String[] фраза;
        Identifier кого;
        Identifier вид;
        String сбросить;
        String забыть;
        Boolean за = ЗА_МНОЙ.getAndSet(null);
        if (за != null) {
            who.flip("ходить за мной", за);
        }
        if ((забыть = (String)ЗАБЫТЬ.getAndSet(null)) != null) {
            if ("всех".equals(забыть)) {
                who.said().забыть();
            } else {
                Identifier вид2 = Identifier.tryParse((String)забыть);
                if (вид2 != null) {
                    who.said().забыть(вид2);
                }
            }
        }
        if ((сбросить = (String)СБРОСИТЬ.getAndSet(null)) != null && (вид = Identifier.tryParse((String)сбросить)) != null) {
            who.met().забыть(вид);
            who.said().забыть(вид);
            McFriend.LOGGER.info("Внимание: встречи с «{}» сброшены", вид);
        }
        if (who.age % 20 == 0) {
            ВСТРЕЧИ = who.met().снимок();
            МОЛЧИТ = TalkPanel.молчание(who);
        }
        if ((кого = (Identifier)ВНИМАНИЕ.getAndSet(null)) != null) {
            who.велеть(кого);
            McFriend.LOGGER.info("Внимание: велено посмотреть на «{}»", кого);
        }
        if ((фраза = (String[])СКАЗАТЬ.getAndSet(null)) != null) {
            who.bubble().сказать(фраза[0], фраза[1]);
            McFriend.LOGGER.info("Речь: Боря {} говорит «{}» голосом «{}»", new Object[]{who.getId(), фраза[0], фраза[1]});
        }
    }

    public static void start() {
        if (!net.donila.friend.debug.DebugHttp.enabled()) {
            return;
        }
        for (int step = 0; step < 20 && server == null; ++step) {
            try {
                HttpServer fresh = HttpServer.create(new InetSocketAddress("127.0.0.1", 7670 + step), 0);
                net.donila.friend.debug.DebugHttp.route(fresh, "/", TalkPanel::page);
                net.donila.friend.debug.DebugHttp.route(fresh, "/сказать", TalkPanel::say);
                net.donila.friend.debug.DebugHttp.route(fresh, "/выключатель", TalkPanel::flip);
                net.donila.friend.debug.DebugHttp.route(fresh, "/живое", TalkPanel::alivePage);
                net.donila.friend.debug.DebugHttp.route(fresh, "/звери", TalkPanel::alive);
                net.donila.friend.debug.DebugHttp.route(fresh, "/внимание", TalkPanel::notice);
                net.donila.friend.debug.DebugHttp.route(fresh, "/забыть", TalkPanel::forget);
                net.donila.friend.debug.DebugHttp.route(fresh, "/сбросить-встречи", TalkPanel::resetMet);
                WeatherPanel.routes(fresh);
                SkillsPanel.routes(fresh);
                fresh.setExecutor(null);
                fresh.start();
                server = fresh;
                port = 7670 + step;
                continue;
            }
            catch (IOException fresh) {
                // empty catch block
            }
        }
        if (server == null) {
            McFriend.LOGGER.warn("Речь: окно не поднялось, свободного порта не нашлось");
            return;
        }
        McFriend.LOGGER.info("Речь, окно на этом компьютере: http://127.0.0.1:{}/", port);

        WeatherPanel.адреса(port, List.of());
        SkillsPanel.адреса(port, List.of());
    }

    public static void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
        СКАЗАТЬ.set(null);
        ЗА_МНОЙ.set(null);
        ВНИМАНИЕ.set(null);
        ЗАБЫТЬ.set(null);
        СБРОСИТЬ.set(null);
        ВСТРЕЧИ = Map.of();
        МОЛЧИТ = Map.of();
    }

    private static List<String> lan() {
        ArrayList<String> found = new ArrayList<String>();
        try {
            for (NetworkInterface net : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!net.isUp() || net.isLoopback()) continue;
                for (InetAddress address : Collections.list(net.getInetAddresses())) {
                    if (!(address instanceof Inet4Address) || !address.isSiteLocalAddress()) continue;
                    found.add(address.getHostAddress());
                }
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return found;
    }

    private static void page(HttpExchange exchange) throws IOException {
        TalkPanel.страница(exchange, "assets/mcfriend/talk.html");
    }

    private static void страница(HttpExchange exchange, String путь) throws IOException {
        byte[] body;
        try (InputStream in = TalkPanel.class.getResourceAsStream("/" + путь);){
            if (in == null) {
                TalkPanel.send(exchange, 404, "text/plain; charset=utf-8", "страница не нашлась".getBytes(StandardCharsets.UTF_8));
                return;
            }
            body = in.readAllBytes();
        }
        TalkPanel.send(exchange, 200, "text/html; charset=utf-8", body);
    }

    private static void say(HttpExchange exchange) throws IOException {
        Map<String, String> есть = TalkPanel.query(exchange);
        String что = есть.getOrDefault("что", "").trim();
        if (что.isEmpty() || что.length() > 512) {
            TalkPanel.send(exchange, 400, "text/plain; charset=utf-8", "нечего говорить".getBytes(StandardCharsets.UTF_8));
            return;
        }
        СКАЗАТЬ.set(new String[]{что, есть.getOrDefault("как", "спокойно")});
        TalkPanel.send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static void alivePage(HttpExchange exchange) throws IOException {
        TalkPanel.страница(exchange, "assets/mcfriend/alive.html");
    }

    private static Map<Identifier, Long> молчание(BoryaEntity who) {
        HashMap<Identifier, Long> снимок = new HashMap<Identifier, Long>();
        long сейчас = who.getWorld().getTime();
        for (Identifier вид : Lines.звери().keySet()) {
            long тиков = who.said().ждать(вид, сейчас);
            if (тиков <= 0L) continue;
            снимок.put(вид, (тиков + 19L) / 20L);
        }
        return снимок;
    }

    private static void alive(HttpExchange exchange) throws IOException {
        StringBuilder json = new StringBuilder("[");
        boolean первый = true;
        for (Map.Entry<Identifier, String> зверь : Lines.звери().entrySet()) {
            int реплик;
            Identifier вид = зверь.getKey();
            if (Lines.ПЛЮХ.equals(вид) || Lines.ВЫЛЕЗ.equals(вид)) continue;
            boolean вода = Lines.ПЕРЕД_ВОДОЙ.equals(вид);
            boolean живой = !Lines.незверь(вид);
            boolean небо = Lines.СОЛНЦЕ.equals(вид) || Lines.ЛУНА.equals(вид);
            String зовут = вода ? "Вода — у края, плюхнулся, вылез" : зверь.getValue();
            int n = реплик = вода ? Lines.сколько(Lines.ПЕРЕД_ВОДОЙ) + Lines.сколько(Lines.ПЛЮХ) + Lines.сколько(Lines.ВЫЛЕЗ) : Lines.сколько(вид);
            if (!первый) {
                json.append(',');
            }
            первый = false;
            json.append("{\"вид\":\"").append(вид).append("\",\"зовут\":\"").append(TalkPanel.вJson(зовут)).append("\",\"группа\":\"").append(живой ? "звери" : "остальное").append("\",\"смотреть\":").append(живой || небо).append(",\"сброс\":").append(живой || небо).append(",\"реплик\":").append(реплик).append(",\"встреч\":").append(ВСТРЕЧИ.getOrDefault(вид, 0)).append(",\"молчит\":").append(МОЛЧИТ.getOrDefault(вид, 0L)).append('}');
        }
        json.append(']');
        TalkPanel.send(exchange, 200, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String вJson(String текст) {
        return текст.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static void notice(HttpExchange exchange) throws IOException {
        String вид = TalkPanel.query(exchange).getOrDefault("вид", "").trim();
        Identifier кто = Identifier.tryParse((String)вид);
        if (кто == null) {
            TalkPanel.send(exchange, 400, "text/plain; charset=utf-8", "не тот вид".getBytes(StandardCharsets.UTF_8));
            return;
        }
        ВНИМАНИЕ.set(кто);
        TalkPanel.send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static void forget(HttpExchange exchange) throws IOException {
        ЗАБЫТЬ.set(TalkPanel.query(exchange).getOrDefault("вид", "всех").trim());
        TalkPanel.send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static void resetMet(HttpExchange exchange) throws IOException {
        СБРОСИТЬ.set(TalkPanel.query(exchange).getOrDefault("вид", "").trim());
        TalkPanel.send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static void flip(HttpExchange exchange) throws IOException {
        String как = TalkPanel.query(exchange).getOrDefault("как", "0");
        ЗА_МНОЙ.set("1".equals(как) || "да".equals(как) || "true".equals(как));
        TalkPanel.send(exchange, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static Map<String, String> query(HttpExchange exchange) {
        HashMap<String, String> есть = new HashMap<String, String>();
        String строка = exchange.getRequestURI().getRawQuery();
        if (строка == null) {
            return есть;
        }
        for (String кусок : строка.split("&")) {
            int знак = кусок.indexOf(61);
            if (знак <= 0) continue;
            есть.put(URLDecoder.decode(кусок.substring(0, знак), StandardCharsets.UTF_8), URLDecoder.decode(кусок.substring(знак + 1), StandardCharsets.UTF_8));
        }
        return есть;
    }

    private static void send(HttpExchange exchange, int code, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", type);
        exchange.getResponseHeaders().add("Cache-Control", "no-store");
        exchange.sendResponseHeaders(code, body.length);
        try (OutputStream out = exchange.getResponseBody();){
            out.write(body);
        }
    }

    static {
        СКАЗАТЬ = new AtomicReference<>();
        ЗА_МНОЙ = new AtomicReference<>();
        ВНИМАНИЕ = new AtomicReference<>();
        ЗАБЫТЬ = new AtomicReference<>();
        СБРОСИТЬ = new AtomicReference<>();
        ВСТРЕЧИ = Map.of();
        МОЛЧИТ = Map.of();
    }
}

