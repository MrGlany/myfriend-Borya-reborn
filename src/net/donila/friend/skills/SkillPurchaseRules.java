package net.donila.friend.skills;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Common purchase rules. Clients never supply prices, prerequisites or owner IDs. */
public final class SkillPurchaseRules {
    private record Node(String id, int tier, String previous) {}
    private static Node node(String id,int tier,String previous) { return new Node(id,tier,previous); }
    private static final List<Node> FIGHT = List.of(
            node("м1",1,null), node("м2",2,"м1"), node("м3",3,"м2"), node("м4",4,"м3"), node("м5",5,"м4"),
            node("б1",1,null), node("б2",2,"б1"), node("б3",3,"б2"), node("б4",4,"б3"),
            node("лук",2,null), node("скелеты",3,null), node("крипер",4,null), node("арбалет",5,"лук"),
            node("меткость",5,"лук"), node("размах",2,"м1"), node("щит",3,null),
            node("прыжок",4,null), node("булава",5,"м5"));
    private static final List<Node> MINE = List.of(
            node("к1",1,null), node("к2",2,"к1"), node("к3",3,"к2"), node("к4",4,"к3"), node("к5",5,"к4"),
            node("сам",3,"к3"), node("удача1",3,null), node("удача2",4,"удача1"),
            node("удача3",5,"удача2"), node("удача4",5,"удача3"), node("находки",4,"сам"));
    private static final Map<String,List<String>> BRANCHES = Map.of(
            "garden", List.of("wooden_hoe","stone_hoe","iron_hoe","diamond_hoe","netherite_hoe"),
            "herd", List.of("wheat_seeds","wheat","carrot","golden_carrot","enchanted_golden_apple"),
            "friend", List.of("heart_1","heart_2","heart_3","heart_4","heart_5"),
            "build", List.of("oak_log","bricks","iron_pickaxe","chest","diamond_block"));
    private static final Set<String> BORYA = Set.of("и1","и2","и3","и4","и5","бой","шахта","добыча",
            BoryaSkills.ФОНАРИК,BoryaSkills.ГРЯДКА,BoryaSkills.ЗВЕРИ,BoryaSkills.УДАЧА,
            BoryaSkills.СИЛА,BoryaSkills.БЫСТРО,BoryaSkills.ДОЛГОЖИТЕЛЬ,BoryaSkills.РЫБАЛКА,
            BoryaSkills.ДОЗОР,BoryaSkills.ЗАЩИТА,BoryaSkills.ПОДАРКИ,BoryaSkills.УЛОВ,BoryaSkills.NETHER_TRAVEL);

    private SkillPurchaseRules() {}

    static boolean complete(WorldSkills profile, String branch) {
        List<String> ids = switch (branch) {
            case "borya" -> List.copyOf(BORYA);
            case "fight" -> FIGHT.stream().map(Node::id).toList();
            case "mine" -> MINE.stream().map(Node::id).toList();
            default -> BRANCHES.get(branch);
        };
        return ids != null && ids.stream().allMatch(id -> profile.открытые.contains(branch + "." + id));
    }

    static boolean complete(String branch) { return complete(WorldSkills.get(), branch); }

    /** Discard only surplus in fully purchased trees, including fractional progress. */
    static boolean clearCompleted(WorldSkills p) {
        boolean changed = false;
        if (complete(p,"borya")) {
            int earned = SkillNumbers.add(SkillNumbers.earned(p.прожито),p.debugBoryaPoints);
            long lived = p.прожито < 0 ? p.прожито : SkillNumbers.threshold(SkillNumbers.earned(p.прожито));
            if (p.очкиБориВзято != earned || p.очкиБориПоказано != earned || p.прожито != lived) {
                p.очкиБориВзято = earned;
                p.очкиБориПоказано = earned;
                p.прожито = lived;
                changed = true;
            }
        }
        if (complete(p,"fight") && (p.очкиБоя != 0 || p.опытБоя != 0)) {
            p.очкиБоя = 0; p.опытБоя = 0; changed = true;
        }
        if (complete(p,"mine") && (p.очкиШахты != 0 || p.опытШахты != 0)) {
            p.очкиШахты = 0; p.опытШахты = 0; changed = true;
        }
        if (complete(p,"garden") && (p.очкиСада != 0 || p.gardenActionRemainder != 0)) {
            p.очкиСада = 0; p.gardenActionRemainder = 0; changed = true;
        }
        if (complete(p,"herd") && (p.очкиСтада != 0 || p.herdActionRemainder != 0)) {
            p.очкиСтада = 0; p.herdActionRemainder = 0; changed = true;
        }
        if (complete(p,"friend") && p.очкиДружбы != 0) { p.очкиДружбы = 0; changed = true; }
        if (complete(p,"build") && p.очкиСтройки != 0) { p.очкиСтройки = 0; changed = true; }
        return changed;
    }

    public static boolean wallOpen(String branch,int after) {
        List<Node> nodes;
        int[] needed;
        if ("fight".equals(branch)) { nodes=FIGHT;needed=FightProgress.НУЖНО; }
        else if ("mine".equals(branch)) { nodes=MINE;needed=MineProgress.НУЖНО; }
        else return false;
        if(after<1 || after>needed.length) return false;
        long owned=nodes.stream().filter(n->n.tier<=after && OpenSkills.открыт(branch,n.id)).count();
        return owned>=needed[after-1];
    }

    public static int tier(String branch) {
        int tier=1;
        while(tier<5 && wallOpen(branch,tier)) tier++;
        return tier;
    }

    private static boolean canTree(String branch,String id,List<Node> nodes) {
        Node node=nodes.stream().filter(n->n.id.equals(id)).findFirst().orElse(null);
        if(node==null || (node.previous!=null && !OpenSkills.открыт(branch,node.previous))) return false;
        for(int wall=1;wall<node.tier;wall++) if(!wallOpen(branch,wall)) return false;
        return true;
    }

    public static boolean canPurchase(String branch,String id) {
        if(branch==null || id==null || OpenSkills.открыт(branch,id)) return false;
        if ("borya".equals(branch))
            return BORYA.contains(id) && BoryaProgress.очки()>0 && BoryaProgress.доступен(id);
        if ("fight".equals(branch))
            return OpenSkills.бой() && FightProgress.очки()>0 && canTree(branch,id,FIGHT);
        if ("mine".equals(branch))
            return OpenSkills.шахта() && MineProgress.очки()>0 && !MineProgress.КИРКА.equals(id)
                    && !MineProgress.скоро(id) && canTree(branch,id,MINE);
        if ("build".equals(branch) && (!net.donila.friend.build.BuildSkills.unlocked() || "oak_log".equals(id))) return false;
        List<String> row=BRANCHES.get(branch);
        if(row==null || BranchPoints.очки(branch)<=0) return false;
        int index=row.indexOf(id);
        if(index<0) return false;
        if(index==0 || OpenSkills.открыт(branch,row.get(index-1))) return true;
        // Allow repair of old saves with a later purchase but a gap before it.
        for(int i=index+1;i<row.size();i++) if(OpenSkills.открыт(branch,row.get(i))) return true;
        return false;
    }

    public static boolean purchase(String branch,String id) {
        if(!canPurchase(branch,id)) return false;
        return switch(branch) {
            case "borya" -> BoryaProgress.взять(id);
            case "fight" -> FightProgress.взять(id);
            case "mine" -> MineProgress.взять(id);
            default -> BranchPoints.взять(branch,id);
        };
    }
}
