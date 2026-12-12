package net.donila.friend.client.skills;

import java.util.List;

/** Pure layout and animation of friendship keepsakes; no friendship gameplay state. */
final class FriendshipScene {
    static final int COLUMNS = 5;
    static final int CARD_TOP = 139;
    static final int CARD_BOTTOM = 218;
    static final int FLOWER_SIZE = 15;

    enum Flower {
        POPPY("poppy"), DANDELION("dandelion"), CORNFLOWER("cornflower"),
        ALLIUM("allium"), PINK_TULIP("pink_tulip"), OXEYE_DAISY("oxeye_daisy");
        final String texture;
        Flower(String name) { texture = "textures/block/" + name + ".png"; }
    }

    record Blossom(int x, int y, Flower flower) {}
    private static Blossom b(int x, int y, Flower flower) { return new Blossom(x, y, flower); }

    // One through five keepsake flowers, arranged as a progressively fuller bouquet.
    private static final List<List<Blossom>> BOUQUETS = List.of(
        List.of(b(0, 204, Flower.POPPY)),
        List.of(b(-9, 204, Flower.POPPY), b(9, 204, Flower.DANDELION)),
        List.of(b(-15, 204, Flower.DANDELION), b(0, 200, Flower.CORNFLOWER),
                b(15, 204, Flower.POPPY)),
        List.of(b(-18, 204, Flower.POPPY), b(-6, 199, Flower.ALLIUM),
                b(6, 199, Flower.CORNFLOWER), b(18, 204, Flower.DANDELION)),
        List.of(b(-20, 204, Flower.POPPY), b(-10, 197, Flower.PINK_TULIP),
                b(0, 202, Flower.OXEYE_DAISY), b(10, 197, Flower.ALLIUM),
                b(20, 204, Flower.CORNFLOWER))
    );

    private FriendshipScene() {}

    static int center(int column) { return 45 + (column - 1) * 70; }

    /** Original 32px hearts have visible bounds [2,29) on both axes. */
    static float spriteOrigin(float center, int size) {
        return center - size * (15.5f / 32f);
    }

    static List<Blossom> bouquet(int column) { return BOUQUETS.get(column - 1); }

    static double bounded(double value) {
        return Double.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
    }

    static double flowerReveal(int column, int index, double progress) {
        int count = bouquet(column).size();
        double t = bounded(bounded(progress) * count - index);
        return t * t * (3 - 2 * t);
    }

    /** Two soft beats in a cycle, not an abrupt repeating scale jump. */
    static double pulse(int column, long now) {
        double phase = Math.floorMod(now + 210L * column, 1800L) / 1800.0;
        double a = Math.max(0, 1 - Math.abs(phase - 0.18) / 0.10);
        double b = Math.max(0, 1 - Math.abs(phase - 0.35) / 0.09);
        return 1 + 0.11 * a * a + 0.055 * b * b;
    }

    /** Deterministic looping motes, each confined to its own card. */
    record Mote(int x, int y, int alpha) {}

    static Mote mote(int column, int index, long now) {
        double phase = Math.floorMod(now + column * 373L + index * 907L, 3000L) / 3000.0;
        int x = (index % 2 == 0 ? -1 : 1) * (21 + (int)Math.round(2 * Math.sin(phase * Math.PI * 2)));
        int y = 206 - (int)Math.round(54 * phase);
        int alpha = (int)Math.round(155 * Math.sin(Math.PI * phase));
        return new Mote(x, y, alpha);
    }
}
