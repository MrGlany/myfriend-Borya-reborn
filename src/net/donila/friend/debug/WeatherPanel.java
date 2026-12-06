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
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;
import net.donila.friend.McFriend;
import net.donila.friend.debug.Panel;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.task.RainTalk;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.level.ServerWorldProperties;

public final class WeatherPanel {
    private static final int ДОЛГО = 72000;
    private static final int СЛЕПОК = 10;
    private static final long СТАРЫЙ = 3000L;
    private static boolean включено;
    private static String код;
    private static int порт;
    private static List<String> сети;
    private static final AtomicReference<String> КНОПКА;
    private static volatile String мир;
    private static final Map<Integer, Object[]> БОРИ;
    private static final int МОЛНИЯ_ДАЛЬШЕ_НЕТ = 48;

    private WeatherPanel() {
    }

    public static void register() {
        if (!net.donila.friend.debug.DebugHttp.enabled()) {
            return;
        }
        включено = true;
        код = WeatherPanel.завестиКод();
        ServerTickEvents.END_SERVER_TICK.register(WeatherPanel::тик);
    }

    public static void routes(HttpServer server) {
        if (!включено) {
            return;
        }
        net.donila.friend.debug.DebugHttp.route(server, "/pogoda", WeatherPanel::страница);
        net.donila.friend.debug.DebugHttp.route(server, "/pogoda/data", WeatherPanel::данные);
        net.donila.friend.debug.DebugHttp.route(server, "/pogoda/set", WeatherPanel::кнопка);
    }

    public static void адреса(int port, List<String> сети) {
        if (!включено) {
            return;
        }
        порт = port;
        WeatherPanel.сети = List.copyOf(сети);
        StringBuilder файл = new StringBuilder("Окно погоды. Код: " + код + "\n\n");
        String здесь = "http://127.0.0.1:" + port + "/pogoda";
        McFriend.LOGGER.info("Погода, окно на этом компьютере: {}", здесь);
        файл.append("На этом компьютере: ").append(здесь).append('\n');
        for (String host : сети) {
            String там = "http://" + host + ":" + port + "/pogoda?k=" + код;
            McFriend.LOGGER.info("Погода, окно с телефона (тот же вайфай): {}", там);
            файл.append("С телефона (тот же вайфай): ").append(там).append('\n');
        }
        try {
            Path путь = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("окно-погоды.txt");
            Files.createDirectories(путь.getParent(), new FileAttribute[0]);
            Files.writeString(путь, (CharSequence)файл.toString(), StandardCharsets.UTF_8, new OpenOption[0]);
        }
        catch (IOException беда) {
            McFriend.LOGGER.warn("Погода: не записал окно-погоды.txt — {}", беда.getMessage());
        }
    }

