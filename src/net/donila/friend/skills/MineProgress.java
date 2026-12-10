/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.donila.friend.skills.OpenSkills;
import net.donila.friend.skills.WorldSkills;

public final class MineProgress {
    public static final int[] НУЖНО = new int[]{1, 2, 4, 7};
    private static final int[] ЦЕНЫ = new int[]{30, 40, 54, 72, 96, 128, 170, 226, 300};
    public static final int ПОСЛЕДНИЙ = ЦЕНЫ.length + 1;
    public static final String КИРКА = "к1";
    public static final String КАМЕННАЯ = "к2";
    public static final long ПЕРВОЕ_ЖДЁТ_МС = 30000L;
    public static final long ПЕРВОЕ_БЕЗ_ОКНА_МС = 120000L;

    private MineProgress() {
    }

    public static int очки() {
        return Math.max(0, WorldSkills.get().очкиШахты);
    }

    public static int уровень() {
        return Math.max(0, WorldSkills.get().уровеньШахты);
    }

    public static int опыт() {
        return Math.max(0, WorldSkills.get().опытШахты);
    }

    public static int нужноОпыта() {
        int у = MineProgress.уровень();
        return у >= ПОСЛЕДНИЙ ? 0 : ЦЕНЫ[Math.max(0, у - 1)];
    }

    public static float доля() {
        int нужно = MineProgress.нужноОпыта();
        return нужно <= 0 ? 1.0f : Math.min(1.0f, (float)MineProgress.опыт() / (float)нужно);
    }

    public static boolean взят(String id) {
        return OpenSkills.открыт("mine", id);
    }

    public static boolean естьНаЧтоПотратить() {
        return MineProgress.очки() > 0 && OpenSkills.шахта();
    }

    public static boolean скоро(String id) {
        // «Находки» больше не заглушка — прокачка покупается и работает.
        return false;
    }

    public static synchronized boolean взять(String id) {
        WorldSkills н = WorldSkills.get();
        if (КИРКА.equals(id) || MineProgress.скоро(id) || н.очкиШахты <= 0 || MineProgress.взят(id)) {
            return false;
        }
        --н.очкиШахты;
        OpenSkills.открыть("mine", id);
        н.изменено();
        return true;
    }

