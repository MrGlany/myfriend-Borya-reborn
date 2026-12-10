package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Повадки при высокой скуке: ходит кругами, задумывается (и перестаёт
 * замечать блоки) или спотыкается. Скука падает после каждого «развлечения».
 */
public final class Скука extends NothingToDo {
    static final int RANK = 1;
    private static final int КРУГИ = 0;
    private static final int ЗАДУМАЛСЯ = 1;
    private static final int СПОТКНУЛСЯ = 2;
    private int шаг;
    private int конец;
    private int повтор;
    private BlockPos кругЦентр;
    private ServerWorld reactionWorld;
    private PlayerEntity recipient;
    private long revision;
    private int trip = -1;
    private int nextMove;
    private boolean thoughtFlags;
    private boolean сказал;

    @Override
    public String name() {
        return switch (this.шаг) {
            case ЗАДУМАЛСЯ -> "задумался";
            case СПОТКНУЛСЯ -> "споткнулся";
            default -> "ходит кругами";
        };
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.скука() < 60.0f || who.isSleeping() || who.вОбмороке() || who.ordered() || who.fleeing()) {
            return false;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        PlayerEntity ты = Threat.companionPlayer(who, 14.0);
        return ты != null && !ты.isSpectator() && who.tasks().безДела();
    }

    @Override
    public void begin(BoryaEntity who) {
        reactionWorld = who.getWorld() instanceof ServerWorld world ? world : null;
        recipient = Threat.companionPlayer(who, 14.0);
        revision = who.interactionRevision();
        trip = -1;
        thoughtFlags = false;
        nextMove = who.age;
        this.шаг = who.getRandom().nextInt(3);
        this.конец = who.age + 240;
        this.повтор = 0;
        this.сказал = false;
        this.кругЦентр = who.getBlockPos().toImmutable();
        if (!valid(who)) return;
        if (this.шаг == КРУГИ) {
            this.идтиПоКругу(who);
        } else if (this.шаг == ЗАДУМАЛСЯ) {
            if (who.цельХода() != null) return;
            thoughtFlags = true;
            who.задуматься(180);
            // Задумавшись, Боря не копает и не строит — «не замечает» блоков.
            who.пешком(true);
            who.безЛопаты(true);
            who.строить(false);
            who.eyes().глядетьГоловой(who.getEyePos().add(0.0, -6.0, 0.0), 180);
        } else {
            Vec3d вверх = who.getEyePos().add(0.0, 3.0, 0.0);
            who.eyes().вздрогнуть(вверх, 20);
            who.setVelocity(who.getVelocity().multiply(0.25));
            who.скукуСбросить(35.0f);
            this.конец = who.age + 60;
        }
    }

    static BlockPos circleTarget(BlockPos center, int step) {
        double angle = step * 0.9;
        return center.add((int)Math.round(Math.cos(angle) * 3.0), 0,
                (int)Math.round(Math.sin(angle) * 3.0));
    }

    private boolean valid(BoryaEntity who) {
        return reactionWorld != null && who.getWorld() == reactionWorld
                && who.interactionRevision() == revision && who.isAlive()
                && !who.ordered() && !who.fleeing() && !who.выбирается()
                && !who.isSleeping() && !who.вОбмороке()
                && Threat.validCompanionRecipient(who, recipient, 14.0);
    }

    private void идтиПоКругу(BoryaEntity who) {
        if (who.age - nextMove < 0 || who.цельХода() != null) return;
        nextMove = who.age + 30;
        BlockPos target = circleTarget(кругЦентр, повтор++);
        BlockPos feet = LocalWander.feet(reactionWorld, who, target);
        if (feet != null && who.WalkTo(feet)) trip = who.trip();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (!valid(who)) return;
        if (!this.сказал && who.age % 20 == 0) {
            this.сказал = Remark.сказать(who, Lines.СКУКА, this);
        }
        if (this.шаг == КРУГИ) {
            this.идтиПоКругу(who);
        } else if (thoughtFlags && who.age % 60 == 0) {
            who.eyes().глядетьГоловой(who.getEyePos().add(0.0, -6.0, 0.0), 120);
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !valid(who) || who.age - this.конец >= 0 || who.скука() < 25.0f;
    }

    @Override
    public void end(BoryaEntity who) {
        boolean sameContext = reactionWorld == who.getWorld() && revision == who.interactionRevision();
        if (trip >= 0 && who.trip() == trip && who.цельХода() != null) who.stop();
        if (thoughtFlags) {
            who.пешком(false);
            who.безЛопаты(false);
            who.строить(true);
        }
        if (sameContext) {
            who.eyes().отпустить();
            who.скукуСбросить(this.шаг == ЗАДУМАЛСЯ ? 15.0f : 30.0f);
        }
        trip = -1;
        thoughtFlags = false;
        reactionWorld = null;
        recipient = null;
        McFriend.LOGGER.info("Боря: скука — {} (уровень {})", this.name(), who.скука());
    }
}
