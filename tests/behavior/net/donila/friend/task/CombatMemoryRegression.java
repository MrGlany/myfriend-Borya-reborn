package net.donila.friend.task;

import java.util.UUID;

public final class CombatMemoryRegression {
    private static void check(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    public static void main(String[] args) {
        CombatMemory world1 = new CombatMemory(), world2 = new CombatMemory();
        UUID mob = UUID.randomUUID(), a = UUID.randomUUID(), b = UUID.randomUUID(), companion = UUID.randomUUID();
        world1.playerHit(mob, a, 3f, 10);
        world1.playerHit(mob, b, 7f, 11);
        check(world1.damage(mob, a, 12) == 3f && world1.damage(mob, b, 12) == 7f, "owners mixed");
        check(world2.damage(mob, a, 12) == 0, "worlds mixed");
        world1.companionHit(mob, companion, a, 13);
        CombatMemory.Credit credit = world1.death(mob, 14);
        check(credit.companion().equals(companion) && credit.owner().equals(a), "wrong credit");
        check(world1.death(mob, 15) == null, "reward duplicated");
        check(world1.damage(mob, a, 15) == 3f, "joint fight memory disappeared");
        world1.expire(2000);
        check(world1.damage(mob, a, 2000) == 0, "stale fight");
        world1.creeper(mob, 100);
        check(world1.expectedExplosion(mob, 101) && !world1.expectedExplosion(mob, 99)
                && !world2.expectedExplosion(mob, 101), "creeper context wrong");
        world1.expire(301);
        check(!world1.expectedExplosion(mob, 301), "stale creeper");
        System.out.println("Combat memory: 8 checks passed");
    }
}
