package net.donila.friend.skills;

/** Дополнительные навыки ветки «Боря». */
public final class BoryaSkills {
    public static final String NETHER_TRAVEL = "nether_travel";
    public static final String ФОНАРИК = "фонарик";
    public static final String ГРЯДКА = "грядка";
    public static final String ЗВЕРИ = "звери";
    public static final String УДАЧА = "удача";
    public static final String СИЛА = "сила";
    public static final String БЫСТРО = "быстро";
    public static final String ДОЛГОЖИТЕЛЬ = "долгожитель";
    public static final String РЫБАЛКА = "рыбалка";
    public static final String ДОЗОР = "дозор";
    public static final String ЗАЩИТА = "защита";
    public static final String ПОДАРКИ = "подарки";
    public static final String УЛОВ = "улов";

    private BoryaSkills() {
    }

    public static boolean netherTravel(java.util.UUID owner) {
        if (owner == null) return false;
        WorldSkills.под(owner);
        try { return есть(NETHER_TRAVEL); } finally { WorldSkills.назад(); }
    }

    public static boolean есть(String id) {
        return OpenSkills.открыт("borya", id);
    }
}
