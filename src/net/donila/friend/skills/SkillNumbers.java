package net.donila.friend.skills;

/** Overflow-safe progression arithmetic; does not change ordinary progression costs. */
final class SkillNumbers {
    private SkillNumbers() {}
    static int add(int value, int gain) {
        return (int)Math.min(Integer.MAX_VALUE, (long)Math.max(0,value) + Math.max(0,gain));
    }
    static long addLong(long value, long gain) {
        long a = Math.max(0,value), b = Math.max(0,gain);
        return a > Long.MAX_VALUE - b ? Long.MAX_VALUE : a+b;
    }
    static long threshold(long points) {
        if (points <= 0) return 0;
        // 3000*n*(n+1), with saturation rather than wrapped multiplication.
        if (points >= Long.MAX_VALUE / 3000 / (points+1) + 1) return Long.MAX_VALUE;
        return 3000L*points*(points+1);
    }
    static int earned(long ticks) {
        if (ticks <= 0) return 0;
        int low=0, high=100_000_000;
        long budget=ticks/3000L;
        while (low < high) {
            int mid=low+(high-low+1)/2;
            if ((long)mid*(mid+1L)<=budget) low=mid;
            else high=mid-1;
        }
        return low;
    }
}
