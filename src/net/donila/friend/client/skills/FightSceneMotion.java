package net.donila.friend.client.skills;

/** Timings and bounded decoration of the armory; independent of combat skill state. */
final class FightSceneMotion {
    static final double NODE_DURATION = 600;
    private FightSceneMotion() {}

    static double nodeStart(int column, int row) {
        return 420 + (column - 1) * 80 + row * 30;
    }

    static double nodeProgress(double elapsed, int column, int row) {
        return Math.max(0, Math.min(1, (elapsed - nodeStart(column, row)) / NODE_DURATION));
    }

    record Ember(int x, int y, int alpha) {}

    /** Embers rise in the side of each armory bay, away from skill icons. */
    static Ember ember(int column, int index, long now) {
        double p = Math.floorMod(now + 463L * column + 761L * index, 2400L) / 2400.0;
        int left = 10 + (column - 1) * 70;
        int x = left + (index % 2 == 0 ? 8 : 59)
                + (int)Math.round(2 * Math.sin(p * Math.PI * 2));
        int y = 229 - (int)Math.round(169 * p);
        int alpha = (int)Math.round(135 * Math.sin(Math.PI * p));
        return new Ember(x, y, alpha);
    }
}
