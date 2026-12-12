package net.donila.friend.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ReleaseUpdateTest {
    private static String release(String tag, String filename, boolean draft, boolean preview) {
        return """
                {"tag_name":"%s","draft":%s,"prerelease":%s,"html_url":"https://untrusted.invalid/",
                 "assets":[{"name":"%s","state":"uploaded","size":100,"browser_download_url":"https://untrusted.invalid/"}]}
                """.formatted(tag, draft, preview, filename);
    }

    private static String jar(String version) {
        return "myfriend-Borya-reborn-" + version + "-fabric-1.21.1.jar";
    }

    @Test void numericComparisonAndNoEqualOrOlderNotice() {
        var next = ReleaseUpdate.parse(release("v1.5.19", jar("1.5.19"), false, false));
        assertTrue(ReleaseUpdate.newer("1.5.9", next).isPresent());
        assertTrue(ReleaseUpdate.newer("1.5.18", next).isPresent());
        assertTrue(ReleaseUpdate.newer("1.5.19", next).isEmpty());
        assertTrue(ReleaseUpdate.newer("1.6.0", next).isEmpty());
        assertTrue(ReleaseUpdate.newer("invalid", next).isEmpty());
        assertTrue(ReleaseUpdate.Version.parse("1.10.0").compareTo(ReleaseUpdate.Version.parse("1.9.9")) > 0);
    }

    @Test void trustedLinkIsBuiltLocally() {
        var result = ReleaseUpdate.parse(release("v1.5.19", jar("1.5.19"), false, false)).orElseThrow();
        assertEquals("https://github.com/MrGlany/myfriend-Borya-reborn/releases/tag/v1.5.19", result.url());
        assertEquals("1.5.19", result.version().toString());
    }

    @Test void onlyPublishedCompatibleJar() {
        assertTrue(ReleaseUpdate.parse(release("1.5.19", jar("1.5.19"), true, false)).isEmpty());
        assertTrue(ReleaseUpdate.parse(release("1.5.19", jar("1.5.19"), false, true)).orElseThrow().prerelease());
        assertTrue(ReleaseUpdate.parse(release("1.5.19", "myfriend-Borya-reborn-1.5.19-fabric-1.21.4.jar", false, false)).isEmpty());
        assertTrue(ReleaseUpdate.parse(release("1.5.19", jar("1.5.18"), false, false)).isEmpty());
        assertTrue(ReleaseUpdate.parse(release("1.5.19-beta", jar("1.5.19"), false, false)).isEmpty());
    }

    @Test void invalidMetadataAndMissingReleaseAreSilent() {
        assertTrue(ReleaseUpdate.parse("{}").isEmpty());
        assertTrue(ReleaseUpdate.parse("<html>").isEmpty());
        assertTrue(ReleaseUpdate.parse(release("v1.5.19/../../other", jar("1.5.19"), false, false)).isEmpty());
        assertTrue(ReleaseUpdate.parse(release("v9999999999.1.1", jar("1.5.19"), false, false)).isEmpty());
        assertTrue(ReleaseUpdate.parse(release("1.5.19", jar("1.5.19"), false, false).replace("\"size\":100", "\"size\":0")).isEmpty());
    }

    @Test void betaOrderingAndStablePromotion() {
        var beta = ReleaseUpdate.parse(release("v1.5.18-beta.2", jar("1.5.18"), false, true));
        assertTrue(beta.isPresent());
        assertTrue(ReleaseUpdate.newer("1.5.18-beta.1", beta).isPresent());
        assertTrue(ReleaseUpdate.newer("1.5.18-beta.2", beta).isEmpty());
        assertTrue(ReleaseUpdate.newer("1.5.18", beta).isEmpty());
        assertTrue(ReleaseUpdate.Version.parse("1.5.18-beta.10").compareTo(ReleaseUpdate.Version.parse("1.5.18-beta.2")) > 0);
        assertTrue(ReleaseUpdate.Version.parse("1.5.18").compareTo(ReleaseUpdate.Version.parse("1.5.18-rc.1")) > 0);
        assertTrue(ReleaseUpdate.Version.parse("1.5.18-rc.1").compareTo(ReleaseUpdate.Version.parse("1.5.18-beta.10")) > 0);
        assertThrows(IllegalArgumentException.class, () -> ReleaseUpdate.Version.parse("1.5.18-beta.01"));
    }

    @Test void selectsHighestCompatiblePublishedVersionRegardlessOfListOrder() {
        String old = release("v1.5.18-beta.1", jar("1.5.18"), false, true);
        String newest = release("v1.5.19-beta.10", "myfriend-Borya-reborn-1.5.19-beta.10-fabric-1.21.1-303.jar", false, true);
        String incompatible = release("v2.0.0", "myfriend-Borya-reborn-2.0.0-fabric-1.21.4.jar", false, false);
        String draft = release("v3.0.0", jar("3.0.0"), true, false);
        String stable = release("v1.5.19", jar("1.5.19"), false, false);
        var best = ReleaseUpdate.parse("[" + old + "," + incompatible + ",{}," + draft + "," + newest + "]");
        assertEquals("1.5.19-beta.10", best.orElseThrow().version().toString());
        assertTrue(best.orElseThrow().prerelease());
        assertEquals("1.5.19", ReleaseUpdate.parse("[" + stable + "," + newest + "]").orElseThrow().version().toString());
        assertTrue(ReleaseUpdate.parse("[]").isEmpty());
        assertTrue(ReleaseUpdate.parse(release("v1.5.19-beta.2", "myfriend-Borya-reborn-1.5.19-fabric-1.21.4-303.jar", false, true)).isEmpty());
    }

    @Test void numberedPrereleaseUsesSameVersionSequenceAsStable() {
        String historical = release("v1.5.18-beta.1", jar("1.5.18"), false, true);
        String stable = release("v1.5.18", jar("1.5.18"), false, false);
        String next = release("v1.5.19", "myfriend-Borya-reborn-1.5.19-fabric-1.21.1-304.jar", false, true);
        var best = ReleaseUpdate.parse("[" + next + "," + stable + "," + historical + "]");
        assertEquals("1.5.19", best.orElseThrow().version().toString());
        assertTrue(best.orElseThrow().prerelease());
        assertTrue(ReleaseUpdate.newer("1.5.18", best).isPresent());
        assertTrue(ReleaseUpdate.newer("1.5.19", best).isEmpty());
        assertTrue(ReleaseUpdate.newer("1.5.18", ReleaseUpdate.parse(historical)).isEmpty());
        String later = release("v1.5.20", jar("1.5.20"), false, false);
        assertEquals("1.5.20", ReleaseUpdate.parse("[" + later + "," + next + "]").orElseThrow().version().toString());
    }
}
