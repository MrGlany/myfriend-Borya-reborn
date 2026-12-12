package net.donila.friend.client.skills;

import java.util.List;

/** Pure animation geometry for the five existing husbandry tiers. */
final class HusbandryScene {
    static final int FLOOR = 211, CAPTION = 222;
    enum Animal { CHICKEN, SHEEP, COW, PIG, RABBIT, HORSE }
    record Resident(Animal animal, int x, int feet, boolean young) {}
    record Motion(int step, int head, int tail) {}
    record Particle(int x, int y, int alpha) {}

    private static final List<List<Resident>> PENS = List.of(
            List.of(new Resident(Animal.CHICKEN, 4, 198, false),
                    new Resident(Animal.CHICKEN, 19, 209, true)),
            List.of(new Resident(Animal.COW, 13, 202, false),
                    new Resident(Animal.SHEEP, 7, 211, true)),
            List.of(new Resident(Animal.PIG, 13, 200, false),
                    new Resident(Animal.RABBIT, 8, 211, false)),
            List.of(new Resident(Animal.HORSE, 13, 201, false),
                    new Resident(Animal.RABBIT, 7, 211, true)),
            List.of(new Resident(Animal.HORSE, 15, 197, false),
                    new Resident(Animal.COW, 6, 211, true)));

    private HusbandryScene() {}
    static int center(int column) { return 45 + (column - 1) * 70; }
    static List<Resident> residents(int column) { return PENS.get(column - 1); }
    static double cycle(int column, long now) {
        return Math.floorMod(now + 461L * column, 2800L) / 2800.0;
    }
    static boolean feeding(int column, long now) {
        double p = cycle(column, now);
        return p >= .25 && p < .55;
    }
    static Motion motion(int column, int index, long now) {
        double p = cycle(column, now + 190L * index);
        int step = p < .25 ? (int)Math.round(2*Math.sin(p * 4 * Math.PI)) : 0;
        int head = feeding(column, now + 190L * index) ? 2 : 0;
        int tail = (int)Math.round(Math.sin(now / 170.0 + column + index));
        return new Motion(step, head, tail);
    }
    static double residentReveal(double reveal, int index) {
        return Math.max(0, Math.min(1, reveal * 1.5 - index * .5));
    }
    static Particle heart(int column, int index, long now) {
        double p = Math.floorMod(now + column * 113L + index * 400L, 1200L) / 1200.0;
        return new Particle(8 + index * 10, 168 - (int)Math.round(14 * p),
                (int)Math.round(220 * Math.sin(Math.PI * p)));
    }
}
