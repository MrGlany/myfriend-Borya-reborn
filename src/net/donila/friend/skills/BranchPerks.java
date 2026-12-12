package net.donila.friend.skills;

/** Дополнительные апгрейды внутри веток «Дружба», «Садовничество», «Животноводство». */
public final class BranchPerks {
    private BranchPerks() {
    }

    public static boolean есть(String ветка, String id) {
        return OpenSkills.открыт(ветка, id);
    }

    private static final String[] GARDEN={"wooden_hoe","stone_hoe","iron_hoe","diamond_hoe","netherite_hoe"};
    private static final String[] HERD={"wheat_seeds","wheat","carrot","golden_carrot","enchanted_golden_apple"};
    private static final String[] NONE={};
    private static final double[] GARDEN_TICKS={70,62,48,30,24,20};
    private static final double[] HERD_TICKS={170,150,112,66,60,53};

    /** Purchased nodes, not the legacy 0..3 animation stage. Base activity is allowed
     * before the first purchase so that the first point can actually be earned. */
    public static int farmRank(String branch) {
        String[] ids=switch(branch) {
            case "garden" -> GARDEN;
            case "herd" -> HERD;
            default -> NONE;
        };
        int n=0;
        for(String id:ids)if(есть(branch,id))n++;
        return n;
    }

    public static double farmSpeed(String branch) {
        int rank=farmRank(branch);
        // Keep the established high-tier cadence; make rank I meaningful too.
        double multiplier="garden".equals(branch)
                ?GARDEN_TICKS[rank]/70.0
                :HERD_TICKS[rank]/170.0;
        String perk="garden".equals(branch)?BoryaSkills.ГРЯДКА:BoryaSkills.ЗВЕРИ;
        if(BoryaSkills.есть(perk))multiplier*=0.8;
        return multiplier;
    }
}
