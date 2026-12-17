package net.donila.friend.entity;

import java.util.function.IntUnaryOperator;

/** Per-companion shuffle bag: no repeated catnip reaction until every line is used. */
final class CatnipEnjoyLines {
    static final int COUNT = 24;
    private static final String PREFIX = "mcfriend.catnip.enjoy.";
    private final int[] order = new int[COUNT];
    private int cursor = COUNT;
    private int previous = -1;

    String next(IntUnaryOperator random) {
        if (cursor == COUNT) {
            for (int i = 0; i < COUNT; i++) order[i] = i;
            for (int i = COUNT - 1; i > 0; i--) {
                int j = random.applyAsInt(i + 1);
                int swap = order[i]; order[i] = order[j]; order[j] = swap;
            }
            // Also avoid the same line either side of a reshuffle.
            if (order[0] == previous) {
                int j = 1 + random.applyAsInt(COUNT - 1);
                order[0] = order[j]; order[j] = previous;
            }
            cursor = 0;
        }
        previous = order[cursor++];
        return PREFIX + previous;
    }
}
