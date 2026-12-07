package net.donila.friend.move;

public final class RouteFailureMemoryRegression {
    public static void main(String[] args) {
        RouteFailureMemory<String> memory = new RouteFailureMemory<>();
        RouteFailureMemory<String> other = new RouteFailureMemory<>();
        if (memory.record("edge", 1) != 1 || memory.record("edge", 2) != 2 || !memory.banned(2).isEmpty())
            throw new AssertionError("Premature ban");
        if (memory.record("edge", 3) != 3 || !memory.banned(3).contains("edge") || !other.banned(3).isEmpty())
            throw new AssertionError("Ban missing or shared");
        if (!memory.banned(1203).isEmpty() || memory.size() != 0) throw new AssertionError("Ban did not expire");
        memory.record("single", 1204);
        if (memory.record("single", 2404) != 1) throw new AssertionError("Incomplete strikes never expire");
        for (int i = 0; i < 2000; i++) memory.record("edge-" + i, 2405);
        if (memory.size() != 512) throw new AssertionError("Unbounded failure memory");
        if (!memory.banned(0).isEmpty() || memory.size() != 0) throw new AssertionError("Clock rollback");
        System.out.println("RouteFailureMemory regression passed");
    }
}