    /** Gameplay experience: use the actual companion's profile and notify only its owner.
     * Raw profile operations remain available for admin commands and migration. */
    public static int добавитьОпыт(net.donila.friend.entity.BoryaEntity who, int сколько) {
        if (who == null || !who.isAlive() || !(who.getWorld() instanceof net.minecraft.server.world.ServerWorld world)) return 0;
        int earned;
        int level;
        WorldSkills.под(who.хозяин());
        try {
            int before = очки();
            level = добавитьОпыт(сколько);
            earned = очки() - before;
        } finally {
            WorldSkills.назад();
        }
        if (earned <= 0 || who.хозяин() == null) return level;
        var owner = world.getServer().getPlayerManager().getPlayer(who.хозяин());
        if (owner == null || owner.isRemoved()) return level;
        owner.sendMessage(net.minecraft.text.Text.translatable("mcfriend.mine.level", level), true);
        owner.sendMessage(net.minecraft.text.Text.translatable("mcfriend.mine.level_chat", level, earned,
                net.minecraft.text.Text.keybind("key.mcfriend.skills")).formatted(net.minecraft.util.Formatting.GREEN), false);
        owner.playSoundToPlayer(net.minecraft.sound.SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                net.minecraft.sound.SoundCategory.PLAYERS, 1.0f, 1.0f);
        owner.playSoundToPlayer(net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),
                net.minecraft.sound.SoundCategory.PLAYERS, 0.8f, 1.0f);
        if (owner.getWorld() == world && owner.squaredDistanceTo(who) <= 1024.0) {
            world.spawnParticles(net.minecraft.particle.ParticleTypes.HAPPY_VILLAGER,
                    who.getX(), who.getY()+1.0, who.getZ(), 40, 0.5, 0.9, 0.5, 0.05);
            who.показалУровень();
        }
        return level;
    }

    public static synchronized int добавитьОпыт(int сколько) {
        WorldSkills н = WorldSkills.get();
        if (н.уровеньШахты >= ПОСЛЕДНИЙ || сколько <= 0) {
            return 0;
        }
        int был = н.уровеньШахты;
        н.опытШахты = SkillNumbers.add(н.опытШахты, сколько);
        MineProgress.поднять(н);
        н.изменено();
        return н.уровеньШахты > был ? н.уровеньШахты : 0;
    }

    private static void поднять(WorldSkills н) {
        while (н.уровеньШахты >= 1 && н.уровеньШахты < ПОСЛЕДНИЙ && н.опытШахты >= ЦЕНЫ[н.уровеньШахты - 1]) {
            н.опытШахты -= ЦЕНЫ[н.уровеньШахты - 1];
            ++н.уровеньШахты;
            н.очкиШахты = SkillNumbers.add(н.очкиШахты, 1);
        }
        if (н.уровеньШахты >= ПОСЛЕДНИЙ) {
            н.опытШахты = 0;
        }
    }

    public static synchronized void плюсУровень() {
        WorldSkills н = WorldSkills.get();
        if (н.уровеньШахты >= ПОСЛЕДНИЙ) {
            return;
        }
        if (н.уровеньШахты == 0) {
            н.уровеньШахты = 1;
            OpenSkills.открыть("mine", КИРКА);
        } else {
            ++н.уровеньШахты;
            н.очкиШахты = SkillNumbers.add(н.очкиШахты, 1);
        }
        MineProgress.поднять(н);
        н.изменено();
    }

    public static synchronized void сброс() {
        WorldSkills н = WorldSkills.get();
        OpenSkills.закрытьВетку("mine");
        н.очкиШахты = 0;
        н.уровеньШахты = 0;
        н.опытШахты = 0;
        н.стенкиШахтыПоказаны = null;
        н.узлыШахтыПоказаны = null;
        н.ступеньШахтыПоказана = null;
        н.киркаШахтыПоказана = false;
        н.вместеВШахте = 0L;
        н.рудыУчёбы = List.of();
        н.первыйУголь = false;
        н.первоеЖелезо = false;
        н.первыйЛазурит = false;
        н.первыеРуды = List.of();
        н.изменено();
    }

    public static int ступень() {
        return SkillPurchaseRules.tier("mine");
    }

    public static int показаннаяСтупень() {
        Integer п = WorldSkills.get().ступеньШахтыПоказана;
        return п == null ? 1 : п;
    }

    public static synchronized void показатьСтупень(int n) {
        WorldSkills н = WorldSkills.get();
        н.ступеньШахтыПоказана = n;
        н.изменено();
    }

    public static List<Integer> показСтенки() {
        return WorldSkills.get().стенкиШахтыПоказаны;
    }

    public static List<String> показУзлы() {
        return WorldSkills.get().узлыШахтыПоказаны;
    }

    public static synchronized void показать(List<Integer> стенки, List<String> узлы) {
        WorldSkills н = WorldSkills.get();
        н.стенкиШахтыПоказаны = List.copyOf(стенки);
        н.узлыШахтыПоказаны = List.copyOf(узлы);
        н.изменено();
    }

    public static boolean киркаПоказана() {
        return WorldSkills.get().киркаШахтыПоказана;
    }

    public static synchronized void ждатьПервоеКопание() {
        WorldSkills н = WorldSkills.get();
        н.первоеКопаниеЖдёт = true;
        н.окноШахтыОткрылосьМс = 0L;
        н.вернулсяВИгру = false;
        н.первоеКопаниеЖдётСМс = System.currentTimeMillis();
        н.изменено();
    }

    public static boolean первоеКопаниеМожно() {
        WorldSkills н = WorldSkills.get();
        if (!н.первоеКопаниеЖдёт) {
            return true;
        }
        long сейчас = System.currentTimeMillis();
        if (н.первоеКопаниеЖдётСМс == 0L) {
            н.первоеКопаниеЖдётСМс = сейчас;
        }
        if (н.окноШахтыОткрылосьМс > 0L) {
            return н.вернулсяВИгру || сейчас - н.окноШахтыОткрылосьМс >= 30000L;
        }
        return сейчас - н.первоеКопаниеЖдётСМс >= 120000L;
    }

    public static synchronized void первоеКопаниеБыло() {
        WorldSkills н = WorldSkills.get();
        if (н.первоеКопаниеЖдёт) {
            н.первоеКопаниеЖдёт = false;
            н.изменено();
        }
    }

    public static void окноШахтыОткрылось() {
        WorldSkills н = WorldSkills.get();
        if (н != null && н.первоеКопаниеЖдёт) {
            н.окноШахтыОткрылосьМс = System.currentTimeMillis();
            н.вернулсяВИгру = false;
        }
    }

    public static void вИгре() {
        WorldSkills н = WorldSkills.get();
        if (н != null && н.первоеКопаниеЖдёт && н.окноШахтыОткрылосьМс > 0L && !н.вернулсяВИгру) {
            н.вернулсяВИгру = true;
        }
    }

    public static synchronized void показатьКирку() {
        WorldSkills н = WorldSkills.get();
        if (!н.киркаШахтыПоказана) {
            н.киркаШахтыПоказана = true;
            н.изменено();
        }
    }

    public static long вместеВШахте() {
        return Math.max(0L, WorldSkills.get().вместеВШахте);
    }

    public static synchronized long плюсВместе(long тиков) {
        WorldSkills н = WorldSkills.get();
        н.вместеВШахте = SkillNumbers.addLong(н.вместеВШахте, тиков);
        н.изменено();
        return н.вместеВШахте;
    }

    public static synchronized void вместеСтало(long тиков) {
        WorldSkills н = WorldSkills.get();
        н.вместеВШахте = Math.max(0L, тиков);
        н.изменено();
    }

    public static List<String> рудыУчёбы() {
        List<String> р = WorldSkills.get().рудыУчёбы;
        return р == null ? List.of() : р;
    }

    public static synchronized boolean плюсРуда(String метка) {
        List<String> было;
        WorldSkills н = WorldSkills.get();
        List<String> list = было = н.рудыУчёбы == null ? List.of() : н.рудыУчёбы;
        if (было.contains(метка)) {
            return false;
        }
        ArrayList<String> стало = new ArrayList<String>(было);
        стало.add(метка);
        н.рудыУчёбы = List.copyOf(стало);
        н.изменено();
        return true;
    }

    public static boolean первыйУголь() {
        return WorldSkills.get().первыйУголь;
    }

    public static synchronized void первыйУгольСказан() {
        WorldSkills н = WorldSkills.get();
        н.первыйУголь = true;
        н.изменено();
    }

    public static boolean первоеЖелезо() {
        return WorldSkills.get().первоеЖелезо;
    }

    public static synchronized void первоеЖелезоСказано() {
        WorldSkills н = WorldSkills.get();
        н.первоеЖелезо = true;
        н.изменено();
    }

    public static boolean первыйЛазурит() {
        return WorldSkills.get().первыйЛазурит;
    }

    public static synchronized void первыйЛазуритСказан() {
        WorldSkills н = WorldSkills.get();
        н.первыйЛазурит = true;
        н.изменено();
    }

    public static synchronized void первыеРуды(boolean железоБыло, boolean лазуритБыл) {
        WorldSkills н = WorldSkills.get();
        н.первоеЖелезо = железоБыло;
        н.первыйЛазурит = лазуритБыл;
        н.изменено();
    }

    public static boolean перваяБыла(String руда) {
        return WorldSkills.get().первыеРуды.contains(руда);
    }

    public static synchronized void перваяСказана(String руда) {
        WorldSkills н = WorldSkills.get();
        if (!н.первыеРуды.contains(руда)) {
            ArrayList<String> стало = new ArrayList<String>(н.первыеРуды);
            стало.add(руда);
            н.первыеРуды = List.copyOf(стало);
            н.изменено();
        }
    }

    public static synchronized void первыеБыли(Collection<String> были) {
        WorldSkills н = WorldSkills.get();
        н.первыеРуды = List.copyOf(были);
        н.изменено();
    }

    public static int удача() {
        int ур;
        if (MineProgress.взят("удача4")) {
            ур = 4;
        } else {
            ур = MineProgress.взят("удача3") ? 3 : (MineProgress.взят("удача2") ? 2 : (MineProgress.взят("удача1") ? 1 : 0));
        }
        if (BoryaSkills.есть(BoryaSkills.УДАЧА)) {
            ++ур;
        }
        return Math.min(4, ур);
    }
}

