package net.donila.friend.client.skills;

import net.donila.friend.McFriend;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Orchard presentation for the ordinary five-node branch. No purchase logic. */
@Environment(EnvType.CLIENT)
final class GardenArt implements BranchWindowTheme {
    private static final Identifier BACKDROP = McFriend.id("textures/gui/skills/garden/backdrop.png");
    private static final Identifier LOCK = Identifier.ofVanilla("container/cartography_table/locked");
    private static final String[] NUMERALS = {"I", "II", "III", "IV", "V"};
    private static final int[] MAX_STAGE = {7, 3, 3, 3, 7};
    private static final Identifier[][] CROPS = crops();
    private final BranchAnimation animation = new BranchAnimation();

    @Override public BranchAnimation animation() { return animation; }

    @Override public net.minecraft.sound.SoundEvent purchaseSound() {
        return net.minecraft.sound.SoundEvents.BLOCK_GRASS_BREAK;
    }

    private static Identifier[][] crops() {
        String[] names = {"wheat", "carrots", "potatoes", "beetroots", "wheat"};
        Identifier[][] result = new Identifier[names.length][];
        for (int i = 0; i < names.length; i++) {
            result[i] = new Identifier[MAX_STAGE[i] + 1];
            for (int j = 0; j < result[i].length; j++) {
                result[i][j] = Identifier.ofVanilla("textures/block/" + names[i] + "_stage" + j + ".png");
            }
        }
        return result;
    }

    @Override public void background(DrawContext g, TextRenderer text, String title, long now) {
        g.drawTexture(BACKDROP, -2, -7, 0.0f, 0.0f, 374, 253, 374, 253);
        g.drawCenteredTextWithShadow(text, title, 185, 3, 0xFFE6C47F);
        // Slow moving reflections confined to the four irrigation channels.
        for (int i = 0; i < 4; i++) {
            int x = 78 + i * 70;
            for (int j = 0; j < 5; j++) {
                int y = 137 + (int)((now / 105 + i * 11L + j * 15L) % 76);
                g.fill(x, y, x + 3, y + 1, 0xFF76B6B3);
            }
        }
    }

    @Override public void scene(DrawContext g, TextRenderer text, int column, boolean owned, boolean available, long now) {
        int cx = 45 + (column - 1) * 70;
        int crop = column - 1;
        double growth = animation.reveal(column, owned, now);
        int stage = (int)Math.floor(MAX_STAGE[crop] * growth + 0.0001);
        int marker = owned ? 0xFFE8C96C : available ? 0xFFD8D8A5 : 0xFF97805C;
        g.drawCenteredTextWithShadow(text, NUMERALS[crop], cx, 223, marker);
        // Each plot contains two rows. Purchased skills mature; unpurchased
        // plots stay at the seedling stage. Native sprites remain pixel sharp.
        for (int row = 0; row < 3; row++) {
            for (int side = 0; side < 2; side++) {
                int x = cx - 25 + side * 26;
                int y = 136 + row * 25;
                int sway = growth > 0.6
                        ? (int)Math.round(Math.sin(now / 580.0 + row * 1.4 + side + column) * 1.1) : 0;
                g.drawTexture(CROPS[crop][stage], x + sway, y, 24, 24,
                        0.0f, 0.0f, 16, 16, 16, 16);
            }
        }
        double p = animation.purchaseProgress(column, now);
        if (p < 1) {
            // Fixed-size deterministic seed/leaf burst, no allocations or world effects.
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6;
                int x = cx + (int)(Math.cos(angle) * (8 + 22 * p));
                int y = 169 + (int)(Math.sin(angle) * (5 + 15 * p) - 24 * p);
                int alpha = (int)(255 * (1 - p));
                g.fill(x, y, x + 2, y + 2, (alpha << 24) | (i % 3 == 0 ? 0xF5D778 : 0xB0D66C));
            }
        }
    }

    @Override public void link(DrawContext g, int x1, int x2, int y, boolean owned) {
        g.fill(x1, y - 2, x2 + 1, y + 3, 0xFF302C1B);
        g.fill(x1, y - 1, x2 + 1, y + 1, owned ? 0xFF9BC65D : 0xFF7F6740);
        for (int x = x1 + 6; x < x2; x += 8) {
            g.fill(x, y - 3, x + 3, y - 1, owned ? 0xFFB7D979 : 0xFF53653B);
            g.fill(x + 2, y + 1, x + 5, y + 3, owned ? 0xFF72A34A : 0xFF455231);
        }
    }

    @Override public void node(DrawContext g, int x, int y, int hover, boolean owned, boolean available) {
        int r = 19 + hover;
        int edge = owned ? 0xFFE8C064 : available ? 0xFFB7C879 : 0xFF75694D;
        int inner = owned ? 0xFF3F5E31 : available ? 0xFF435438 : 0xFF343E31;
        octagon(g, x + 1, y + 3, r + 2, 0xAA202318);
        octagon(g, x, y, r + 1, 0xFF34291B);
        octagon(g, x, y, r, edge);
        octagon(g, x, y, r - 2, 0xFF6D4D2B);
        octagon(g, x, y, r - 4, inner);
        g.fill(x - 9, y - r + 2, x + 9, y - r + 3, owned ? 0xFFFFE7A1 : 0xFFB2B88A);
        if (owned) {
            g.fill(x - 2, y + r - 4, x + 3, y + r - 2, 0xFFE5BC5E);
        } else if (!available) {
            g.drawGuiTexture(LOCK, x + r - 8, y + r - 8, 10, 14);
        }
    }

    private static void octagon(DrawContext g, int x, int y, int r, int color) {
        int cut = Math.max(2, r / 3);
        g.fill(x - r + cut, y - r, x + r - cut + 1, y + r + 1, color);
        g.fill(x - r, y - r + cut, x + r + 1, y + r - cut + 1, color);
        g.fill(x - r + cut / 2, y - r + cut / 2, x + r - cut / 2 + 1, y + r - cut / 2 + 1, color);
    }
}
