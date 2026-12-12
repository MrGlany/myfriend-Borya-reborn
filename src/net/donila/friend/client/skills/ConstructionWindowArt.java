package net.donila.friend.client.skills;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.donila.friend.talk.Язык;

/** Workshop/blueprint theme, using native resource-pack block textures. */
@Environment(EnvType.CLIENT)
final class ConstructionWindowArt implements BranchWindowTheme {
    private static final int TILE = ConstructionScene.TILE;
    private static final int[] PANEL_X = {10, 80, 150, 220, 290};
    private static final String[] NUMERALS = {"I", "II", "III", "IV", "V"};
    private static final String[] LABELS = {
        "mcfriend.ui.construction.terrain", "mcfriend.ui.construction.speed",
        "mcfriend.ui.construction.house", "mcfriend.ui.construction.supplies",
        "mcfriend.ui.construction.trade"
    };
    private static final Identifier LOCK = Identifier.ofVanilla("container/cartography_table/locked");
    private static final Identifier[] TEXTURES = textures();
    private final BranchAnimation animation = new BranchAnimation();

    private static Identifier[] textures() {
        var materials = ConstructionScene.Material.values();
        Identifier[] result = new Identifier[materials.length];
        for (var material : materials) result[material.ordinal()] = Identifier.ofVanilla(material.texture);
        return result;
    }

    @Override public BranchAnimation animation() { return animation; }

    @Override public SoundEvent purchaseSound() { return SoundEvents.BLOCK_STONE_PLACE; }

    @Override public void background(DrawContext g, TextRenderer text, String title, long now) {
        // Recessed stone frame, timber band and a blueprint panel.
        g.fill(-2, -7, 372, 246, 0xFF211A16);
        g.fill(0, -5, 370, 244, 0xFF715B41);
        g.fill(3, -2, 367, 241, 0xFF382D25);
        g.fill(8, 24, 362, 235, 0xFF132630);
        g.drawBorder(7, 23, 356, 213, 0xFFB38A55);
        g.fill(8, 24, 362, 49, 0xFF24353B);
        for (int i = 0; i < PANEL_X.length; i++) {
            int x = PANEL_X[i];
            g.fill(x, 50, x + 70, 235, i % 2 == 0 ? 0xFF203741 : 0xFF253E48);
            // Technical drawing grid, restricted to each construction bay.
            for (int gx = x + 5; gx < x + 68; gx += 10)
                g.fill(gx, 51, gx + 1, 217, 0x1838ABC4);
            for (int gy = 53; gy < 218; gy += 10)
                g.fill(x + 2, gy, x + 68, gy + 1, 0x1838ABC4);
            if (i > 0) {
                g.fill(x - 1, 50, x + 1, 235, 0xFF131F25);
                g.fill(x + 1, 50, x + 2, 235, 0xFF506069);
            }
            int cx = ConstructionScene.center(i + 1);
            g.drawCenteredTextWithShadow(text, Язык.ui(LABELS[i]), cx, 63, 0xFFB9D2D7);
        }

        // Brass title plaque; plain localized text, never baked into the artwork.
        g.fill(96, -5, 274, 21, 0xFF1E1815);
        g.fill(98, -4, 272, 19, 0xFF9A7546);
        g.fill(100, -2, 270, 17, 0xFF3B2C23);
        g.fill(100, -2, 270, 0, 0xFFDAB779);
        g.drawCenteredTextWithShadow(text, title, 185, 4, 0xFFFFDB9D);
        for (int x : new int[]{5, 364}) {
            rivet(g, x, 2);
            rivet(g, x, 239);
        }
        // A subtle scanning line makes the drawing board feel alive.
        int line = 52 + (int)((now / 48) % 31);
        g.fill(11, line, 359, line + 1, 0x0C9ED8E3);
    }

