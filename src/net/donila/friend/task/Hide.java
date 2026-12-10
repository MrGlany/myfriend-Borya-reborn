/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.diary.Diary;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.task.Shelter;
import net.donila.friend.task.Task;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public final class Hide
implements Task {
    static final int RANK = 2;
    private static final int RAIN_RANK = 14;
    static final double РЯДОМ = 2.0;
    static final int ДОШАГНУТЬ = 2;
    static final double ОТ_МЕСТА = 4.0;
    static final int ИДТИ = 1200;
    public static final String СПРЯТАЛСЯ = "спрятался от дождя";
    private Shelter.Место место;
    private int trip = -1;
    private World sessionWorld;
    private long revision;
    private int шёл;
    private boolean кончил;
    private int дошагивал;
    static final double СТОБОЙ_УКРЫТИЕ = 24.0;
    static final int СУХО_ВОКРУГ = 4;

    @Override
    public String name() {
        return "укрыться";
    }

    @Override
    public int rank() {
        return 2;
    }

    @Override
    public int rank(BoryaEntity who) {
        // Ordinary outdoor work must yield to shelter, but emergencies, combat,
        // urgent sleep and critical hunger still use their original priorities.
        return Weather.rainInArea(who) && Поесть.сытость(who) >= 2.0 ? RAIN_RANK : RANK;
    }

    @Override
    public String doing() {
        return this.место == null ? "" : "идёт в укрытие: " + this.место.словами();
    }

    public static boolean сТобойПрячется(BoryaEntity who) {
        if (!(who.switched("ходить за мной") && who.погода().снаружиДождь() && who.тыОстановился())) {
            return false;
        }
        PlayerEntity ты = Threat.companionPlayer(who, 64.0);
        if (ты == null && who.хозяин() != null) return false;
        if (ты != null && Hide.сухоУТебя(who, ты)) {
            return false;
        }
        if (who.погода().вУкрытии()) {
            return ты == null || Math.hypot(who.getX() - ты.getX(), who.getZ() - ты.getZ()) <= 24.0;
        }
        Shelter.Место м = who.укрытие().место();
        return м != null && ты != null && м.вид() != Shelter.Вид.ТУТ && Math.hypot((double)м.где().getX() + 0.5 - ты.getX(), (double)м.где().getZ() + 0.5 - ты.getZ()) <= 24.0;
    }

    static boolean сухоУТебя(BoryaEntity who, PlayerEntity ты) {
        World мир = who.getWorld();
        BlockPos тут = ты.getBlockPos().up();
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
                if (dx * dx + dz * dz > 16 || !мир.hasRain(тут.add(dx, 0, dz))) continue;
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Weather погода = who.погода();
        if (!погода.снаружиДождь() || who.ordered()) {
            return false;
        }
        if (who.вПутиДомой()) {
            return false;
        }
        if (who.switched("ходить за мной") && !Hide.сТобойПрячется(who)) {
            return false;
        }
        Shelter.Место м = who.укрытие().место();
        if (м == null || м.вид() == Shelter.Вид.ТУТ || Hide.дошёл(who, м.где())) {
            return false;
        }
        boolean дом = м.вид() == Shelter.Вид.ДОМ || м.вид() == Shelter.Вид.ДОМ_У_ПЕЧКИ;
        BlockPos спрятался = who.укрытие().спрятался();
        boolean неТам = спрятался == null || Math.sqrt(спрятался.getSquaredDistance((Vec3i)м.где())) > 1.5;
        return !Hide.сухо(who) || дом && (неТам || Math.sqrt(who.getBlockPos().getSquaredDistance((Vec3i)м.где())) > 4.5);
    }

    @Override
    public void begin(BoryaEntity who) {
        sessionWorld=who.getWorld();
        revision=who.interactionRevision();
        this.место = who.укрытие().место();
        this.шёл = 0;
        this.кончил = false;
        this.trip = -1;
        this.дошагивал = 0;
        if (this.место == null) {
            this.кончил = true;
            return;
        }
        who.удирает(true);
        who.безЛопаты(true);
        if (!who.WalkTo(this.место.где())) {
            this.неДошёл(who, "ноги не взяли цель");
            return;
        }
        this.trip = who.trip();
        McFriend.LOGGER.info("Боря: иду в укрытие — {} ({})", this.место.словами(), this.место.где().toShortString());
    }

    @Override
    public void tick(BoryaEntity who) {
        if (done(who) || this.место == null) {
            return;
        }
        if (!who.getWorld().isRaining()) {
            if (this.идёт(who)) {
                who.stop();
            }
            this.кончил = true;
            McFriend.LOGGER.info("Боря: дождь кончился — в укрытие не бегу");
            return;
        }
        if (Hide.дошёл(who, this.место.где())) {
            if (this.идёт(who)) {
                who.stop();
            }
            if (Hide.сухо(who)) this.дошёлСюда(who);
            else this.неДошёл(who, "укрытие перестало защищать от дождя");
            return;
        }
        if (!this.идёт(who)) {
            if(who.цельХода()!=null){this.кончил=true;return;}
            double даль = Math.sqrt(who.getBlockPos().getSquaredDistance((Vec3i)this.место.где()));
            if (даль <= 2.0 && this.дошагивал < 2 && who.WalkTo(this.место.где())) {
                ++this.дошагивал;
                this.trip = who.trip();
                return;
            }
            if (даль <= 2.0 && Hide.сухо(who)) {
                this.дошёлСюда(who);
                return;
            }
            this.неДошёл(who, String.format(Locale.ROOT, "ноги встали в %.1f бл от места", даль));
            return;
        }
        if (++this.шёл > 1200) {
            who.stop();
            this.неДошёл(who, "за 60 с не дошёл");
        }
    }

    private void дошёлСюда(BoryaEntity who) {
        this.кончил = true;
        who.укрытие().спрятался(this.место.где());
        who.оДожде().спрятался(who, this.место.вид());
        who.diary().write(who.getWorld().getTime(), СПРЯТАЛСЯ, this.место.вид().слово, "", 1, "укрыться", who.погода().сейчас().что().слово);
        McFriend.LOGGER.info("Боря: спрятался от дождя — {}", this.место.вид().слово);
    }

    private void неДошёл(BoryaEntity who, String почему) {
        this.кончил = true;
        McFriend.LOGGER.info("Боря: до укрытия не дошёл — {}", почему);
        who.укрытие().неудача(who, this.место.где());
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }
        who.удирает(false);
        who.безЛопаты(false);
        this.trip = -1;
        this.место = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || sessionWorld!=who.getWorld() || revision!=who.interactionRevision();
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip && who.цельХода()!=null;
    }

    static boolean дошёл(BoryaEntity who, BlockPos где) {
        return who.getBlockPos().equals(где);
    }

    static boolean сухо(BoryaEntity who) {
        ServerWorld мир;
        World world = who.getWorld();
        return world instanceof ServerWorld && Shelter.сухо(мир = (ServerWorld)world, who.getBlockPos());
    }

    static {
        Diary.класс(СПРЯТАЛСЯ, Diary.Класс.ВПЕЧАТЛЕНИЯ);
    }
}

