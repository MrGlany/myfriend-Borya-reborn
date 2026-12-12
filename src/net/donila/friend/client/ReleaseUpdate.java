package net.donila.friend.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.List;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;

/** Public, read-only release metadata. No player/world information crosses this boundary. */
final class ReleaseUpdate {
    private static final String API = "https://api.github.com/repos/MrGlany/myfriend-Borya-reborn/releases?per_page=30";
    private static final String RELEASES = "https://github.com/MrGlany/myfriend-Borya-reborn/releases/tag/";
    private static final int MAX_BYTES = 1024 * 1024;
    private static final Pattern VERSION = Pattern.compile("v?(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})\\.(0|[1-9][0-9]{0,8})(?:-([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?");
    private static final Pattern BUILD_JAR_SUFFIX = Pattern.compile("-[1-9][0-9]{0,11}\\.jar");

    private ReleaseUpdate() {}

    record Version(int major, int minor, int patch, List<String> preview) implements Comparable<Version> {
        static Version parse(String value) {
            if (value == null || value.length() > 96) throw new IllegalArgumentException("Invalid version");
            var match = VERSION.matcher(value);
            if (!match.matches()) throw new IllegalArgumentException("Invalid version");
            List<String> preview = match.group(4) == null ? List.of() : List.of(match.group(4).split("\\."));
            for (String id : preview) {
                if (numeric(id) && id.length() > 1 && id.startsWith("0"))
                    throw new IllegalArgumentException("Invalid numeric prerelease identifier");
            }
            return new Version(Integer.parseInt(match.group(1)), Integer.parseInt(match.group(2)),
                    Integer.parseInt(match.group(3)), preview);
        }

        private static boolean numeric(String id) { return id.chars().allMatch(c -> c >= '0' && c <= '9'); }

        @Override public int compareTo(Version other) {
            int result = Integer.compare(major, other.major);
            if (result == 0) result = Integer.compare(minor, other.minor);
            if (result == 0) result = Integer.compare(patch, other.patch);
            if (result != 0) return result;
            if (preview.isEmpty() || other.preview.isEmpty())
                return Boolean.compare(preview.isEmpty(), other.preview.isEmpty());
            for (int i = 0; i < Math.min(preview.size(), other.preview.size()); i++) {
                String left = preview.get(i), right = other.preview.get(i);
                boolean ln = numeric(left), rn = numeric(right);
                if (ln && rn) {
                    result = Integer.compare(left.length(), right.length());
                    if (result == 0) result = left.compareTo(right);
                } else if (ln != rn) result = ln ? -1 : 1;
                else result = left.compareTo(right);
                if (result != 0) return result;
            }
            return Integer.compare(preview.size(), other.preview.size());
        }

        String base() { return major + "." + minor + "." + patch; }
        @Override public String toString() { return base() + (preview.isEmpty() ? "" : "-" + String.join(".", preview)); }
    }

    record Release(Version version, String tag, boolean prerelease) {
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

    private static boolean compatibleAsset(String name, String version) {
        String stem = "myfriend-Borya-reborn-" + version + "-fabric-1.21.1";
        return name.equals(stem + ".jar") || (name.startsWith(stem)
                && BUILD_JAR_SUFFIX.matcher(name.substring(stem.length())).matches());
    }

    private static Optional<Release> published(JsonElement element) {
        try {
            JsonObject data = element.getAsJsonObject();
            if (!data.has("draft") || !data.has("prerelease")
                    || !data.get("draft").isJsonPrimitive() || !data.get("draft").getAsJsonPrimitive().isBoolean()
                    || !data.get("prerelease").isJsonPrimitive() || !data.get("prerelease").getAsJsonPrimitive().isBoolean()
                    || data.get("draft").getAsBoolean()) return Optional.empty();
            if (!data.get("tag_name").getAsJsonPrimitive().isString()) return Optional.empty();
            String tag = data.get("tag_name").getAsString();
            Version version = Version.parse(tag);
            boolean preview = data.get("prerelease").getAsBoolean();
            // GitHub's prerelease flag, not a suffix, defines the release channel.
            // All future public versions increment the numeric mod version.
            // Keep support for the historical beta tag and its base-version asset.
            if (!preview && !version.preview().isEmpty()) return Optional.empty();
            for (JsonElement assetElement : data.getAsJsonArray("assets")) {
                try {
                    JsonObject asset = assetElement.getAsJsonObject();
                    String name = asset.get("name").getAsString();
                    if ((compatibleAsset(name, version.toString()) || preview && compatibleAsset(name, version.base()))
                            && "uploaded".equals(asset.get("state").getAsString())
                            && asset.get("size").getAsLong() > 0) return Optional.of(new Release(version, tag, preview));
                } catch (RuntimeException invalidAsset) {
                    // Ignore a malformed asset, not the remaining published assets.
                }
            }
        } catch (RuntimeException invalid) {
            return Optional.empty();
        }
        return Optional.empty();
    }

    static Optional<Release> parse(String json) {
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonArray()) return published(root);
            Release best = null;
            for (JsonElement item : root.getAsJsonArray()) {
                var candidate = published(item);
                if (candidate.isPresent() && (best == null || candidate.get().version().compareTo(best.version()) > 0))
                    best = candidate.get();
            }
            return Optional.ofNullable(best);
        } catch (RuntimeException invalid) {
            return Optional.empty();
        }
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
