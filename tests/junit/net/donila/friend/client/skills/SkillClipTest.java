package net.donila.friend.client.skills;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SkillClipTest {
    private static SkillClip parse(String text) throws java.io.IOException {
        return SkillClip.прочитать(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }
    @Test void bundledAnimationStillLoads() throws Exception {
        try (var in = getClass().getResourceAsStream("/assets/mcfriend/skills/clip.json")) {
            assertNotNull(in);
            var clip = SkillClip.прочитать(in);
            assertEquals(60, clip.fps);
            assertEquals(60, clip.кадров);
            assertEquals(18, clip.удар);
        }
    }
    @Test void rejectsInvalidFramesAndNonFiniteGeometry() {
        assertThrows(IllegalArgumentException.class, () -> parse("{\"fps\":0,\"кадров\":1,\"меч\":[[0,0,0,0,0,0,0]]}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"fps\":60,\"кадров\":2147483647,\"меч\":[]}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"fps\":60,\"кадров\":1,\"меч\":[[1e50,0,0,0,0,0,0]]}"));
        assertThrows(java.io.IOException.class, () -> parse(" ".repeat(1024*1024+1)));
    }
}
