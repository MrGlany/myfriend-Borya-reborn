package net.donila.friend.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;

/** Public, read-only release metadata. No player/world information crosses this boundary. */
final class ReleaseUpdate {
    private static final String API = "https://api.github.com/repos/MrGlany/myfriend-Borya-reborn/releases/latest";
    private static final String RELEASES = "https://github.com/MrGlany/myfriend-Borya-reborn/releases/tag/";
    private static final int MAX_BYTES = 256 * 1024;
    private static final Pattern VERSION = Pattern.compile("v?(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})");

    private ReleaseUpdate() {}

    record Version(int major, int minor, int patch) implements Comparable<Version> {
        static Version parse(String value) {
            var match = VERSION.matcher(value);
            if (!match.matches()) throw new IllegalArgumentException("Invalid stable version");
            return new Version(Integer.parseInt(match.group(1)), Integer.parseInt(match.group(2)),
                    Integer.parseInt(match.group(3)));
        }

        @Override public int compareTo(Version other) {
            int result = Integer.compare(major, other.major);
            if (result == 0) result = Integer.compare(minor, other.minor);
            if (result == 0) result = Integer.compare(patch, other.patch);
            return result;
        }

        @Override public String toString() { return major + "." + minor + "." + patch; }
    }

    record Release(Version version, String tag) {
        String url() { return RELEASES + tag; }
    }

    static Optional<Release> newer(String installed, Optional<Release> release) {
        try {
            Version current = Version.parse(installed);
            return release.filter(value -> value.version().compareTo(current) > 0);
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    static Optional<Release> parse(String json) {
        try {
            JsonObject data = JsonParser.parseString(json).getAsJsonObject();
            if (!data.has("draft") || !data.has("prerelease")
                    || !data.get("draft").isJsonPrimitive() || !data.get("draft").getAsJsonPrimitive().isBoolean()
                    || !data.get("prerelease").isJsonPrimitive() || !data.get("prerelease").getAsJsonPrimitive().isBoolean()
                    || data.get("draft").getAsBoolean() || data.get("prerelease").getAsBoolean()) return Optional.empty();
            String tag = data.get("tag_name").getAsString();
            Version version = Version.parse(tag);
            String filename = "myfriend-Borya-reborn-" + version + "-fabric-1.21.1.jar";
            for (JsonElement element : data.getAsJsonArray("assets")) {
                JsonObject asset = element.getAsJsonObject();
                if (filename.equals(asset.get("name").getAsString())
                        && "uploaded".equals(asset.get("state").getAsString())
                        && asset.get("size").getAsLong() > 0) return Optional.of(new Release(version, tag));
            }
        } catch (RuntimeException invalid) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    static Optional<Release> fetch() {
        HttpsURLConnection connection = null;
        try {
            connection = (HttpsURLConnection) URI.create(API).toURL().openConnection();
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(4000);
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "MyFriend-Borya-Reborn-UpdateCheck");
            connection.setUseCaches(false);
            if (connection.getResponseCode() != 200 || connection.getContentLengthLong() > MAX_BYTES)
                return Optional.empty();
            long start = System.nanoTime();
            try (var input = connection.getInputStream(); var output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    if (output.size() + read > MAX_BYTES || System.nanoTime() - start > 10_000_000_000L)
                        return Optional.empty();
                    output.write(buffer, 0, read);
                }
                return parse(output.toString(StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException unavailable) {
            // No internet, rate limit, or no published release: gameplay remains offline.
            return Optional.empty();
        } finally {
            if (connection != null) connection.disconnect();
        }
    }
}
