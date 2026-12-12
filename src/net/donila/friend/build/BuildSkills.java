package net.donila.friend.build;

import net.donila.friend.skills.OpenSkills;

/** Узлы отдельной ветки «Строительство». */
public final class BuildSkills {
    public static final String ВЕТКА = "build";
    public static final String СТРОИТЕЛЬ = "oak_log";
    public static final String СКОРОСТЬ = "bricks";
    public static final String САМ = "iron_pickaxe";
    public static final String СКЛАД = "chest";
    public static final int[] ПОРЯДОК = new int[]{0, 1, 2, 3, 4};

    private BuildSkills() {
    }

    public static boolean есть(String id) {
        return OpenSkills.открыт(ВЕТКА, id);
    }

    public static boolean unlocked() { return есть(СТРОИТЕЛЬ); }

    public static boolean unlocked(net.donila.friend.entity.BoryaEntity who) {
        net.donila.friend.skills.WorldSkills.под(who.хозяин());
        try { return unlocked(); }
        finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    /** The first completed physical repair is a free unlock, not a purchase. */
    public static boolean completedRepair(net.donila.friend.entity.BoryaEntity who) {
        if (who.хозяин() == null || !who.isAlive() || !(who.getWorld() instanceof net.minecraft.server.world.ServerWorld)) return false;
        net.donila.friend.skills.WorldSkills.под(who.хозяин());
        try {
            if (unlocked()) return false;
            OpenSkills.открыть(ВЕТКА, СТРОИТЕЛЬ);
            net.donila.friend.skills.BranchPoints.заработать(who, ВЕТКА, 1);
            return true;
        } finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    /** Blueprints become available at the third tier; the first two are landscaping. */
    public static boolean buildings(net.donila.friend.entity.BoryaEntity who) {
        net.donila.friend.skills.WorldSkills.под(who.хозяин());
        try { return unlocked() && есть(СКОРОСТЬ) && есть(САМ); }
        finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    /** Same placement cadence for blueprint building and terrain restoration. */
    public static int placementTicks(net.donila.friend.entity.BoryaEntity who) {
        net.donila.friend.skills.WorldSkills.под(who.хозяин());
        try { return скорость() ? 4 : 8; }
        finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    /** Tier four grants procurement, not the legacy tier-three pickaxe ID. */
    public static boolean сам() {
        return unlocked() && есть(СКОРОСТЬ) && есть(САМ) && есть(СКЛАД);
    }

    public static boolean procurement(net.donila.friend.entity.BoryaEntity who) {
        if (who.хозяин() == null) return false;
        net.donila.friend.skills.WorldSkills.под(who.хозяин());
        try { return сам(); }
        finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    /** Tier V is evaluated in the companion owner's profile, never a global selection. */
    public static boolean trader(net.donila.friend.entity.BoryaEntity who) {
        if(who.хозяин()==null)return false;
        net.donila.friend.skills.WorldSkills.под(who.хозяин());
        try { return сам() && есть("diamond_block"); }
        finally { net.donila.friend.skills.WorldSkills.назад(); }
    }

    /** The introductory creeper repair must remain possible before skills unlock. */
    public static boolean repairProcurement(net.donila.friend.entity.BoryaEntity who, boolean manual) {
        return procurement(who) || !manual && !unlocked(who);
    }

    public static boolean скорость() {
        return есть(СКОРОСТЬ);
    }

    public static boolean склад() {
        return есть(СКЛАД);
    }
}
