/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.Получил;
import net.donila.friend.task.Снаряжение;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Вернуть
implements Task {
    static final int RANK = 11;
    static final int ЖДЁТ = 60;
    private Шаг шаг = Шаг.СМОТРИТ;
    private PlayerEntity ты;
    private Vec3d рука;
    private Снаряжение.Обратно показ;
    private int взялВ;
    private int смотритС;
    private boolean кинул;
    private boolean кончил;
    private long revision;

    static boolean можно(BoryaEntity who) {
        return Получил.можно(who) || who.tasks().current() instanceof Вернуть;
    }

    @Override
    public String name() {
        return "отдаёт обратно";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.шаг == Шаг.СМОТРИТ ? "смотрит, что дали" : (this.кинул ? "отдал" : "говорит, что не умеет");
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Снаряжение.Обратно о = who.снаряжение().обратно();
        if (о == null) {
            return false;
        }
        if (!GiftReaction.donor(who, о.от()) || who.getWorld().getTime() < о.когда()) {
            who.снаряжение().вернутьСейчас(who, о);
            return false;
        }
        if (who.getWorld().getTime() - о.когда() > 60L) {
            who.снаряжение().вернутьПоСтарому(who);
            return false;
        }
        return Вернуть.можно(who) && !who.bubble().говорит();
    }

    @Override
    public void begin(BoryaEntity who) {
        Снаряжение.Обратно о = who.снаряжение().обратно();
        this.шаг = Шаг.СМОТРИТ;
        revision = who.giftReactionRevision();
        this.кончил = о == null || !GiftReaction.donor(who, о.от());
        this.кинул = false;
        this.ты = null;
        this.рука = null;
        this.показ = о;
        if (this.кончил) return;
        who.stop();
        this.ты = о.от();
        this.взялВ = who.age;
        this.смотритС = -1;
        who.showOffhand(this, о.что());
        who.показывать(true);
        this.рука = Вернуть.гдеРука(who);
        who.eyes().смотреть(this.рука, false);
    }

    private static Vec3d гдеРука(BoryaEntity who) {
        float угол = who.bodyYaw * ((float)Math.PI / 180);
        double вперёд = 0.55;
        double влево = 0.3;
        return new Vec3d(who.getX() - (double)MathHelper.sin((float)угол) * вперёд + (double)MathHelper.cos((float)угол) * влево, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos((float)угол) * вперёд + (double)MathHelper.sin((float)угол) * влево);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (done(who)) return;
        if (this.шаг == Шаг.ГОВОРИТ) {
            if (!this.кинул && (who.bubble().чья() == this && Вернуть.кусокСДержи(who) || !who.bubble().моя(this))) {
                this.кинуть(who);
            }
            if (this.кинул && this.ты != null && this.ты.isAlive() && this.ты.getWorld() == who.getWorld()) {
                Gaze.глазами(who, (Entity)this.ты);
            }
            return;
        }
        if (this.смотритС < 0) {
            if (!who.eyes().наЦели() && who.age - this.взялВ < 12) {
                return;
            }
            this.смотритС = who.age;
        }
        if (who.age - this.смотритС >= 10) {
            this.сказать(who);
        }
    }

    private static boolean кусокСДержи(BoryaEntity who) {
        String текст = who.bubble().текст();
        return текст != null && текст.toLowerCase(Locale.ROOT).contains("держи");
    }

    private void сказать(BoryaEntity who) {
        Снаряжение.Обратно о = this.показ;
        if (о == null || who.снаряжение().обратно() != о) {
            this.кончил = true;
            return;
        }
        who.смотретьПокаГоворит(this.рука, this);
        if (!Remark.сказать(who, Снаряжение.неУмею(о.что()), this, о.метки())) {
            this.кинуть(who);
            this.кончил = true;
            return;
        }
        this.шаг = Шаг.ГОВОРИТ;
    }

    private void кинуть(BoryaEntity who) {
        this.кинул = true;
        this.убратьИзРуки(who);
        who.swingHand(Hand.OFF_HAND);
        who.снаряжение().вернутьСейчас(who, this.показ);
    }

    private void убратьИзРуки(BoryaEntity who) {
        who.clearOffhand(this);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || !GiftReaction.active(who, revision, ты, false) || (!this.кинул && who.снаряжение().обратно() != this.показ)
                || this.шаг == Шаг.ГОВОРИТ && this.кинул && !who.bubble().моя(this);
    }

    @Override
    public void end(BoryaEntity who) {
        if (!GiftReaction.active(who, revision, ты, false)) who.bubble().оборвать(this);
        if (!this.кинул && this.показ != null && who.снаряжение().обратно() == this.показ) {
            this.кинуть(who);
        }
        this.убратьИзРуки(who);
        this.показ = null;
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.ты = null;
        this.рука = null;
    }

    private static enum Шаг {
        СМОТРИТ,
        ГОВОРИТ;

    }
}

