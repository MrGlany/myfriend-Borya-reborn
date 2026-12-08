package net.donila.friend.mind;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.donila.friend.net.RequestGuardRegression;

public final class SecurityRegression {
    public static void main(String[] args) {
        Gson gson = new Gson();
        JsonObject legacy = JsonParser.parseString("""
                {"url":"http://example.invalid","apiKey":"test-placeholder","model":"old",
                 "temperature":0.7,"maxTokens":160,"timeoutSeconds":30,"enabled":true,
                 "boryaAi":true,"aiPauseSeconds":90,"ownerOnly":false,"ownLoading":7,
                 "hearingRange":22.0,"lowGraphics":true}
                """).getAsJsonObject();
        require(Settings.removeLegacyFields(legacy), "old config detected");
        require(!Settings.removeLegacyFields(legacy), "migration is idempotent");
        Settings settings = gson.fromJson(legacy, Settings.class);
        require(!settings.ownerOnly && settings.ownLoading() == 7 && settings.hearingRange == 22.0
                && settings.lowGraphics, "ordinary settings survive migration");
        JsonObject saved = gson.toJsonTree(settings).getAsJsonObject();
        for (String key : new String[]{"url", "apiKey", "model", "temperature", "maxTokens",
                "timeoutSeconds", "enabled", "boryaAi", "aiPauseSeconds"}) {
            require(!saved.has(key), "obsolete field: " + key);
        }
        require(!new Settings().panelOpen, "debug panel disabled by default");
        settings.hearingRange = Double.POSITIVE_INFINITY;
        settings.pickupReach = Double.NaN;
        settings.energyPerMinute = Double.NEGATIVE_INFINITY;
        settings.idleStandAgainChance = Double.NaN;
        settings.idleLookAroundMinSeconds = Double.POSITIVE_INFINITY;
        require(settings.repairNonFinite(), "corrupt numeric settings detected");
        require(!settings.repairNonFinite(), "numeric repair is idempotent");
        Settings defaults = new Settings();
        require(settings.hearingRange == defaults.hearingRange && settings.pickupReach() == defaults.pickupReach()
                && settings.energyPerMinute() == defaults.energyPerMinute()
                && settings.idleStandAgainChance() == defaults.idleStandAgainChance()
                && settings.idleLookAroundMinTicks() == defaults.idleLookAroundMinTicks(),
                "invalid settings did not recover to defaults");
        require(settings.ownLoading() == 7 && !settings.ownerOnly && settings.lowGraphics,
                "numeric repair overwrote valid settings");
        require(gson.toJson(settings).contains("pickupReach"), "repaired settings cannot be serialized");
        RequestGuardRegression.run();
        net.donila.friend.net.AccessRegression.run();
        net.donila.friend.wheel.WheelSessionRegression.run();
        net.donila.friend.debug.DebugHttpRegression.run();
        System.out.println("Security regression scenarios passed");
    }
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
