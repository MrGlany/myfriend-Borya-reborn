/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.mind;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import net.donila.friend.McFriend;
import net.fabricmc.loader.api.FabricLoader;

public class Settings {
    public double hearingRange = 16.0;
    public boolean explain = true;
    public boolean showPaths = true;
    public boolean lay = false;
    public int layPause = 8;
    public int ownLoading = 4;
    /** ECONOMIC, BALANCED, MAXIMUM; restart the world after changing. */
    public String navigationProfile = "BALANCED";
    public double satietyPerMinute = 0.5;
    public double attentionPerMinute = 0.2;
    public double energyPerMinute = 0.14285714285714285;
    public int eatPause = 6;
    public int talkPause = 30;
    public double pickupReach = 1.5;
    public boolean panelOpen = false;
    /**
     * Ограничивает обычные социальные реакции. Даже при false доступ к мешку,
     * удалённому окну и явным приказам остаётся только у владельца.
     */
    public boolean ownerOnly = true;
    // Лёгкая графика для слабых ПК: без blur/framebuffer и тяжёлого шейдера окна.
    public boolean lowGraphics = false;
    /** Optional client-only check of public GitHub releases; never required for gameplay. */
    public boolean checkForUpdates = true;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile Settings current;
    public double idleStandMinSeconds = 4.0;
    public double idleStandMaxSeconds = 15.0;
    public double idleStandAgainChance = 0.4;
    public double idleShortWalkChance = 0.7;
    public double idleLookAroundMinSeconds = 1.5;
    public double idleLookAroundMaxSeconds = 5.0;
    public double idleStepAsideChance = 0.15;

    public int layPause() {
        return Math.max(0, Math.min(40, this.layPause));
    }

    public int ownLoading() {
        return Math.max(2, Math.min(10, this.ownLoading));
    }

    public double satietyPerMinute() {
        return Math.max(0.0, Math.min(10.0, this.satietyPerMinute));
    }

    public double energyPerMinute() {
        return Math.max(0.0, Math.min(10.0, this.energyPerMinute));
    }

    public double attentionPerMinute() {
        return Math.max(0.0, Math.min(10.0, this.attentionPerMinute));
    }

    public int eatPause() {
        return Math.max(1, Math.min(40, this.eatPause));
    }

    public int talkPause() {
        return Math.max(0, Math.min(200, this.talkPause));
    }

    public double pickupReach() {
        return Math.max(0.0, Math.min(8.0, this.pickupReach));
    }

    public static synchronized Settings get() {
        if (current == null) {
            current = Settings.load();
        }
        return current;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("mcfriend.json");
    }

    private static Settings load() {
        Path path = Settings.file();
        if (Files.exists(path, new LinkOption[0])) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                JsonObject data = JsonParser.parseString(json).getAsJsonObject();
                Settings loaded = GSON.fromJson(data, Settings.class);
                if (loaded != null) {
                    // Удаляем устаревшие поля внешнего диалога из существующего конфига.
                    boolean migrated = removeLegacyFields(data);
                    boolean repaired = loaded.repairNonFinite();
                    if (migrated || repaired) loaded.save();
                    McFriend.LOGGER.info("Настройки прочитаны: {}", path);
                    return loaded;
                }
            }
            catch (Exception e) {
                McFriend.LOGGER.warn("Не смог прочитать {}, беру значения по умолчанию: {}", path, e.getClass().getSimpleName());
            }
        }
        Settings fresh = new Settings();
        fresh.save();
        return fresh;
    }

    /** Keep valid settings; repair only non-finite numeric values before use or JSON serialization. */
    boolean repairNonFinite() {
        Settings defaults = new Settings();
        boolean changed = false;
        if (!Double.isFinite(hearingRange)) { hearingRange = defaults.hearingRange; changed = true; }
        if (!Double.isFinite(satietyPerMinute)) { satietyPerMinute = defaults.satietyPerMinute; changed = true; }
        if (!Double.isFinite(attentionPerMinute)) { attentionPerMinute = defaults.attentionPerMinute; changed = true; }
        if (!Double.isFinite(energyPerMinute)) { energyPerMinute = defaults.energyPerMinute; changed = true; }
        if (!Double.isFinite(pickupReach)) { pickupReach = defaults.pickupReach; changed = true; }
        if (!Double.isFinite(idleStandMinSeconds)) { idleStandMinSeconds = defaults.idleStandMinSeconds; changed = true; }
        if (!Double.isFinite(idleStandMaxSeconds)) { idleStandMaxSeconds = defaults.idleStandMaxSeconds; changed = true; }
        if (!Double.isFinite(idleStandAgainChance)) { idleStandAgainChance = defaults.idleStandAgainChance; changed = true; }
        if (!Double.isFinite(idleShortWalkChance)) { idleShortWalkChance = defaults.idleShortWalkChance; changed = true; }
        if (!Double.isFinite(idleLookAroundMinSeconds)) { idleLookAroundMinSeconds = defaults.idleLookAroundMinSeconds; changed = true; }
        if (!Double.isFinite(idleLookAroundMaxSeconds)) { idleLookAroundMaxSeconds = defaults.idleLookAroundMaxSeconds; changed = true; }
        if (!Double.isFinite(idleStepAsideChance)) { idleStepAsideChance = defaults.idleStepAsideChance; changed = true; }
        return changed;
    }

    static boolean removeLegacyFields(JsonObject data) {
        boolean changed = false;
        for (String key : new String[]{"url", "apiKey", "model", "temperature", "maxTokens",
                "timeoutSeconds", "enabled", "boryaAi", "aiPauseSeconds"}) {
            if (data.remove(key) != null) changed = true;
        }
        return changed;
    }

    public synchronized void save() {
        repairNonFinite();
        Path path = Settings.file();
        try {
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            Path temp = Files.createTempFile(path.getParent(), "mcfriend-", ".tmp");
            try {
                Files.writeString(temp, GSON.toJson(this), StandardCharsets.UTF_8);
                try {
                    Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException unsupported) {
                    Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temp);
            }
            McFriend.LOGGER.info("Настройки записаны: {}", path);
        }
        catch (IOException e) {
            McFriend.LOGGER.warn("Не смог записать настройки: {}", e.getMessage());
        }
    }

    public int idleStandMinTicks() {
        return Settings.ticks(this.idleStandMinSeconds, 1.0, 120.0);
    }

    public int idleStandMaxTicks() {
        return Math.max(this.idleStandMinTicks(), Settings.ticks(this.idleStandMaxSeconds, 1.0, 120.0));
    }

    public double idleStandAgainChance() {
        return Settings.share(this.idleStandAgainChance);
    }

    public double idleShortWalkChance() {
        return Settings.share(this.idleShortWalkChance);
    }

    public int idleLookAroundMinTicks() {
        return Settings.ticks(this.idleLookAroundMinSeconds, 0.25, 30.0);
    }

    public int idleLookAroundMaxTicks() {
        return Math.max(this.idleLookAroundMinTicks(), Settings.ticks(this.idleLookAroundMaxSeconds, 0.25, 30.0));
    }

    public double idleStepAsideChance() {
        return Settings.share(this.idleStepAsideChance);
    }

    private static int ticks(double seconds, double least, double most) {
        return (int)Math.round(Math.max(least, Math.min(most, seconds)) * 20.0);
    }

    private static double share(double raw) {
        return Math.max(0.0, Math.min(1.0, raw));
    }
}

