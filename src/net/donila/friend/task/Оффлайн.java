package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.skills.MineProgress;
import net.donila.friend.skills.WorldSkills;
import java.util.UUID;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Пока игрока нет рядом, Боря не стоит столбом: гуляет рядом с домом
 * и тренируется, копя очки навыков. Когда игрок возвращается — задача сбрасывается.
 */
public final class Оффлайн implements Task {
    static final int RANK = 1;
    private BlockPos центр;
    private int начал;
    private boolean сказал;
    private ServerWorld sessionWorld;
    private UUID owner;
    private long revision;
    private int trip = -1;
    private int nextMove;
    private int nextTraining;

    @Override
    public String name() {
        return "занимается собой";
    }

    @Override
    public int rank() {
        return RANK;
    }

    private static boolean игрокРядом(BoryaEntity who) {
        return Threat.companionPlayer(who, 64.0) != null;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.другойМир().netherJourney().pendingCrossing(who)) return false;
        if (who.хозяин() == null || !who.isAlive() || who.isSleeping() || who.вОбмороке() || who.ordered()
                || who.fleeing() || who.выбирается() || who.вПутиДомой() || игрокРядом(who)) {
            return false;
        }
        Task дело = who.tasks().current();
        if (дело instanceof Fight || дело instanceof Foe || дело instanceof Faint || дело instanceof Fallen) {
            return false;
        }
        return who.getWorld() instanceof ServerWorld;
    }

    @Override
    public void begin(BoryaEntity who) {
        sessionWorld = who.getWorld() instanceof ServerWorld world ? world : null;
        owner = who.хозяин();
        revision = who.interactionRevision();
        trip = -1;
        nextMove = who.age;
        nextTraining = who.age + 200;
        this.начал = who.age;
        this.сказал = false;
        this.центр = who.дом().дом() != null
            ? BlockPos.ofFloored(who.дом().дом().x(), who.дом().дом().низ(), who.дом().дом().z())
            : who.getBlockPos();
        // A leisure walk must not request a distant route to an old house.
        if (центр.getSquaredDistance(who.getBlockPos()) > 16.0 * 16.0) центр = who.getBlockPos();
    }

    private boolean valid(BoryaEntity who) {
        return !who.другойМир().netherJourney().pendingCrossing(who)
                && sessionWorld != null && who.getWorld() == sessionWorld && owner != null
                && owner.equals(who.хозяин()) && revision == who.interactionRevision() && who.isAlive()
                && !who.ordered() && !who.fleeing() && !who.выбирается()
                && !who.вПутиДомой() && !who.isSleeping() && !who.вОбмороке() && !игрокРядом(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (done(who)) return;
        if (!this.сказал) {
            this.сказал = Remark.сказать(who, Lines.ОФФЛАЙН, this);
        }
        if (who.age - nextMove >= 0 && who.цельХода() == null) {
            nextMove = who.age + 100;
            for (int attempt = 0; attempt < 4; attempt++) {
                BlockPos candidate = центр.add(who.getRandom().nextInt(17) - 8, 0, who.getRandom().nextInt(17) - 8);
                BlockPos feet = LocalWander.feet(sessionWorld, who, candidate);
                if (feet != null && who.WalkTo(feet)) { trip = who.trip(); break; }
            }
        }
        if (who.age - nextTraining >= 0) {
            nextTraining = who.age + 200;
            WorldSkills.под(owner);
            try {
                FightProgress.добавитьОпыт(1);
                MineProgress.добавитьОпыт(1);
            } finally {
                WorldSkills.назад();
            }
            McFriend.LOGGER.info("Боря: тренируется без тебя — очки навыков копятся");
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !valid(who) || who.age - this.начал >= 1200;
    }

    @Override
    public void end(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip && who.цельХода() != null) who.stop();
        trip = -1;
        sessionWorld = null;
        owner = null;
    }
}
