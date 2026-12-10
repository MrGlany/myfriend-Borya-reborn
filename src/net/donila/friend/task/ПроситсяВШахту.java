/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Ashore;
import net.donila.friend.task.Boom;
import net.donila.friend.task.Faint;
import net.donila.friend.task.Fallen;
import net.donila.friend.task.Fear;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Замурован;
import net.donila.friend.task.Тушится;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

public final class ПроситсяВШахту
implements Task {
    static final int RANK = 10;
    static final double ПОДОШЁЛ = 4.0;
    static final double ПОДОЙТИ = 5.0;
    static final double УШЁЛ = 24.0;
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
    private int заСпинуВ = -1073741824;

    @Override
    public String name() {
        return "просится с тобой в шахту";
    }

    @Override
    public int rank() {
        return 10;
    }

    @Override
    public String doing() {
        return this.делает;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.getWorld() instanceof ServerWorld && ближний(who) != null && who.шахта().просится() && !who.isSleeping() && !who.вОбмороке() && !who.погиб();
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
        this.ты = ПроситсяВШахту.ближний(who);
        this.trip = -1;
        this.куда = null;
        this.послалВ = 0;
        this.ближе = Double.MAX_VALUE;
        this.ближеВ = who.age;
        this.сказатьДо = -1;
        this.заСпинуВ = -1073741824;
        this.делает = who.шахта().ждётОтвета() ? "ждёт ответа" : "идёт к тебе";
        McFriend.LOGGER.info("Боря: ты в шахте без кнопки — {}", (who.шахта().ждётОтвета() ? "жду ответа: «Пошли» или «Нет»" : "иду к тебе, попрошусь с тобой"));
    }

    @Override
    public void tick(BoryaEntity who) {
        boolean недойти;
        if (!validRecipient(who)) return;
        double до = who.distanceTo((Entity)this.ты);
        if (who.шахта().ждётОтвета()) {
            this.делает = "ждёт ответа";
            if (до > 24.0) {
                who.шахта().неОтветил(who, "не ответил и ушёл дальше 24 блоков");
                return;
            }
            if (who.шахта().ждётДолго(who.getWorld().getTime())) {
                who.шахта().промолчал(who);
                return;
            }
            Gaze.at((MobEntity)who, this.ты.getEyePos());
            this.стоять(who);
            return;
        }
        if (до > 40.0) {
            who.шахта().неОтветил(who, "ты ушёл, пока я шёл к тебе");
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
            if ((сказал = Remark.сказать(who, Lines.ШАХТА_ПРОСИТСЯ, this)) || who.age >= this.сказатьДо) {
                who.шахта().попросился();
                McFriend.LOGGER.info("Боря: {} — прошусь с тобой в шахту{}, жду ответа колесом", (недойти && до > 4.0 ? "не дойти до тебя, прошу отсюда" : "подошёл"), (сказал ? "" : " (фразу сказать не вышло)"));
            }
            return;
        }
        if (who.age - this.заСпинуВ >= 20) {
            this.заСпинуВ = who.age;
            if (Teleport.заСпину(who, this.ты, 4.0)) {
                this.стоять(who);
                this.ближе = who.distanceTo((Entity)this.ты);
                this.ближеВ = who.age;
                return;
            }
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
        return !who.шахта().просится() || !validRecipient(who);
    }

    @Override
    public void end(BoryaEntity who) {
        this.стоять(who);
        Gaze.отпустить(who, this.ты);
        if (!validRecipient(who)) {
            who.bubble().оборвать(this);
            if (revision == who.interactionRevision() && who.шахта().просится()) who.шахта().неОтветил(who, "тебя нет");
            this.ты = null;
            return;
        }
        Task кто = who.tasks().вытесняет();
        if (who.шахта().просится() && (кто instanceof Foe || кто instanceof Fight || кто instanceof Fear || кто instanceof Boom || кто instanceof Faint || кто instanceof Fallen || кто instanceof Тушится || кто instanceof Ashore || кто instanceof Замурован)) {
            who.шахта().проситьСнова();
            McFriend.LOGGER.info("Боря: просился с тобой — перебили ({}), потом попрошусь снова", кто.name());
        }
        this.ты = null;
    }
}

