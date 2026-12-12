package net.donila.friend.client.skills;

import net.donila.friend.McFriend;
import net.donila.friend.talk.Язык;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** Warm scrapbook of Borya's friendship keepsakes. Uses the original face/heart sprites. */
@Environment(EnvType.CLIENT)
final class FriendshipWindowArt implements BranchWindowTheme {
    private static final int[] PANEL_X = {10, 80, 150, 220, 290};
    private static final String[] NUMERALS = {"I", "II", "III", "IV", "V"};
    private static final Identifier FACE = McFriend.id("skills/face_1");
    private static final Identifier LOCK = Identifier.ofVanilla("container/cartography_table/locked");
    private static final Identifier[] HEARTS = hearts();
    private static final Identifier[] FLOWERS = flowers();
    private static final int[] HEART_MASK = {
        0b0110110, 0b1111111, 0b1111111, 0b0111110, 0b0011100, 0b0001000
    };
    private final BranchAnimation animation = new BranchAnimation();

    private static Identifier[] hearts() {
        Identifier[] result = new Identifier[5];
        for (int i = 0; i < result.length; i++) result[i] = McFriend.id("skills/heart_" + (i + 1));
        return result;
    }

    private static Identifier[] flowers() {
        var all = FriendshipScene.Flower.values();
        Identifier[] result = new Identifier[all.length];
        for (var flower : all) result[flower.ordinal()] = Identifier.ofVanilla(flower.texture);
        return result;
    }

    @Override public BranchAnimation animation() { return animation; }

    @Override public SoundEvent purchaseSound() { return SkillSounds.МУРЧАНИЕ; }

    @Override public void background(DrawContext g, TextRenderer text, String title, long now) {
        // Linen-covered scrapbook with a stitched rose leather border.
        g.fill(-2, -7, 372, 246, 0xFF2E202B);
        g.fill(0, -5, 370, 244, 0xFF946159);
        g.fill(3, -2, 367, 241, 0xFF56373E);
        g.fill(7, 23, 363, 236, 0xFFBA8D7D);
        g.fill(9, 25, 361, 234, 0xFF6D484F);
        g.fill(10, 25, 360, 49, 0xFF4E343E);
        for (int i = 0; i < PANEL_X.length; i++) {
            int x = PANEL_X[i];
            g.fill(x, 50, x + 70, 234, i % 2 == 0 ? 0xFF714B55 : 0xFF79525B);
            if (i > 0) {
                g.fill(x, 50, x + 1, 234, 0xFF422C36);
                g.fill(x + 1, 50, x + 2, 234, 0xFF9A6A70);
            }
            int cx = FriendshipScene.center(i + 1);
            // Scattered embroidered hearts stay behind the skill icons.
            heart(g, cx - 23, 84, 1, 0xFF8A6069);
            heart(g, cx + 23, 83, 1, 0xFF8A6069);
            g.drawCenteredTextWithShadow(text, Язык.ui("mcfriend.ui.heart") + NUMERALS[i],
                    cx, 63, 0xFFF2D6CA);
        }
        // Perimeter stitching, fixed geometry without allocations or extra textures.
        for (int x = 9; x < 361; x += 8) {
            g.fill(x, 1, x + 3, 2, 0xFFCEAD92);
            g.fill(x, 239, x + 3, 240, 0xFFCEAD92);
        }
        for (int y = 9; y < 234; y += 8) {
            g.fill(5, y, 6, y + 3, 0xFFCEAD92);
            g.fill(364, y, 365, y + 3, 0xFFCEAD92);
        }
        g.fill(95, -5, 275, 21, 0xFF342530);
        g.fill(97, -4, 273, 19, 0xFFC39179);
        g.fill(99, -2, 271, 17, 0xFF6C424B);
        g.fill(99, -2, 271, 0, 0xFFF2D2A6);
        heart(g, 109, 7, 1, 0xFFEDB0AC);
        heart(g, 261, 7, 1, 0xFFEDB0AC);
        g.drawCenteredTextWithShadow(text, title, 185, 4, 0xFFFFE4C4);
    }

