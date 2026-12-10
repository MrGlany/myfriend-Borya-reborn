package net.donila.friend.okno;

/** Common limits for window payloads; reject malformed data before allocation or rendering. */
public final class WindowPacketValidation {
    public static final int MAX_SECTIONS = 75;
    private WindowPacketValidation() {}
    public static boolean canCacheSection(int size, boolean replacing) {
        return replacing || size < MAX_SECTIONS;
    }
    public static int count(int count, int max, String field) {
        if (count < 0 || count > max) throw new IllegalArgumentException("Invalid window " + field);
        return count;
    }
    public static void tracked(boolean[] seen, int id) {
        if (id < 0 || id >= seen.length || seen[id]) throw new IllegalArgumentException("Invalid/duplicate tracked id");
        seen[id] = true;
    }
    public static void position(double x, double y, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                || Math.abs(x) > 30_000_100 || Math.abs(z) > 30_000_100 || Math.abs(y) > 20_000_000)
            throw new IllegalArgumentException("Invalid window entity position");
    }
    public static void light(byte[] bytes) {
        if (bytes.length == 2048) return;
        if (bytes.length != 1 || bytes[0] < 0 || bytes[0] > 15)
            throw new IllegalArgumentException("Invalid window light section");
    }
    public static void unique(java.util.Set<Integer> seen, int id) {
        if (!seen.add(id)) throw new IllegalArgumentException("Duplicate window entity id");
    }
    public static void angles(float... values) {
        for (float value : values) if (!Float.isFinite(value)) throw new IllegalArgumentException("Invalid window animation");
    }
}
