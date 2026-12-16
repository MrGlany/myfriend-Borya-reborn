package net.donila.friend.skills;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;

/**
 * Свои очки для веток «Садовничество», «Животноводство» и «Дружба».
 *
 * <p>Раньше эти ветки покупались за общие очки Бори: одно и то же очко
 * можно было потратить сразу в четырёх деревьях. Теперь у каждой ветки
 * отдельный кошелёк, и очки приходят только от её собственных дел:
 * грядки, звери и цветы/время рядом с игроком.
 */
public final class BranchPoints {
    private static final Map<BoryaEntity, Map<String, Long>> ОПОВЕЩЕНО = new java.util.WeakHashMap<>();
    private static final long ОПОВЕЩАТЬ_НЕ_ЧАЩЕ = 1200L;
    static final int GARDEN_ACTIONS_PER_POINT = 5;

    private BranchPoints() {
    }

    /** Русское имя ветки — для сообщений в чате. */
    public static String название(String ветка) {
        return switch (ветка) {
            case "mine" -> "Шахта";
            case "fight" -> "Бой";
            case "garden" -> "Садовничество";
            case "herd" -> "Животноводство";
            case "friend" -> "Дружба";
            case "build" -> "Строительство";
            default -> "Боря";
        };
    }

    /** Shared presentation for all seven skill branches; names translate on the recipient's client. */
    public static void notifyPoint(PlayerEntity player, String branch, int earned) {
        if (earned <= 0) return;
        Text name = Text.translatable("mcfriend.branch.name." + branch);
        player.sendMessage(Text.translatable("mcfriend.branch.point", name), true);
        player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.9f, 1.1f);
        player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.PLAYERS, 0.7f, 1.2f);
        Text key = Text.keybind("key.mcfriend.skills");
        Text chat = earned == 1
                ? Text.translatable("mcfriend.branch.point_chat", name, key)
                : Text.translatable("mcfriend.branch.points_chat", name, key, earned);
        player.sendMessage(chat.copy().formatted(Formatting.GREEN), false);
    }

    public static boolean своя(String ветка) {
        return "garden".equals(ветка) || "herd".equals(ветка) || "friend".equals(ветка) || "build".equals(ветка);
    }

    public static int очки(String ветка) {
        WorldSkills п = WorldSkills.get();
        return switch (ветка) {
            case "garden" -> Math.max(0, п.очкиСада);
            case "herd" -> Math.max(0, п.очкиСтада);
            case "friend" -> Math.max(0, п.очкиДружбы);
            case "build" -> Math.max(0, п.очкиСтройки);
            default -> 0;
        };
    }

    /**
     * Сколько очков ветка уже заработала: неистраченные плюс купленные узлы.
     *
     * <p>Раньше окно показывало «ступень» ветки, а она росла только от
     * покупок и упиралась в 3, хотя узлов пять. Из-за этого три заработанных
     * очка всё ещё рисовали «первый уровень». Считаем именно заработанное:
     * так шкала из пяти делений честно показывает прогресс, а стартовый
     * «build.oak_log» (он выдаётся бесплатно) не считается покупкой.
     */
    public static int заработано(String ветка) {
        if (!BranchPoints.своя(ветка)) {
            return 0;
        }
        int куплено = 0;
        for (String ключ : WorldSkills.get().открытые) {
            if (!ключ.startsWith(ветка + ".")) {
                continue;
            }
            if ("build".equals(ветка) && "build.oak_log".equals(ключ)) {
                continue;
            }
            ++куплено;
        }
        return (int)Math.min(Integer.MAX_VALUE, (long)BranchPoints.очки(ветка) + куплено);
    }

    public static void заработать(String ветка, int сколько) {
        if (сколько <= 0 || !BranchPoints.своя(ветка) || SkillPurchaseRules.complete(ветка)) {
            return;
        }
        WorldSkills п = WorldSkills.get();
        switch (ветка) {
            case "garden" -> п.очкиСада = (int)Math.min(Integer.MAX_VALUE, (long)Math.max(0, п.очкиСада) + сколько);
            case "herd" -> п.очкиСтада = (int)Math.min(Integer.MAX_VALUE, (long)Math.max(0, п.очкиСтада) + сколько);
            case "friend" -> п.очкиДружбы = (int)Math.min(Integer.MAX_VALUE, (long)Math.max(0, п.очкиДружбы) + сколько);
            case "build" -> п.очкиСтройки = (int)Math.min(Integer.MAX_VALUE, (long)Math.max(0, п.очкиСтройки) + сколько);
            default -> {
                return;
            }
        }
        п.изменено();
    }

    /**
     * Начисляет очко и, если рядом есть игрок, один раз в минуту говорит об
     * этом вслух. Раньше зелёное сообщение и звук были только у ветки
     * «Боря», поэтому очки сада/стада/дружбы/стройки появлялись молча.
     */
    public static void заработать(BoryaEntity who, String ветка, int сколько) {
        if (who == null) {
            BranchPoints.заработать(ветка, сколько);
            return;
        }
        if (!(who.getWorld() instanceof ServerWorld) || !who.isAlive()) return;
        WorldSkills.под(who.хозяин());
        try {
            int before = BranchPoints.очки(ветка);
            BranchPoints.заработать(ветка, сколько);
            if (BranchPoints.очки(ветка) > before) BranchPoints.оповестить(who, ветка);
        } finally {
            WorldSkills.назад();
        }
    }

    /** Five successful garden actions or two herd actions earn one point, across sessions and saves. */
    public static void completedFarmAction(BoryaEntity who, String branch) {
        if (who == null || !who.isAlive() || !(who.getWorld() instanceof ServerWorld)) return;
        WorldSkills.под(who.хозяин());
        try {
            WorldSkills profile = WorldSkills.get();
            if (SkillPurchaseRules.complete(branch)) return;
            boolean award;
            synchronized (profile) {
                switch (branch) {
                    case "garden" -> {
                        int progress = profile.gardenActionRemainder + 1;
                        award = progress >= GARDEN_ACTIONS_PER_POINT;
                        profile.gardenActionRemainder = award ? 0 : progress;
                    }
                    case "herd" -> {
                        award = profile.herdActionRemainder == 1;
                        profile.herdActionRemainder = award ? 0 : 1;
                    }
                    default -> { return; }
                }
                profile.изменено();
            }
            if (award) заработать(who, branch, 1);
        } finally { WorldSkills.назад(); }
    }

    private static void оповестить(BoryaEntity who, String ветка) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        long сейчас = мир.getTime();
        Map<String, Long> history = ОПОВЕЩЕНО.computeIfAbsent(who, ignored -> new HashMap<>());
        Long было = history.get(ветка);
        if (было != null && сейчас >= было && сейчас - было < ОПОВЕЩАТЬ_НЕ_ЧАЩЕ) {
            return;
        }
        if (мир.getPlayers().stream().noneMatch(игрок -> игрок.isAlive() && !игрок.isSpectator() && who.мой(игрок) && игрок.squaredDistanceTo(who) <= 1024.0)) {
            return;
        }
        history.put(ветка, сейчас);
        String имя = BranchPoints.название(ветка);
        мир.spawnParticles((ParticleEffect)ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.0, who.getZ(), 24, 0.5, 0.8, 0.5, 0.05);
        McFriend.LOGGER.info("Боря: новое очко ветки «{}», неистрачено {}", имя, BranchPoints.очки(ветка));
        for (PlayerEntity игрок : мир.getPlayers()) {
            if (!игрок.isAlive() || игрок.isSpectator() || !who.мой(игрок) || игрок.squaredDistanceTo(who) > 1024.0) {
                continue;
            }
            notifyPoint(игрок, ветка, 1);
        }
    }

    public static boolean доступен(String ветка, String id) {
        return BranchPoints.своя(ветка) && !OpenSkills.открыт(ветка, id)
                && (!"build".equals(ветка) || net.donila.friend.build.BuildSkills.unlocked() && !"oak_log".equals(id));
    }

    /**
     * Узел доступен, если не куплен и (когда указан) предыдущий узел ветки уже
     * куплен. Раньше можно было купить пятый узел первым, а эффекты четвёртого
     * и пятого узлов при этом всё равно применялись.
     */
    public static boolean доступен(String ветка, String id, String предыдущий) {
        return BranchPoints.доступен(ветка, id)
            && (предыдущий == null || OpenSkills.открыт(ветка, предыдущий));
    }

    public static synchronized boolean взять(String ветка, String id) {
        return BranchPoints.взять(ветка, id, null);
    }

    public static synchronized boolean взять(String ветка, String id, String предыдущий) {
        if (!BranchPoints.доступен(ветка, id, предыдущий) || BranchPoints.очки(ветка) <= 0) {
            return false;
        }
        WorldSkills п = WorldSkills.get();
        switch (ветка) {
            case "garden" -> --п.очкиСада;
            case "herd" -> --п.очкиСтада;
            case "friend" -> --п.очкиДружбы;
            case "build" -> --п.очкиСтройки;
            default -> {
                return false;
            }
        }
        OpenSkills.открыть(ветка, id);
        // Покупка узла повышает этап ветки (всего три этапа).
        SkillTiers.повысить(ветка);
        п.изменено();
        McFriend.LOGGER.info("Боря: прокачка {}.{} взята за очко этой ветки", ветка, id);
        return true;
    }
}