    private static String завестиКод() {
        try {
            String первая;
            String был;
            Path путь = FabricLoader.getInstance().getGameDir().resolve("mcfriend").resolve("окно-погоды.txt");
            if (Files.exists(путь, new LinkOption[0]) && (был = (первая = Files.readAllLines(путь, StandardCharsets.UTF_8).get(0)).replaceAll("\\D", "")).length() == 4) {
                return был;
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return String.format(Locale.ROOT, "%04d", ThreadLocalRandom.current().nextInt(10000));
    }

    public static String кодОкна() {
        return код;
    }

    public static int порт() {
        return порт;
    }

    public static List<String> сети() {
        return сети;
    }

    private static void тик(MinecraftServer сервер) {
        ServerWorld верхний = сервер.getOverworld();
        String кнопка = КНОПКА.getAndSet(null);
        if (кнопка != null) {
            WeatherPanel.нажать(верхний, кнопка);
        }
        if (верхний.getTime() % 10L == 0L) {
            мир = WeatherPanel.слепокМира(верхний, (ServerWorldProperties)верхний.getLevelProperties());
        }
    }

    private static void нажать(ServerWorld верхний, String кнопка) {
        if (кнопка.startsWith("bolt-")) {
            WeatherPanel.молния(верхний, Integer.parseInt(кнопка.substring(5)));
            return;
        }
        switch (кнопка) {
            case "clear": {
                верхний.setWeather(72000, 0, false, false);
                Weather.навязано = null;
                break;
            }
            case "rain": {
                верхний.setWeather(0, 72000, true, false);
                Weather.навязано = Biome.Precipitation.RAIN;
                break;
            }
            case "thunder": {
                верхний.setWeather(0, 72000, true, true);
                Weather.навязано = Biome.Precipitation.RAIN;
                break;
            }
            case "snow": {
                верхний.setWeather(0, 72000, true, false);
                Weather.навязано = Biome.Precipitation.SNOW;
                break;
            }
            case "biome": {
                Weather.навязано = null;
                break;
            }
            default: {
                return;
            }
        }
        McFriend.LOGGER.info("Погода: из окна — {}", кнопка);
    }

    private static void молния(ServerWorld мир, int даль) {
        даль = MathHelper.clamp((int)даль, (int)2, (int)48);
        PlayerEntity ты = мир.getPlayers().isEmpty() ? null : (PlayerEntity)мир.getPlayers().get(0);
        BoryaEntity боря = null;
        double лучше = Double.MAX_VALUE;
        for (Entity e : мир.iterateEntities()) {
            BoryaEntity б;
            if (!(e instanceof BoryaEntity) || !(б = (BoryaEntity)e).isAlive()) continue;
            double d = ты == null ? 0.0 : б.squaredDistanceTo((Entity)ты);
            double д = d;
            if (!(д < лучше)) continue;
            лучше = д;
            боря = б;
        }
        if (боря == null) {
            McFriend.LOGGER.info("Погода: молния из окна — Бори в мире нет, не бью");
            return;
        }
        Vec3d он = боря.getPos();
        Vec3d прочь = ты == null ? Vec3d.ZERO : new Vec3d(он.x - ты.getX(), 0.0, он.z - ты.getZ());
        Vec3d куда = он.add((прочь.lengthSquared() < 1.0 ? new Vec3d(1.0, 0.0, 0.0) : прочь.normalize()).multiply((double)даль));
        int x = MathHelper.floor((double)куда.x);
        int z = MathHelper.floor((double)куда.z);
        int y = мир.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z);
        LightningEntity удар = (LightningEntity)EntityType.LIGHTNING_BOLT.create((World)мир);
        if (удар == null) {
            return;
        }
        удар.refreshPositionAfterTeleport((double)x + 0.5, (double)y, (double)z + 0.5);
        удар.setCosmetic(true);
        мир.spawnEntity((Entity)удар);
        McFriend.LOGGER.info("Погода: молния из окна — {} блоков от Бори, в {} {} {}", new Object[]{даль, x, y, z});
    }

    private static String слепокМира(ServerWorld верхний, ServerWorldProperties данные) {
        Biome.Precipitation навязано = Weather.навязано;
        int ещё = данные.isRaining() ? данные.getRainTime() : данные.getClearWeatherTime();
        return String.format(Locale.ROOT, "{\"дождь\":%b,\"гроза\":%b,\"сила\":%.2f,\"силаГрозы\":%.2f,\"навязано\":%s,\"минут\":%d}", данные.isRaining(), данные.isThundering(), Float.valueOf(верхний.getRainGradient(1.0f)), Float.valueOf(верхний.getThunderGradient(1.0f)), Panel.quote(навязано == null ? "" : (навязано == Biome.Precipitation.SNOW ? "снег везде" : "дождь везде")), ещё / 1200);
    }

    public static void боря(BoryaEntity who) {
        if (!включено || who.getWorld().isClient || who.getWorld().getTime() % 10L != 0L) {
            return;
        }
        Weather.Сводка с = who.погода().сейчас();
        BlockPos ноги = who.getBlockPos();
        BlockPos голова = Weather.голова(who);
        boolean игра = who.getWorld().hasRain(ноги) || who.getWorld().hasRain(голова);
        String биом = who.getWorld().getBiome(ноги).getKey().map(к -> к.getValue().getPath()).orElse("?");
        String json = String.format(Locale.ROOT, "{\"кто\":%d,\"словами\":%s,\"что\":%s,\"где\":%s,\"чем\":%s,\"даль\":%.0f,\"биом\":%s,\"игра\":%b,\"мокрый\":%b,\"уровень\":%d,\"укрытие\":%s,\"x\":%d,\"y\":%d,\"z\":%d}", who.getId(), Panel.quote(с.словами()), Panel.quote(с.что().слово), Panel.quote(с.где().слово), Panel.quote(с.чем().слово), с.даль(), Panel.quote(биом), игра, who.вода().мокрый(), who.вода().уровень(), Panel.quote(who.укрытие().словами()), ноги.getX(), ноги.getY(), ноги.getZ());
        БОРИ.put(who.getId(), new Object[]{System.currentTimeMillis(), json});
    }

    private static boolean свой(HttpExchange обмен) {
        InetAddress откуда = обмен.getRemoteAddress().getAddress();
        if (откуда != null && откуда.isLoopbackAddress()) {
            return true;
        }
        String запрос = обмен.getRequestURI().getRawQuery();
        return запрос != null && запрос.matches("(.*&)?k=" + код + "(&.*)?");
    }

    private static void страница(HttpExchange обмен) throws IOException {
        if (!"/pogoda".equals(обмен.getRequestURI().getPath()) && !"/pogoda/".equals(обмен.getRequestURI().getPath())) {
            WeatherPanel.отдать(обмен, 404, "text/plain; charset=utf-8", "нет такого".getBytes(StandardCharsets.UTF_8));
            return;
        }
        if (!WeatherPanel.свой(обмен)) {
            WeatherPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код: ?k=…".getBytes(StandardCharsets.UTF_8));
            return;
        }
        try (InputStream in = WeatherPanel.class.getResourceAsStream("/" + "assets/mcfriend/weather.html");){
            if (in == null) {
                WeatherPanel.отдать(обмен, 404, "text/plain; charset=utf-8", "weather.html не нашлась".getBytes(StandardCharsets.UTF_8));
                return;
            }
            WeatherPanel.отдать(обмен, 200, "text/html; charset=utf-8", in.readAllBytes());
        }
    }

    private static void данные(HttpExchange обмен) throws IOException {
        if (!WeatherPanel.свой(обмен)) {
            WeatherPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код".getBytes(StandardCharsets.UTF_8));
            return;
        }
        long сейчас = System.currentTimeMillis();
        StringBuilder json = new StringBuilder("{\"мир\":").append(мир).append(",\"бори\":[");
        boolean первый = true;
        for (Object[] слепок : БОРИ.values()) {
            if (сейчас - (Long)слепок[0] > 3000L) continue;
            json.append(первый ? "" : ",").append((String)слепок[1]);
            первый = false;
        }
        json.append("]}");
        WeatherPanel.отдать(обмен, 200, "application/json; charset=utf-8", json.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void кнопка(HttpExchange обмен) throws IOException {
        if (!WeatherPanel.свой(обмен)) {
            WeatherPanel.отдать(обмен, 403, "text/plain; charset=utf-8", "нужен код".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String запрос = обмен.getRequestURI().getRawQuery();
        String как = "";
        for (String пара : запрос == null ? new String[]{} : запрос.split("&")) {
            if (!пара.startsWith("how=")) continue;
            как = пара.substring(4);
        }
        if ("reset".equals(как)) {
            RainTalk.сброс();
            WeatherPanel.отдать(обмен, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
            return;
        }
        if (!как.matches("bolt-\\d{1,2}") && !List.of("clear", "rain", "thunder", "snow", "biome").contains(как)) {
            WeatherPanel.отдать(обмен, 400, "text/plain; charset=utf-8", "не понял кнопку".getBytes(StandardCharsets.UTF_8));
            return;
        }
        КНОПКА.set(как);
        WeatherPanel.отдать(обмен, 200, "text/plain; charset=utf-8", "ок".getBytes(StandardCharsets.UTF_8));
    }

    private static void отдать(HttpExchange обмен, int статус, String тип, byte[] тело) throws IOException {
        обмен.getResponseHeaders().add("Content-Type", тип);
        обмен.getResponseHeaders().add("Cache-Control", "no-store");
        обмен.sendResponseHeaders(статус, тело.length);
        try (OutputStream out = обмен.getResponseBody();){
            out.write(тело);
        }
    }

    static {
        код = "";
        сети = List.of();
        КНОПКА = new AtomicReference();
        мир = "{}";
        БОРИ = new ConcurrentHashMap<Integer, Object[]>();
    }
}

