package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.perception.Weather;
import net.donila.friend.skills.BranchPoints;
import net.donila.friend.skills.BranchPerks;
import net.donila.friend.skills.SkillTiers;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Task;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

/** Боря помогает разводить животных: подкармливает пару из своего мешка. */
public final class Животноводство implements Task {
    static final int RANK = 2;
    private static final long FAILED_RETRY = 200L;

    static boolean yieldsTo(Task running) {
        return running instanceof Разгрузка || running instanceof Блоки blocks && blocks.chestTrip();
    }
    private long следующая;
    private ServerWorld workWorld;
    private int начал;
    private int сделано;
    private boolean исчерпал;
    private final FarmApproach approach = new FarmApproach();
    private AnimalPairFeeding.Pair pair;

    @Override
    public String name() {
        return "помогает разводить зверей";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld) || who.isSleeping() || who.вОбмороке() || Weather.rainInArea(who)) {
            return false;
        }
        if (workWorld != world) {
            workWorld = (ServerWorld)world;
            следующая = world.getTime();
        }
        if (who.isTouchingWater() || yieldsTo(who.tasks().current()) || world.getTime() < this.следующая) {
            return false;
        }
        PlayerEntity ты = who.свойРядом(дальность());
        if (ты == null || ты.isSpectator()) {
            return false;
        }
        List<AnimalEntity> звери = this.рядом((ServerWorld)world, ты);
        if (AnimalPairFeeding.find(who, звери) != null) return true;
        this.следующая = world.getTime() + 40L;
        return false;
    }

    private static int уровень() {
        return Math.max(1, SkillTiers.ступень("herd"));
    }

    private static double дальность() {
        return 8.0 + (double)уровень() * 2.0;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.начал = who.age;
        this.сделано = 0;
        this.исчерпал = false;
        pair = null;
        approach.begin(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (Weather.rainInArea(who)) return;
        if (who.isTouchingWater()) { исчерпал = true; approach.stop(who); return; }
        if (!(who.getWorld() instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)who.getWorld();
        if (workWorld != мир) {
            исчерпал = true;
            return;
        }
        if (мир.getTime() < this.следующая) return;
        PlayerEntity ты = who.свойРядом(дальность());
        if (ты == null || ты.isSpectator()) {
            this.исчерпал = true;
            return;
        }
        if (pair == null) {
            pair = AnimalPairFeeding.find(who, рядом(мир, ты));
            if (pair == null) {
                исчерпал = true;
                следующая = мир.getTime() + 40L;
                return;
            }
            approach.begin(who);
        }
        if (!AnimalPairFeeding.valid(who, pair) || approach.expired(who)) {
            исчерпал = true;
            следующая = мир.getTime() + FAILED_RETRY;
            approach.stop(who);
            return;
        }
        if (!approach.ready(who, мир, AnimalPairFeeding.point(pair.first()), null,
                AnimalPairFeeding.point(pair.second()), null)) return;
        if (!AnimalPairFeeding.feed(who, pair, ты)) {
            исчерпал = true;
            следующая = мир.getTime() + FAILED_RETRY;
            approach.stop(who);
            return;
        }
        who.swingHand(net.minecraft.util.Hand.MAIN_HAND);
        ++сделано;
        BranchPoints.completedFarmAction(who, "herd");
        McFriend.LOGGER.info("Боря: звери — подкормил пару {} в {}", pair.first().getType().getUntranslatedName(), who.getBlockPos().toShortString());
        pair = null;
        approach.stop(who);
        Remark.сказать(who, Lines.ЖИВОТНОВОДСТВО, this);
        long пауза = Math.max(50L, 200L - (long)уровень() * 30L);
        int этап = Math.max(1, SkillTiers.ступень("herd"));
        пауза = (long)((double)пауза * (1.0 - 0.2 * (этап - 1)));
        if (BranchPerks.есть("herd", "enchanted_golden_apple")) {
            пауза = (long)((double)пауза * 0.8);
        }
        this.следующая = мир.getTime() + пауза;
    }

    private List<AnimalEntity> рядом(ServerWorld мир, PlayerEntity ты) {
        return new ArrayList<AnimalEntity>(мир.getEntitiesByClass(AnimalEntity.class, new Box(ты.getBlockPos()).expand(дальность()), AnimalPairFeeding::eligible));
    }

    @Override
    public void end(BoryaEntity who) {
        // A failed/interrupted approach must not immediately take over the next task.
        if (who.getWorld() == workWorld && сделано == 0) {
            следующая = Math.max(следующая, workWorld.getTime() + FAILED_RETRY);
        }
        approach.stop(who);
        pair = null;
    }

    @Override
    public String doing() {
        return pair == null ? "ищет животных" : "подходит к животным";
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.isAlive() || who.isSleeping() || who.вОбмороке() || Weather.rainInArea(who) || this.исчерпал
                || this.сделано >= Math.max(1 + уровень() / 2, 1 + Math.max(0, уровень() - 2)
                    + (BranchPerks.есть("herd", "golden_carrot") ? 1 : 0))
                || who.age - this.начал > 1200;
    }
}
