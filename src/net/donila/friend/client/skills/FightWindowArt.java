package net.donila.friend.client.skills;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.donila.friend.talk.Язык;

/** Armory backdrop for the original four-row combat skill tree.
 * Draws behind the existing nodes, lock curtains, links and purchase effects. */
@Environment(EnvType.CLIENT)
final class FightWindowArt {
    private static final int[] WALL = {0xFF3C302A, 0xFF383034, 0xFF37353A, 0xFF263B3D, 0xFF332B35};
    private static final int[] METAL = {0xFF98744D, 0xFF898786, 0xFFC4AA6B, 0xFF70AAA8, 0xFFAB91A7};
    private static final int[] SHADOW = {0xFF2E231F, 0xFF29252A, 0xFF29282C, 0xFF202D30, 0xFF252029};
    private static final int[] LIGHT = {0xFF4E3B30, 0xFF454047, 0xFF49464A, 0xFF314A4B, 0xFF443846};

    private FightWindowArt() {}

    static void header(DrawContext g) {
        g.fill(9, 9, 361, 49, 0xFF252326);
        g.fill(9, 11, 361, 13, 0xFF6D5950);
        g.fill(9, 15, 361, 17, 0xFF40373A);
        g.fill(9, 46, 361, 49, 0xFF161618);
        g.fill(9, 46, 361, 47, 0xFFB08459);
        for (int x : new int[]{16, 353}) {
            rivet(g, x, 20, 0xFFC2A77B, 1);
            rivet(g, x, 42, 0xFFC2A77B, 1);
        }
    }

    static void bay(DrawContext g, int column, double opacity, long now) {
        int i = column - 1;
        int x = 10 + i * 70;
        int right = column == 5 ? 361 : x + 70;
        fill(g, x, 49, right, 235, WALL[i], opacity);
        // Pixel masonry: alternating joints and beveled courses.
        for (int y = 49, row = 0; y < 235; y += 14, row++) {
            fill(g, x + 2, y, right - 1, y + 1, LIGHT[i], opacity);
            fill(g, x + 2, Math.min(y + 13, 234), right - 1, Math.min(y + 14, 235), SHADOW[i], opacity);
            for (int gx = x + 9 + (row % 2) * 13; gx < right - 2; gx += 26)
                fill(g, gx, y + 1, gx + 1, Math.min(y + 13, 235), SHADOW[i], opacity);
        }
        // Weapon-rack rails along the edges; keep the central tree readable.
        fill(g, x + 2, 50, x + 5, 235, 0xFF1E1B1E, opacity);
        fill(g, x + 3, 50, x + 4, 235, METAL[i], opacity * .55);
        fill(g, right - 4, 50, right - 1, 235, 0xFF1E1B1E, opacity);
        fill(g, right - 3, 50, right - 2, 235, METAL[i], opacity * .55);
        for (int y = 57; y <= 229; y += 43) {
            rivet(g, x + 3, y, METAL[i], opacity);
            rivet(g, right - 3, y, METAL[i], opacity);
        }
        // Separate wall recesses for all four rows. Nothing covers the hit targets.
        for (int row = 0; row < 4; row++) {
            int cy = 72 + row * 46;
            fill(g, x + 13, cy - 19, x + 57, cy + 20, SHADOW[i], opacity * .80);
            fill(g, x + 13, cy - 20, x + 57, cy - 19, METAL[i], opacity * .65);
            fill(g, x + 13, cy + 19, x + 57, cy + 20, METAL[i], opacity * .30);
        }
        // Low glowing forge edge and embers with fixed, time-based paths.
        fill(g, x + 5, 232, right - 4, 235, 0xFF21191B, opacity);
        fill(g, x + 6, 233, right - 5, 234, 0xFF96523B, opacity * .75);
        for (int j = 0; j < 4; j++) {
            var ember = FightSceneMotion.ember(column, j, now);
            int color = (ember.alpha() << 24) | (j % 2 == 0 ? 0xFFB36B : 0xE97649);
            fill(g, ember.x(), ember.y(), ember.x() + 1, ember.y() + 2, color, opacity);
        }
    }

    static void title(DrawContext g, TextRenderer text) {
        g.fill(-1, -1, 73, 27, 0xFF211A1D);
        g.fill(0, 0, 72, 26, 0xFF62514B);
        g.fill(2, 2, 70, 24, 0xFF343034);
        g.fill(2, 2, 70, 3, 0xFFD8B47A);
        g.fill(2, 23, 70, 24, 0xFF9A7152);
        rivet(g, 5, 5, 0xFFD8B47A, 1);
        rivet(g, 67, 5, 0xFFD8B47A, 1);
        rivet(g, 5, 21, 0xFFD8B47A, 1);
        rivet(g, 67, 21, 0xFFD8B47A, 1);
        g.drawCenteredTextWithShadow(text, Язык.ui("mcfriend.branch.name.fight"), 36, 9, 0xFFFFD59A);
        g.draw();
    }

    private static void rivet(DrawContext g, int x, int y, int color, double opacity) {
        fill(g, x - 1, y - 1, x + 2, y + 2, 0xFF1D191B, opacity);
        fill(g, x - 1, y - 1, x + 1, y + 1, color, opacity);
    }

    private static void fill(DrawContext g, int x1, int y1, int x2, int y2, int color, double opacity) {
        if (x2 <= x1 || y2 <= y1) return;
        int alpha = (int)Math.round((color >>> 24) * Math.max(0, Math.min(1, opacity)));
        if (alpha > 0) g.fill(x1, y1, x2, y2, (alpha << 24) | (color & 0xFFFFFF));
    }
}
