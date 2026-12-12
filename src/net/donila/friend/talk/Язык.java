/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.talk;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import net.donila.friend.McFriend;

/**
 * Язык интерфейса и реплик.
 *
 * <p>Игра сама присылает выбранный язык клиента. Если это английский,
 * {@link #т(String)} подставляет перевод из {@code lang/ui_en.json}, а
 * {@link Lines} читает реплики из папки {@code lines_en}. Русский остаётся
 * языком по умолчанию: незнакомые строки возвращаются как есть.
 */
public final class Язык {
    private static final Gson GSON = new Gson();
    private static final String DEFAULT = "ru_ru";
    private static final ThreadLocal<String> код = ThreadLocal.withInitial(() -> DEFAULT);
    private static volatile Map<String, String> словарь;
    private static final class UiResources {
        static final Map<String, String> RU = load("ru_ru.json");
        static final Map<String, String> EN = load("en_us.json");
    }

    /** Stable resource key for plain-string client UI, respecting the existing language scope. */
    /** Canonical Russian label for compatibility with historical status audit. */
    public static String uiRussian(String key) {
        return UiResources.RU.getOrDefault(key, key);
    }

    public static String ui(String key) {
        Map<String, String> selected = английский() ? UiResources.EN : UiResources.RU;
        return selected.getOrDefault(key, UiResources.RU.getOrDefault(key, key));
    }

    private Язык() {
    }

    /** Client UI preference; does not affect the integrated or dedicated server thread. */
    public static void установить(String язык) {
        код.set(normalize(язык));
    }

    public static String normalize(String language) {
        return language != null && language.trim().toLowerCase(java.util.Locale.ROOT).startsWith("en")
                ? "en_us" : DEFAULT;
    }

    public static String код() { return код.get(); }
    public static boolean английский() { return "en_us".equals(код()); }

    public static String для(net.minecraft.server.network.ServerPlayerEntity player) {
        return player == null ? DEFAULT : normalize(player.getClientOptions().language());
    }

    /** Nested lexical scope: callbacks and exceptional exits restore the previous context. */
    public static Scope scope(String language) {
        String previous = код();
        установить(language);
        return new Scope(previous);
    }

    public static Scope scope(net.donila.friend.entity.BoryaEntity companion) {
        return scope(companion.dialogueLanguage());
    }

    public static final class Scope implements AutoCloseable {
        private final String previous;
        private boolean closed;
        private Scope(String previous) { this.previous = previous; }
        @Override public void close() {
            if (!closed) {
                closed = true;
                код.set(previous);
            }
        }
    }

    public static String т(net.minecraft.server.network.ServerPlayerEntity player, String russian) {
        try (Scope ignored = scope(для(player))) { return т(russian); }
    }

    /** Перевод строки интерфейса. Неизвестные строки не трогаем. */
    public static String т(String русский) {
        if (русский == null || русский.isEmpty()) return русский;
        if (русский.startsWith("mcfriend.skill_text.") || русский.startsWith("mcfriend.wheel_text.")) {
            return ui(русский);
        }
        if (!английский()) return русский;
        Map<String, String> карта = словарь();
        String перевод = карта.get(русский);
        return перевод == null || перевод.isEmpty() ? русский : перевод;
    }

    private static Map<String, String> словарь() {
        Map<String, String> готовый = словарь;
        if (готовый != null) {
            return готовый;
        }
        готовый = load("ui_en.json");
        словарь = готовый;
        return готовый;
    }

    private static Map<String, String> load(String file) {
        HashMap<String, String> новый = new HashMap<>();
        try (InputStream in = Язык.class.getResourceAsStream("/assets/mcfriend/lang/" + file)) {
            if (in != null) {
                Map<String, String> прочитанный = GSON.fromJson(
                    new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {}.getType());
                if (прочитанный != null) {
                    новый.putAll(прочитанный);
                }
            }
        } catch (Exception беда) {
            McFriend.LOGGER.warn("Borya: failed to load language resource {}: {}", file, беда.toString());
        }
        return Collections.unmodifiableMap(новый);
    }
}
