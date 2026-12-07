package net.donila.friend.entity;

/** Per-walker completed search metrics; reports do not own navigation state. */
final class RouteSearchStats {
    private float lastMillis;
    private int lastCells;
    private int count;
    private double totalMillis;

    void completed(double millis, int cells) {
        lastMillis = (float)millis;
        lastCells = cells;
        count++;
        totalMillis += millis;
    }
    float lastMillis() { return lastMillis; }
    int lastCells() { return lastCells; }
    int count() { return count; }
    double totalMillis() { return totalMillis; }
}
