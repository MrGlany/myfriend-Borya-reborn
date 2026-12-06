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