    @Override public void scene(DrawContext g, TextRenderer text, int column,
                                boolean owned, boolean available, long now) {
        int cx = FriendshipScene.center(column);
        int top = FriendshipScene.CARD_TOP;
        int bottom = FriendshipScene.CARD_BOTTOM;
        double reveal = animation.reveal(column, owned, now);
        int edge = owned ? 0xFFEAC59C : available ? 0xFFBFA99A : 0xFF967B7A;

        // A little photo/keepsake mounted on the page with brass corners.
        g.fill(cx - 29, top + 2, cx + 31, bottom + 2, 0xFF4A303B);
        g.fill(cx - 29, top, cx + 29, bottom, edge);
        g.fill(cx - 27, top + 2, cx + 27, bottom - 2, owned ? 0xFFF1D6B6 : 0xFFC3AF9F);
        g.fill(cx - 24, top + 5, cx + 24, bottom - 5, owned ? 0xFF9D6871 : 0xFF86777B);
        corner(g, cx - 27, top + 2, 1, 1);
        corner(g, cx + 26, top + 2, -1, 1);
        corner(g, cx - 27, bottom - 3, 1, -1);
        corner(g, cx + 26, bottom - 3, -1, -1);
        g.drawCenteredTextWithShadow(text, NUMERALS[column - 1], cx, 224,
                owned ? 0xFFFFDDA8 : available ? 0xFFF2D6CA : 0xFFAD9192);

        if (!owned) {
            heart(g, cx, 160, 4, 0xFF685A65);
            heart(g, cx, 159, 3, 0xFFAA9293);
            // The empty album slot is a promise, not a falsely completed tier.
            for (int i = 0; i < column; i++)
                g.fill(cx - (column * 5 - 2) / 2 + i * 5, 199,
                        cx - (column * 5 - 2) / 2 + i * 5 + 2, 202, 0xFFBEAAA3);
            return;
        }

        // Original heart sprite beats gently once the keepsake has appeared.
        int heartSize = (int)Math.round(27 * reveal * FriendshipScene.pulse(column, now));
        if (heartSize > 1)
            centeredHeart(g, HEARTS[column - 1], cx, 157, heartSize);
        int faceSize = (int)Math.round(30 * reveal);
        if (faceSize > 1)
            g.drawGuiTexture(FACE, cx - faceSize / 2, 181 - faceSize / 2, faceSize, faceSize);

        var bouquet = FriendshipScene.bouquet(column);
        for (int i = 0; i < bouquet.size(); i++) {
            var flower = bouquet.get(i);
            double p = FriendshipScene.flowerReveal(column, i, reveal);
            int size = (int)Math.round(FriendshipScene.FLOWER_SIZE * p);
            if (size < 1) continue;
            int sway = (int)Math.round(Math.sin(now / 630.0 + i + column) * p);
            g.drawTexture(FLOWERS[flower.flower().ordinal()],
                    cx + flower.x() + sway - size / 2, flower.y() - size / 2,
                    size, size, 0.0f, 0.0f, 16, 16, 16, 16);
        }

        if (reveal >= 0.99) {
            for (int i = 0; i < 2; i++) {
                var mote = FriendshipScene.mote(column, i, now);
                heart(g, cx + mote.x(), mote.y(), 1, (mote.alpha() << 24) | 0xFFD8B8);
            }
        }
        double purchase = animation.purchaseProgress(column, now);
        if (purchase < 1) {
            // A short, bounded burst of pixel hearts from the newly bought tier.
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4;
                int x = cx + (int)Math.round(Math.cos(angle) * (7 + 16 * purchase));
                int y = 181 + (int)Math.round(Math.sin(angle) * (5 + 11 * purchase) - 13 * purchase);
                int alpha = (int)(230 * (1 - purchase));
                heart(g, x, y, 1, (alpha << 24) | (i % 2 == 0 ? 0xFFB9CD : 0xFFE0A9));
            }
        }
    }

    @Override public void link(DrawContext g, int x1, int x2, int y, boolean owned) {
        g.fill(x1, y - 3, x2 + 1, y + 4, 0xFF432D38);
        g.fill(x1, y - 2, x2 + 1, y + 3, owned ? 0xFFC97D89 : 0xFF80636C);
        g.fill(x1, y - 1, x2 + 1, y, owned ? 0xFFF4BBAC : 0xFFAD9296);
        heart(g, (x1 + x2) / 2, y, 1, owned ? 0xFFFFD6B0 : 0xFFBAA0A3);
    }

    @Override public void node(DrawContext g, int x, int y, int hover, boolean owned, boolean available) {
        int r = 19 + hover;
        int edge = owned ? 0xFFF1C28E : available ? 0xFFE0B5B1 : 0xFF9D858B;
        int inner = owned ? 0xFF905061 : available ? 0xFF79505D : 0xFF5C4853;
        frame(g, x + 1, y + 3, r + 2, 0xFF472B39);
        frame(g, x, y, r + 1, 0xFF392530);
        frame(g, x, y, r, edge);
        frame(g, x, y, r - 2, 0xFF66414E);
        frame(g, x, y, r - 4, inner);
        g.fill(x - 9, y - r + 2, x + 10, y - r + 3, owned ? 0xFFFFE0AB : 0xFFD3A7AD);
        if (!owned && !available) g.drawGuiTexture(LOCK, x + r - 8, y + r - 8, 10, 14);
        // Owned marker lives in the two lower corners, clear of the heart tip.
        if (owned) {
            g.fill(x - r + 5, y + r - 5, x - r + 8, y + r - 3, 0xFFFFD9A5);
            g.fill(x + r - 7, y + r - 5, x + r - 4, y + r - 3, 0xFFFFD9A5);
        }
    }

    static void centeredHeart(DrawContext g, Identifier sprite, float x, float y, int size) {
        var pose = g.getMatrices();
        pose.push();
        pose.translate(FriendshipScene.spriteOrigin(x, size), FriendshipScene.spriteOrigin(y, size), 0);
        g.drawGuiTexture(sprite, 0, 0, size, size);
        pose.pop();
    }

    private static void frame(DrawContext g, int x, int y, int r, int color) {
        int cut = 4;
        g.fill(x - r + cut, y - r, x + r - cut + 1, y + r + 1, color);
        g.fill(x - r, y - r + cut, x + r + 1, y + r - cut + 1, color);
        g.fill(x - r + 2, y - r + 2, x + r - 1, y + r - 1, color);
    }

    private static void corner(DrawContext g, int x, int y, int dx, int dy) {
        int color = 0xFFF3D2A5;
        g.fill(Math.min(x, x + 5 * dx), y, Math.max(x, x + 5 * dx) + 1, y + 1, color);
        g.fill(x, Math.min(y, y + 5 * dy), x + 1, Math.max(y, y + 5 * dy) + 1, color);
    }

    private static void heart(DrawContext g, int cx, int cy, int scale, int color) {
        int left = cx - 7 * scale / 2;
        int top = cy - 3 * scale;
        for (int y = 0; y < HEART_MASK.length; y++)
            for (int x = 0; x < 7; x++)
                if ((HEART_MASK[y] & (1 << x)) != 0)
                    g.fill(left + x * scale, top + y * scale,
                            left + (x + 1) * scale, top + (y + 1) * scale, color);
    }
}
