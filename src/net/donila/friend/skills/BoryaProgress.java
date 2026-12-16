/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;
import net.minecraft.server.world.ServerWorld;

public final class BoryaProgress {
    static final long ШАГ = 6000L;
    private static final boolean СТЕНД = System.getProperty("fabric-api.gametest") != null;
    private static final String[] ЗА_ОЧКО = new String[]{"и1", "и2", "и3", "и4", "и5", "бой", "шахта", "добыча", BoryaSkills.ФОНАРИК, BoryaSkills.ГРЯДКА, BoryaSkills.ЗВЕРИ, BoryaSkills.УДАЧА, BoryaSkills.СИЛА, BoryaSkills.БЫСТРО, BoryaSkills.ДОЛГОЖИТЕЛЬ, BoryaSkills.РЫБАЛКА, BoryaSkills.ДОЗОР, BoryaSkills.ЗАЩИТА, BoryaSkills.ПОДАРКИ, BoryaSkills.УЛОВ, BoryaSkills.NETHER_TRAVEL};

    private BoryaProgress() {
    }

    static long нужно(int очков) {
        if (очков <= 0) return 0L;
        long n = очков;
        return SkillNumbers.threshold(n);
    }

    public static void боряЕсть(ServerWorld мир) {
        WorldSkills п = WorldSkills.get();
        if (СТЕНД || п.прожито >= 0L) {
            return;
        }
        п.прожито = 0L;
        п.часыБыли = мир.getTimeOfDay();
        п.изменено();
    }

    static void тик(ServerWorld мир) {
        long часы = мир.getTimeOfDay();
        for (WorldSkills п : WorldSkills.все()) {
            if (п.прожито < 0L) {
                continue;
            }
            long прошло = часы - п.часыБыли;
            п.часыБыли = часы;
            if (SkillPurchaseRules.complete(п,"borya")
                    || net.donila.friend.entity.OwnLoading.ownerOffline(мир.getServer(), п.ownerId())) continue;
            // Сон перескакивает ночь одним скачком (~11000 тиков). Это не
            // прожитое время Бори: раньше каждая ночь надувала прогресс на
            // пару очков. Большие скачки просто переставляют отметку.
            if (прошло > 1000L) {
                continue;
            }
            if (прошло > 0L) {
                п.прожито = SkillNumbers.addLong(п.прожито, прошло);
                п.изменено();
            }
        }
    }

    public static void часыСдвинули(ServerWorld мир) {
        WorldSkills п = WorldSkills.get();
        if (п.прожито >= 0L) {
            п.часыБыли = мир.getTimeOfDay();
            п.изменено();
        }
    }

    public static int заработано() {
        WorldSkills p=WorldSkills.get();
        return SkillNumbers.add(SkillNumbers.earned(p.прожито),p.debugBoryaPoints);
    }

    public static float доля() {
        long прожито = WorldSkills.get().прожито;
        if (прожито <= 0L) {
            return 0.0f;
        }
        int earned = SkillNumbers.earned(прожито);
        long было = BoryaProgress.нужно(earned);
        return (float)Math.min(1.0, (double)(прожито - было) / (6000L * (earned + 1L)));
    }

    public static int очки() {
        return Math.max(0, BoryaProgress.заработано() - WorldSkills.get().очкиБориВзято);
    }

    public static boolean естьЧтоВзять() {
        for (String id : ЗА_ОЧКО) {
            if (!BoryaProgress.доступен(id)) continue;
            return true;
        }
        return false;
    }

    public static boolean естьНаЧтоПотратить() {
        return BoryaProgress.очки() > 0 && BoryaProgress.естьЧтоВзять();
    }

    public static boolean доступен(String id) {
        // Reserved slots are visual only and cannot be purchased even through a direct call.
        if (id == null || id.startsWith("nether_reserved_")) return false;
        if (OpenSkills.открыт("borya", id)) {
            return false;
        }
        if (id.length() == 2 && id.charAt(0) == 'и' && Character.isDigit(id.charAt(1))) {
            int ст = id.charAt(1) - 48;
            return ст == 1 || OpenSkills.открыт("borya", "и" + (ст - 1));
        }
        return true;
    }

    public static boolean взять(String id) {
        return BoryaProgress.взять("borya", id);
    }

    public static synchronized boolean взять(String ветка, String id) {
        if (BoryaProgress.очки() <= 0 || !BoryaProgress.доступен(ветка, id)) {
            return false;
        }
        WorldSkills п = WorldSkills.get();
        ++п.очкиБориВзято;
        OpenSkills.открыть(ветка, id);
        п.изменено();
        return true;
    }

    public static boolean доступен(String ветка, String id) {
        if (!"borya".equals(ветка)) {
            return !OpenSkills.открыт(ветка, id);
        }
        return BoryaProgress.доступен(id);
    }

    /** Operator reset of this branch only. Restart the skill clock without
     * touching the entity, other branches or an uninitialized profile. */
    public static synchronized void сброс(ServerWorld мир) {
        WorldSkills п = WorldSkills.get();
        OpenSkills.закрытьВетку("borya");
        if (п.прожито >= 0L) {
            п.прожито = 0L;
            п.часыБыли = мир.getTimeOfDay();
        }
        п.debugBoryaPoints = 0;
        п.очкиБориВзято = 0;
        п.очкиБориПоказано = 0;
        п.ступеньБориПоказана = null;
        п.изменено();
    }

    public static synchronized int новоеОчко() {
        WorldSkills п = WorldSkills.get();
        int заработано = BoryaProgress.заработано();
        if (заработано <= п.очкиБориПоказано) {
            return 0;
        }
        п.очкиБориПоказано = заработано;
        п.изменено();
        return заработано;
    }
}

