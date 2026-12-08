/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;

public final class SkillTiers {
    public static final String[] ВЕТКИ = new String[]{"borya", "mine", "herd", "garden", "fight", "friend", "build"};
    private static final Map<String, Integer> СТУПЕНЬ = new ConcurrentHashMap<String, Integer>();
    private static final Map<String, Integer> ПОКАЗАНО = new ConcurrentHashMap<String, Integer>();

    private SkillTiers() {
    }

    public static int ступень(String ветка) {
        if ("fight".equals(ветка)) {
            return FightProgress.ступень();
        }
        if ("mine".equals(ветка)) {
            return MineProgress.ступень();
        }
        if ("borya".equals(ветка)) {
            return Math.max(1, OpenSkills.инструменты());
        }
        return SkillTiers.сохранённая(ветка);
    }

    static int boundedTier(int tier) { return Math.max(0, Math.min(3, tier)); }

    private static int сохранённая(String ветка) {
        WorldSkills п = WorldSkills.get();
        return switch (ветка) {
            // Ступень от 0: ветку ещё не прокачивали. Экран проводит это как
            // «0 очков / пустая шкала», а не фантомный «1» (issue #5).
            case "garden" -> boundedTier(п.ступеньСада);
            case "herd" -> boundedTier(п.ступеньСтада);
            case "friend" -> boundedTier(п.ступеньДружбы);
            case "build" -> boundedTier(п.ступеньСтройки);
            default -> 1;
        };
    }

    private static void сохранить(String ветка, int n) {
        WorldSkills п = WorldSkills.get();
        switch (ветка) {
            case "garden" -> п.ступеньСада = n;
            case "herd" -> п.ступеньСтада = n;
            case "friend" -> п.ступеньДружбы = n;
            case "build" -> п.ступеньСтройки = n;
            default -> {
                return;
            }
        }
        п.изменено();
    }

    public static int показано(String ветка) {
        if ("fight".equals(ветка)) {
            return Math.min(SkillTiers.ступень(ветка), FightProgress.показаннаяСтупень());
        }
        if ("mine".equals(ветка)) {
            return Math.min(SkillTiers.ступень(ветка), MineProgress.показаннаяСтупень());
        }
        if ("borya".equals(ветка)) {
            Integer п = WorldSkills.get().ступеньБориПоказана;
            return Math.min(SkillTiers.ступень(ветка), п == null ? 1 : п);
        }
        // Эта ветка ещё не прокачана (ступаень == 0), но отрисовка узлов идёт
        // по «показано» как индексу в списке ступеней — её не спускать ниже 1.
        return Math.max(1, SkillTiers.ступень(ветка));
    }

    private static boolean своя(String ветка) {
        return "fight".equals(ветка) || "borya".equals(ветка) || "mine".equals(ветка);
    }

    public static void поставить(String ветка, int n) {
        if (SkillTiers.своя(ветка)) {
            return;
        }
        int ст = Math.max(1, Math.min(3, n));
        SkillTiers.сохранить(ветка, ст);
        SkillTiers.показать(ветка, ст);
    }

    public static synchronized boolean повысить(String ветка) {
        if (SkillTiers.своя(ветка)) {
            return false;
        }
        int ст = SkillTiers.ступень(ветка);
        if (ст >= 3) {
            return false;
        }
        SkillTiers.сохранить(ветка, ст + 1);
        SkillTiers.показать(ветка, ст + 1);
        return true;
    }

    public static void показать(String ветка, int n) {
        int ст = Math.max(1, Math.min(SkillTiers.ступень(ветка), n));
        if ("fight".equals(ветка)) {
            FightProgress.показатьСтупень(ст);
            return;
        }
        if ("mine".equals(ветка)) {
            MineProgress.показатьСтупень(ст);
            return;
        }
        if ("borya".equals(ветка)) {
            WorldSkills п = WorldSkills.get();
            п.ступеньБориПоказана = ст;
            п.изменено();
            return;
        }
        // Other branches display the actual tier; presentation must never change progression.
    }

    public static boolean есть(String ветка) {
        for (String в : ВЕТКИ) {
            if (!в.equals(ветка)) continue;
            return true;
        }
        return false;
    }
}

