/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.debug;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.debug.WeatherPanel;
import net.donila.friend.skills.SkillTiers;
import net.fabricmc.loader.api.FabricLoader;

public final class SkillsPanel {
    private static boolean включено;
    private static final java.util.concurrent.ArrayBlockingQueue<Change> CHANGES = new java.util.concurrent.ArrayBlockingQueue<>(64);
    private static volatile String tiers = "{}";
    private static volatile String progress = "{}";
    private record Change(String branch, int level, boolean increase) {}

    private SkillsPanel() {
    }

    public static void register() {
        включено = net.donila.friend.debug.DebugHttp.enabled();
        if (включено) {
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(SkillsPanel::tick);
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> resetSession());
        }
    }

    private static void resetSession() {
        CHANGES.clear();
        tiers = "{}";
        progress = "{}";
    }

    private static void tick(net.minecraft.server.MinecraftServer server) {
        if (server.isDedicated()) return;
        var host = server.getPlayerManager().getPlayerList().stream()
                .filter(p -> server.isHost(p.getGameProfile())).findFirst().orElse(null);
        if (host == null) { resetSession(); return; }
        net.donila.friend.skills.WorldSkills.под(host.getUuid());
        try {
            Change change;
            for (int i = 0; i < 16 && (change = CHANGES.poll()) != null; i++) {
                for (String branch : SkillTiers.ВЕТКИ) {
                    if (!"all".equals(change.branch()) && !branch.equals(change.branch())) continue;
                    if (change.increase()) SkillTiers.повысить(branch);
                    else SkillTiers.поставить(branch, change.level());
                }
            }
            if (server.getTicks() % 5 == 0) {
                StringBuilder t = new StringBuilder("{"), p = new StringBuilder("{");
                for (String branch : SkillTiers.ВЕТКИ) {
                    if (t.length() > 1) { t.append(','); p.append(','); }
                    t.append(Panel.quote(branch)).append(':').append(SkillTiers.ступень(branch));
                    p.append(Panel.quote(branch)).append(":[").append(SkillTiers.ступень(branch))
                            .append(',').append(SkillTiers.показано(branch)).append(']');
                }
                tiers = t.append('}').toString();
                progress = p.append('}').toString();
            }
        } finally {
            net.donila.friend.skills.WorldSkills.назад();
        }
    }

    public static void routes(HttpServer server) {
        if (!включено) {
            return;
        }
        net.donila.friend.debug.DebugHttp.route(server, "/navyki", SkillsPanel::страница);
        net.donila.friend.debug.DebugHttp.route(server, "/navyki/data", SkillsPanel::данные);
        net.donila.friend.debug.DebugHttp.route(server, "/navyki/set", SkillsPanel::поставить);
        net.donila.friend.debug.DebugHttp.route(server, "/povyshenie", SkillsPanel::страницаПовышения);
        net.donila.friend.debug.DebugHttp.route(server, "/povyshenie/data", SkillsPanel::данныеПовышения);
        net.donila.friend.debug.DebugHttp.route(server, "/povyshenie/up", SkillsPanel::повысить);
    }

    public static void адреса(int port, List<String> сети) {
        if (!включено) {
            return;
        }
        String код = WeatherPanel.кодОкна();
        StringBuilder файл = new StringBuilder("Окно ступеней навыков. Код: " + код + "\n\n");
        String здесь = "http://127.0.0.1:" + port + "/navyki";
        McFriend.LOGGER.info("Навыки, окно ступеней на этом компьютере: {}", здесь);
        файл.append("На этом компьютере: ").append(здесь).append('\n');
        for (String host : сети) {
            String там = "http://" + host + ":" + port + "/navyki?k=" + код;
            McFriend.LOGGER.info("Навыки, окно ступеней с телефона (тот же вайфай): {}", там);
            файл.append("С телефона (тот же вайфай): ").append(там).append('\n');
        }
        SkillsPanel.записать("окно-навыков.txt", файл.toString());
        StringBuilder файл2 = new StringBuilder("Окно повышения навыков. Код: " + код + "\n\n");
        String здесь2 = "http://127.0.0.1:" + port + "/povyshenie";
        McFriend.LOGGER.info("Навыки, окно повышения на этом компьютере: {}", здесь2);
        файл2.append("На этом компьютере: ").append(здесь2).append('\n');
        for (String host : сети) {
            String там = "http://" + host + ":" + port + "/povyshenie?k=" + код;
            McFriend.LOGGER.info("Навыки, окно повышения с телефона (тот же вайфай): {}", там);
            файл2.append("С телефона (тот же вайфай): ").append(там).append('\n');
        }
        SkillsPanel.записать("окно-повышения.txt", файл2.toString());
    }

    private static void записать(String имя, String текст) {
        try {
            Path путь = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve(имя);
            Files.createDirectories(путь.getParent(), new FileAttribute[0]);
            Files.writeString(путь, (CharSequence)текст, StandardCharsets.UTF_8, new OpenOption[0]);
        }
        catch (IOException беда) {
            McFriend.LOGGER.warn("Навыки: не записал {} — {}", имя, беда.getMessage());
        }
    }

    private static boolean свой(HttpExchange обмен) {
        return обмен.getRemoteAddress().getAddress().isLoopbackAddress();
    }

    private static void страница(HttpExchange обмен) throws IOException {
        String путь = обмен.getRequestURI().getPath();
        if (!"/navyki".equals(путь) && !"/navyki/".equals(путь)) {
            SkillsPanel.отдать(обмен, 404, "text/plain; charset=utf-8", "нет такого");
            return;
        }
        if (!SkillsPanel.свой(обмен)) {
            SkillsPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код: ?k=…");
            return;
        }
        try (InputStream in = SkillsPanel.class.getResourceAsStream("/" + "assets/mcfriend/navyki.html");){
            if (in == null) {
                SkillsPanel.отдать(обмен, 404, "text/plain; charset=utf-8", "navyki.html не нашлась");
                return;
            }
            SkillsPanel.отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
        }
    }

    private static void данные(HttpExchange обмен) throws IOException {
        if (!SkillsPanel.свой(обмен)) {
            SkillsPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код");
            return;
        }
        SkillsPanel.отдать(обмен, 200, "application/json; charset=utf-8", tiers);
    }

    private static void поставить(HttpExchange обмен) throws IOException {
        if (!SkillsPanel.свой(обмен)) {
            SkillsPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код");
            return;
        }
        String запрос = обмен.getRequestURI().getRawQuery();
        String ветка = "";
        int n = 0;
        for (String пара : запрос == null ? new String[]{} : запрос.split("&")) {
            if (пара.startsWith("branch=")) {
                ветка = пара.substring(7);
                continue;
            }
            if (!пара.startsWith("n=")) continue;
            try {
                n = Integer.parseInt(пара.substring(2));
            }
            catch (NumberFormatException не) {
                n = 0;
            }
        }
        if (n < 1 || n > 5 || !"all".equals(ветка) && !SkillTiers.есть(ветка)) {
            SkillsPanel.отдать(обмен, 400, "text/plain; charset=utf-8", "не понял: ветка и ступень 1–5");
            return;
        }
        if (!CHANGES.offer(new Change(ветка, n, false))) { обмен.sendResponseHeaders(429, -1); return; }
        SkillsPanel.отдать(обмен, 200, "text/plain; charset=utf-8", "ок");
    }

    private static void страницаПовышения(HttpExchange обмен) throws IOException {
        String путь = обмен.getRequestURI().getPath();
        if (!"/povyshenie".equals(путь) && !"/povyshenie/".equals(путь)) {
            SkillsPanel.отдать(обмен, 404, "text/plain; charset=utf-8", "нет такого");
            return;
        }
        if (!SkillsPanel.свой(обмен)) {
            SkillsPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код: ?k=…");
            return;
        }
        try (InputStream in = SkillsPanel.class.getResourceAsStream("/" + "assets/mcfriend/povyshenie.html");){
            if (in == null) {
                SkillsPanel.отдать(обмен, 404, "text/plain; charset=utf-8", "povyshenie.html не нашлась");
                return;
            }
            SkillsPanel.отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
        }
    }

    private static void данныеПовышения(HttpExchange обмен) throws IOException {
        if (!SkillsPanel.свой(обмен)) {
            SkillsPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код");
            return;
        }
        SkillsPanel.отдать(обмен, 200, "application/json; charset=utf-8", progress);
    }

    private static void повысить(HttpExchange обмен) throws IOException {
        if (!SkillsPanel.свой(обмен)) {
            SkillsPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код");
            return;
        }
        String запрос = обмен.getRequestURI().getRawQuery();
        String ветка = "";
        for (String пара : запрос == null ? new String[]{} : запрос.split("&")) {
            if (!пара.startsWith("branch=")) continue;
            ветка = пара.substring(7);
        }
        if (!"all".equals(ветка) && !SkillTiers.есть(ветка)) {
            SkillsPanel.отдать(обмен, 400, "text/plain; charset=utf-8", "не понял ветку");
            return;
        }
        if (!CHANGES.offer(new Change(ветка, 0, true))) { обмен.sendResponseHeaders(429, -1); return; }
        SkillsPanel.отдать(обмен, 200, "text/plain; charset=utf-8", "ок");
    }

    private static void отдать(HttpExchange обмен, int статус, String тип, String тело) throws IOException {
        SkillsPanel.отдать(обмен, статус, тип, тело.getBytes(StandardCharsets.UTF_8));
    }

    private static void отдать(HttpExchange обмен, int статус, String тип, byte[] тело) throws IOException {
        обмен.getResponseHeaders().add("Content-Type", тип);
        обмен.getResponseHeaders().add("Cache-Control", "no-store");
        обмен.sendResponseHeaders(статус, тело.length);
        try (OutputStream out = обмен.getResponseBody();){
            out.write(тело);
        }
    }
}