    @Override public void scene(DrawContext g, TextRenderer text, int column,
                                boolean owned, boolean available, long now) {
        int cx = ConstructionScene.center(column);
        int color = owned ? 0xFFFFD18B : available ? 0xFFD0D8CB : 0xFF82949A;
        g.drawCenteredTextWithShadow(text, NUMERALS[column - 1], cx, 224, color);
        g.fill(cx - 29, 219, cx + 29, 220, 0xFF6D6650);
        // Stone workbench on the ground, with a different cutout for the repair stage.
        for (int offset = -30; offset < 30; offset += TILE)
            tile(g, ConstructionScene.Material.STONE, cx + offset, ConstructionScene.PLATFORM_Y);
        if (column == 1) {
            tile(g, ConstructionScene.Material.DIRT, cx - 30, 196);
            tile(g, ConstructionScene.Material.DIRT, cx + 18, 196);
            tile(g, ConstructionScene.Material.GRASS, cx - 30, 184);
            tile(g, ConstructionScene.Material.GRASS, cx + 18, 184);
        }
        var plan = ConstructionScene.plan(column);
        int outline = owned ? 0x554FB9BA : available ? 0x9993C7C9 : 0x604B7B8A;
        for (var tile : plan) {
            int x = cx + tile.x();
            g.fill(x, tile.y(), x + TILE, tile.y() + TILE, 0x1829A0BA);
            g.drawBorder(x, tile.y(), TILE, TILE, outline);
        }
        double placed = ConstructionScene.placed(column, animation.reveal(column, owned, now));
        int complete = (int)placed;
        for (int i = 0; i < complete; i++) {
            var tile = plan.get(i);
            tile(g, tile.material(), cx + tile.x(), tile.y());
        }
        // The next block drops into the drawing at the real confirmation time.
        if (owned && complete < plan.size() && placed > 0) {
            var next = plan.get(complete);
            double fraction = placed - complete;
            int lift = (int)Math.round(8 * (1 - fraction));
            tile(g, next.material(), cx + next.x(), next.y() - lift);
        }
        double p = animation.purchaseProgress(column, now);
        if (p < 1 && owned) {
            for (int i = 0; i < 10; i++) {
                double angle = i * Math.PI / 5;
                int x = cx + (int)(Math.cos(angle) * (8 + 22 * p));
                int y = 180 + (int)(Math.sin(angle) * (4 + 16 * p) - 25 * p);
                int alpha = (int)(190 * (1 - p));
                g.fill(x, y, x + 2, y + 2, (alpha << 24) | (i % 3 == 0 ? 0xFFD99A : 0xC6AA86));
            }
        }
    }

    private static void tile(DrawContext g, ConstructionScene.Material material, int x, int y) {
        g.drawTexture(TEXTURES[material.ordinal()], x, y, TILE, TILE, 0.0f, 0.0f, 16, 16, 16, 16);
    }

    @Override public void link(DrawContext g, int x1, int x2, int y, boolean owned) {
        g.fill(x1, y - 4, x2 + 1, y + 5, 0xFF19262A);
        g.fill(x1, y - 3, x2 + 1, y + 3, owned ? 0xFF976534 : 0xFF495B60);
        g.fill(x1, y - 2, x2 + 1, y - 1, owned ? 0xFFEACB8B : 0xFF71878A);
        for (int x = x1 + 6; x < x2; x += 8) {
            g.fill(x, y - 1, x + 2, y + 2, owned ? 0xFFDCA95D : 0xFF63777B);
        }
    }

    @Override public void node(DrawContext g, int x, int y, int hover, boolean owned, boolean available) {
        int r = 19 + hover;
        int edge = owned ? 0xFFE6B96F : available ? 0xFFC0C7BD : 0xFF657D81;
        int inner = owned ? 0xFF63492D : available ? 0xFF3D5054 : 0xFF293C42;
        g.fill(x - r + 1, y - r + 3, x + r + 3, y + r + 4, 0xAA142024);
        g.fill(x - r - 1, y - r - 1, x + r + 2, y + r + 2, 0xFF231D19);
        g.fill(x - r, y - r, x + r + 1, y + r + 1, edge);
        g.fill(x - r + 2, y - r + 2, x + r - 1, y + r - 1, 0xFF51473B);
        g.fill(x - r + 4, y - r + 4, x + r - 3, y + r - 3, inner);
        g.fill(x - r + 4, y - r + 2, x + r - 3, y - r + 3, owned ? 0xFFFFDE97 : 0xFF91A9AB);
        for (int dx : new int[]{-r + 3, r - 3})
            for (int dy : new int[]{-r + 3, r - 3}) rivet(g, x + dx, y + dy);
        if (!owned && !available) g.drawGuiTexture(LOCK, x + r - 8, y + r - 8, 10, 14);
        if (owned) g.fill(x - 3, y + r - 3, x + 4, y + r - 1, 0xFFFFD18B);
    }

    private static void rivet(DrawContext g, int x, int y) {
        g.fill(x - 1, y - 1, x + 2, y + 2, 0xFF211C19);
        g.fill(x - 1, y - 1, x + 1, y + 1, 0xFFBBA586);
    }
}
