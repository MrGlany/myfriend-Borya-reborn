package net.donila.friend.skills;
import net.donila.friend.build.BuildSkills;

/** Operator-only operations, on the profile selected by the command. */
public final class DebugSkillPoints {
    private DebugSkillPoints() {}
    public static void unlock(String branch) {
        switch (branch) {
            case "fight" -> OpenSkills.открыть("borya", "бой");
            case "mine" -> {
                OpenSkills.открыть("borya", "шахта");
                OpenSkills.открыть("mine", MineProgress.КИРКА);
                WorldSkills p=WorldSkills.get();
                if (p.уровеньШахты==0) {
                    p.уровеньШахты=1;
                    p.изменено();
                }
            }
            case "build" -> OpenSkills.открыть(BuildSkills.ВЕТКА, BuildSkills.СТРОИТЕЛЬ);
            default -> { } // Other branches are already accessible.
        }
    }
    public static void grant(String branch,int amount) {
        if (amount<=0 || !SkillTiers.есть(branch)) return;
        unlock(branch);
        if (SkillPurchaseRules.complete(branch)) return;
        WorldSkills p=WorldSkills.get();
        switch (branch) {
            case "borya" -> p.debugBoryaPoints=SkillNumbers.add(p.debugBoryaPoints,amount);
            case "fight" -> p.очкиБоя=SkillNumbers.add(p.очкиБоя,amount);
            case "mine" -> p.очкиШахты=SkillNumbers.add(p.очкиШахты,amount);
            default -> BranchPoints.заработать(branch,amount);
        }
        p.изменено();
    }
}
