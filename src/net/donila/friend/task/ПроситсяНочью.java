/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.СамПросится;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

public final class ПроситсяНочью
implements Task {
    static final int RANK = 11;
    static final double ПОДОШЁЛ = 4.0;
    static final double НЕ_ДОГНАТЬ = 40.0;
    static final int НЕ_ДОЙТИ = 200;
    static final int СКАЗАТЬ_ПРОБУЕТ = 40;
    private PlayerEntity ты;
    private long revision;
    private int trip = -1;
    private BlockPos куда;
    private int послалВ;
    private double ближе;
    private int ближеВ;
    private int сказатьДо = -1;
    private String делает = "";

    @Override
    public String name() {
        return "просится тренироваться";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.делает;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!(who.getWorld() instanceof ServerWorld) || who.isSleeping() || who.вОбмороке() || who.погиб()) {
            return false;
        }
        СамПросится сам = who.шахта().сам();
        return ближний(who) != null && (сам.проситсяДраться() || сам.пораДраться(who));
    }

    static PlayerEntity ближний(BoryaEntity who) {
        return Threat.companionPlayer(who, -1.0);
    }

    private boolean validRecipient(BoryaEntity who) {
        return revision == who.interactionRevision() && Threat.validCompanionRecipient(who, ты, -1.0);
    }

    @Override
    public void begin(BoryaEntity who) {
        revision = who.interactionRevision();
        this.ты = ПроситсяНочью.ближний(who);
        this.trip = -1;
        this.куда = null;
        this.послалВ = 0;
        this.ближе = Double.MAX_VALUE;
        this.ближеВ = who.age;
        this.сказатьДо = -1;
        this.делает = "идёт к тебе";
        who.шахта().сам().началНочью();
        McFriend.LOGGER.info("Боря: стемнело, мы наверху, я без дела — иду к тебе проситься тренироваться драться");
    }

    @Override
    public void tick(BoryaEntity who) {
        boolean недойти;
        СамПросится сам = who.шахта().сам();
        if (!validRecipient(who)) return;
        double до = who.distanceTo((Entity)this.ты);
        if (до > 40.0) {
            сам.неПопросилсяНочью(who, "ты ушёл, пока я шёл к тебе");
            return;
        }
        if (до < this.ближе - 1.0) {
            this.ближе = до;
            this.ближеВ = who.age;
        }
        boolean bl = недойти = who.age - this.ближеВ > 200;
        if (до <= 4.0 || недойти || this.сказатьДо >= 0) {
            boolean сказал;
            this.стоять(who);
            Gaze.глазами(who, (Entity)this.ты);
            this.делает = "просится";
            if (this.сказатьДо < 0) {
                this.сказатьДо = who.age + 40;
            }
            if ((сказал = Remark.сказать(who, Lines.БОЙ_ПРОСИТСЯ_НОЧЬЮ, this)) || who.age >= this.сказатьДо) {
                сам.попросилсяНочью(who);
                сам.оповестить(who, this.ты, "fight");
                McFriend.LOGGER.info("Боря: {} — прошусь тренироваться драться{}; ответа не жду, этой ночью сам не ложусь и держусь рядом", (недойти && до > 4.0 ? "не дойти до тебя, говорю отсюда" : "подошёл"), (сказал ? "" : " (фразу сказать не вышло)"));
            }
            return;
        }
        this.делает = "идёт к тебе";
        this.идти(who);
    }

    private void идти(BoryaEntity who) {
        boolean идёт;
        BlockPos где = this.ты.getBlockPos();
        boolean bl = идёт = this.trip >= 0 && who.trip() == this.trip;
        if (!идёт || who.age - this.послалВ >= 20 && (this.куда == null || где.getSquaredDistance((Vec3i)this.куда) > 2.25)) {
            this.trip = who.WalkTo(где) ? who.trip() : -1;
            this.куда = где;
            this.послалВ = who.age;
        }
    }

    private void стоять(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.trip = -1;
        this.куда = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.шахта().сам().проситсяДраться() || !validRecipient(who);
    }

    @Override
    public void end(BoryaEntity who) {
        this.стоять(who);
        Gaze.отпустить(who, this.ты);
        if (!validRecipient(who)) {
            who.bubble().оборвать(this);
            if (revision == who.interactionRevision() && who.шахта().сам().проситсяДраться()) who.шахта().сам().неПопросилсяНочью(who, "тебя нет");
            this.ты = null;
            return;
        }
        if (who.шахта().сам().проситсяДраться() && who.tasks().вытесняет() != null) {
            who.шахта().сам().проситьНочьюСнова();
            McFriend.LOGGER.info("Боря: просился тренироваться — перебили ({}), потом попрошусь снова", who.tasks().вытесняет().name());
        }
        this.ты = null;
    }
}

