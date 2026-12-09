package net.donila.friend.client.skills;

import java.util.Arrays;
import java.util.HashSet;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ConstructionArtTest {
    @Test void cubeProjectionPreservesEveryVanillaTopTexel() {
        int[] top = new int[16 * 16];
        for (int i = 0; i < top.length; i++) top[i] = 0xffff0000 | i;
        int[] side = new int[16 * 16];
        Arrays.fill(side, 0xff00ff00);

        var cube = ConstructionArt.project(new SkillArt.Картинка(16, 16, top),
                new SkillArt.Картинка(16, 16, side));

        assertEquals(128, cube.w());
        assertEquals(128, cube.h());
        var colors = new HashSet<Integer>();
        for (int pixel : cube.p()) colors.add(pixel);
        for (int pixel : top) assertTrue(colors.contains(pixel), "Lost top texel " + pixel);
        assertTrue(colors.contains(0xff00d100), "Missing left face");
        assertTrue(colors.contains(0xff00a300), "Missing right face");
        assertEquals(0, cube.p()[0]);
        assertEquals(0, cube.p()[127 * 128 + 127]);
    }
}
