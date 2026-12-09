package net.donila.friend.entity;

import net.minecraft.util.math.BlockPos;

/** Short-lived requests; not persisted and never shared by companions. */
final class CompanionRequests {
    private static final long WALK_TICKS = 1200L, LOOT_TICKS = 2400L;
    private BlockPos destination;
    private long walkUntil, lootUntil;
    private long oreUntil = -1L;
    void walk(BlockPos pos, int age) {
        if (pos != null) { destination = pos.toImmutable(); walkUntil = age + WALK_TICKS; clearOre(); }
    }
    BlockPos destination(int age) { return age < walkUntil ? destination : null; }
    void clearWalk() { destination = null; walkUntil = -1L; }
    void loot(int age) { lootUntil = age + LOOT_TICKS; }
    boolean looting(int age) { return age < lootUntil; }
    void clearLoot() { lootUntil = -1L; }
    void ore(int age) { clearWalk(); oreUntil = age + 1200L; }
    boolean mining(int age) { return age < oreUntil; }
    void clearOre() { oreUntil = -1L; }
    void clear() { clearWalk(); clearLoot(); clearOre(); }
}
