/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Task;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.УВхода;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public final class ПроситКусочек
implements Task {
    static final int RANK = 11;
    static final double РЯДОМ = 8.0;
    static final double ПОДОЙТИ = 2.5;
    static final int ПОСЛЕ = 30;
    private PlayerEntity ты;
    private int неЕшьС = -1;
    private int trip = -1;
    private long revision;
    private BlockPos куда;
    private int послалВ;

    @Override
    public String name() {
        return "просит кусочек";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.trip >= 0 ? "подходит к тебе" : "смотрит, как ты ешь";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        ServerWorld мир;
        block6: {
            block5: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block5;
                мир = (ServerWorld)world;
                if (!who.isSleeping() && !who.вОбмороке() && !who.погиб() && !who.злится()) break block6;
            }
            return false;
        }
        if (who.голод().ждётОтвета() || who.голод().кусочекДали() != null) {
            return false;
        }
        Task сейчас = who.tasks().current();
        if (!(сейчас == null || сейчас instanceof NothingToDo || сейчас instanceof HomeIdle || сейчас instanceof УВхода || сейчас instanceof Follow)) {
            return false;
        }
        return Поесть.просилБыКусочек(who, Поесть.сытость(who)) && ПроситКусочек.кто(who, мир) != null;
    }

    static PlayerEntity кто(BoryaEntity who, ServerWorld мир) {
        PlayerEntity ты = who.getWorld() == мир ? Threat.companionPlayer(who, 8.0) : null;
        if (ты == null || ты.isSpectator() || !ты.isAlive() || !Поесть.тыЕшь(ты) || !who.canSee((Entity)ты)) {
            return null;
        }
        return ты;
    }

    @Override
    public void begin(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        revision = who.interactionRevision();
        this.ты = ПроситКусочек.кто(who, мир);
        this.неЕшьС = -1;
        this.trip = -1;
        this.куда = null;
        this.послалВ = who.age - 10;
        if (this.ты == null) {
            return;
        }
        long сейчас = мир.getTime();
        if (who.голод().можноКусочек(сейчас) && Remark.сказать(who, Lines.ЕДА_ТЫ_ЕШЬ, this)) {
            who.голод().кусочек(this.ты.getUuid(), сейчас);
        }
        McFriend.LOGGER.info("Боря: ты ешь, а я голоден и своей еды нет — подхожу, смотрю, прошу кусочек");
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        if (!validRecipient(who) || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        Gaze.глазами(who, (Entity)this.ты);
        if (Поесть.тыЕшь(this.ты)) {
            this.неЕшьС = -1;
        } else if (this.неЕшьС < 0) {
            this.неЕшьС = who.age;
        }
        boolean подКрышей = who.погода().вУкрытии() && мир.hasRain(this.ты.getBlockPos().up());
        double до = who.distanceTo((Entity)this.ты);
        if (до > 3.0 && !подКрышей) {
            BlockPos где = this.ты.getBlockPos();
            boolean walking = this.trip >= 0 && who.trip() == this.trip && who.цельХода() != null;
            if (!walking && who.age - this.послалВ >= 10 || walking && who.age - this.послалВ >= 10
                    && (this.куда == null || где.getSquaredDistance((Vec3i)this.куда) > 2.25)) {
                this.trip = who.WalkTo(где) ? who.trip() : -1;
                this.куда = где;
                this.послалВ = who.age;
            }
        } else if (this.trip >= 0 && who.trip() == this.trip && (до <= 2.5 || подКрышей)) {
            who.stop();
            this.trip = -1;
            this.куда = null;
        }
    }

    private boolean validRecipient(BoryaEntity who) {
        return revision == who.interactionRevision() && Threat.validCompanionRecipient(who, ты, 16.0);
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (!validRecipient(who)) {
            return true;
        }
        if (who.голод().кусочекДали() != null || who.голод().ждётОтвета()) {
            return true;
        }
        if ((double)who.distanceTo((Entity)this.ты) > 16.0 || !Поесть.просилБыКусочек(who, Поесть.сытость(who))) {
            return true;
        }
        return this.неЕшьС >= 0 && who.age - this.неЕшьС > 30;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) who.stop();
        this.trip = -1;
        if (!validRecipient(who)) who.bubble().оборвать(this);
        Gaze.отпустить(who, this.ты);
        this.ты = null;
        this.куда = null;
    }
}

