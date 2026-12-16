/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.skills.WorldSkills;

public final class OpenSkills {
    public static final String БОРЯ = "borya";
    public static final String БОЙ = "fight";
    public static final String ШАХТА = "mine";

    private OpenSkills() {
    }

    public static boolean открыт(String ветка, String id) {
        return OpenSkills.список().contains(ветка + "." + id);
    }

    public static synchronized boolean переключить(String ветка, String id) {
        String ключ;
        boolean открыт;
        ArrayList<String> новые = new ArrayList<String>(OpenSkills.список());
        boolean bl = открыт = !новые.remove(ключ = ветка + "." + id);
        if (открыт) {
            новые.add(ключ);
        }
        OpenSkills.сохранить(новые);
        return открыт;
    }

    public static synchronized void открыть(String ветка, String id) {
        String ключ = ветка + "." + id;
        if (OpenSkills.список().contains(ключ)) {
            return;
        }
        ArrayList<String> новые = new ArrayList<String>(OpenSkills.список());
        новые.add(ключ);
        OpenSkills.сохранить(новые);
    }

    public static synchronized void закрытьВетку(String ветка) {
        ArrayList<String> новые = new ArrayList<String>(OpenSkills.список());
        новые.removeIf(к -> к.startsWith(ветка + "."));
        OpenSkills.сохранить(новые);
    }

    public static int инструменты() {
        for (int ст = 5; ст >= 1; --ст) {
            if (!OpenSkills.открыт(БОРЯ, "и" + ст)) continue;
            return ст;
        }
        return 0;
    }

    public static boolean бой() {
        return OpenSkills.открыт(БОРЯ, "бой");
    }

    public static boolean шахта() {
        return OpenSkills.открыт(БОРЯ, "шахта");
    }

    public static boolean добыча() {
        return OpenSkills.открыт(БОРЯ, "добыча");
    }

    private static List<String> список() {
        return WorldSkills.get().открытые;
    }

    private static void сохранить(List<String> новые) {
        WorldSkills п = WorldSkills.get();
        п.открытые = List.copyOf(новые);
        SkillPurchaseRules.clearCompleted(п);
        п.изменено();
    }
}

