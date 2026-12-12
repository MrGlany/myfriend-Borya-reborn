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
 * Interface and dialogue language, isolated per client/owner context.
 * All interface translations come from the standard ru_ru/en_us resources.
 * The compatibility lookup resolves older raw status strings to the same resource keys.
 * Dialogue scripts remain separate in Lines.
 */
public final class Язык {
    private static final Gson GSON = new Gson();
    private static final String DEFAULT = "ru_ru";
    private static final ThreadLocal<String> код = ThreadLocal.withInitial(() -> DEFAULT);
    private static final class UiResources {
        static final Map<String, String> RU = load("ru_ru.json");
        static final Map<String, String> EN = load("en_us.json");
        static final Map<String, String> BY_RUSSIAN = indexRussian(RU);
    }

    private static Map<String, String> indexRussian(Map<String, String> russian) {
        Map<String, String> result = new HashMap<>();
        Map<String, String> sorted = new java.util.TreeMap<>(russian);
        sorted.forEach((key, value) -> result.putIfAbsent(value, key));
        // Explicit migrated text takes priority where older UI wording differed.
        sorted.forEach((key, value) -> {
            if (key.startsWith("mcfriend.text.")) result.put(value, key);
        });
        return Collections.unmodifiableMap(result);
    }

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

    /**
     * Resolve a stable resource key or an older raw display string.
     * Raw task labels and folder names remain accepted for compatibility.
     * Unknown text is returned unchanged (for example player names).
     */
    public static String т(String text) {
        if (text == null || text.isEmpty()) return text;
        if (UiResources.RU.containsKey(text)) return ui(text);
        if (!английский()) return text;
        String key = UiResources.BY_RUSSIAN.get(text);
        return key == null ? text : ui(key);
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
