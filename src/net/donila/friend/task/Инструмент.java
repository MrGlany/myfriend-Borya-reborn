/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.Инструменты;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Инструмент
implements Task {
    static final int RANK = 11;
    private Шаг шаг = Шаг.СМОТРИТ;
    private PlayerEntity ты;
    private Vec3d рука;
    private int взялВ;
    private int смотритС;
    private boolean кинул;
    private boolean кончил;
    private Инструменты.Выбор выбор;
    private Инструменты.Подарок anchor;
    private long revision;

    @Override
    public String name() {
        return "инструмент";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        if (this.шаг == Шаг.СМОТРИТ) {
            return "смотрит, что дали";
        }
        return this.выбор != null && this.выбор.держи() ? (this.кинул ? "отдал" : "говорит и отдаёт") : "говорит про инструмент";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        Инструменты м = who.снаряжение().инструменты();
        return м.ждётРуку(who) && (м.свободен(who) || who.tasks().current() instanceof Инструмент) && !who.bubble().говорит();
    }

    @Override
    public void begin(BoryaEntity who) {
        Инструменты м = who.снаряжение().инструменты();
        this.шаг = Шаг.СМОТРИТ;
        revision = who.giftReactionRevision();
        anchor = null;
        this.кончил = false;
        this.кинул = false;
        this.выбор = null;
        this.ты = null;
        this.рука = null;
        Инструменты.Выбор пока = м.выбрать(who, Инструменты.Режим.РУКА);
        if (пока == null || пока.вид() == null || пока.вРуке().isEmpty()) {
            м.безРуки(who, Инструменты.Режим.БЕЗ_РУКИ);
            this.кончил = true;
            return;
        }
        who.stop();
        this.ты = пока.от();
        anchor = пока.пачка().get(0);
        this.взялВ = who.age;
        this.смотритС = -1;
        this.вРуку(who, пока.вРуке());
        who.показывать(true);
        this.рука = Инструмент.гдеРука(who);
        who.eyes().смотреть(this.рука, false);
    }

    private void вРуку(BoryaEntity who, ItemStack что) {
        who.showOffhand(this, что);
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
            if (this.выбор.держи() && !this.кинул && (who.bubble().чья() == this && Инструмент.кусокСДержи(who) || !who.bubble().моя(this))) {
                this.кинуть(who);
            }
            if (this.ты != null && (!this.выбор.смотретьНаВещь() || this.кинул)) {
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
        Инструменты м = who.снаряжение().инструменты();
        this.выбор = м.выбрать(who, Инструменты.Режим.РУКА);
        if (this.выбор == null || this.выбор.пачка().get(0) != anchor
                || this.выбор.от() != this.ты) {
            this.выбор = null;
            this.кончил = true;
            return;
        }
        м.принять(who, this.выбор, Инструменты.Режим.РУКА);
        if (this.выбор.вид() == null) {
            this.кинуть(who);
            this.кончил = true;
            return;
        }
        if (!this.выбор.вРуке().isEmpty() && !ItemStack.areItemsAndComponentsEqual(who.shownOffhand(), this.выбор.вРуке())) {
            this.вРуку(who, this.выбор.вРуке());
        }
        who.показывать(true);
        if (this.выбор.смотретьНаВещь()) {
            who.смотретьПокаГоворит(this.рука, this);
        } else if (this.ты != null) {
            who.eyes().смотреть((Entity)this.ты);
        }
        if (!Remark.сказать(who, this.выбор.вид(), this, this.выбор.метки())) {
            this.кинуть(who);
            this.кончил = true;
            return;
        }
        this.шаг = Шаг.ГОВОРИТ;
    }

    private void кинуть(BoryaEntity who) {
        this.кинул = true;
        this.убратьИзРуки(who);
        if (this.выбор != null && !this.выбор.обратно().isEmpty()) {
            who.swingHand(Hand.OFF_HAND);
            who.снаряжение().инструменты().кинуть(who, this.выбор);
        }
    }

    private void убратьИзРуки(BoryaEntity who) {
        who.clearOffhand(this);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || !GiftReaction.active(who, revision, ты, false)
                || (this.шаг == Шаг.СМОТРИТ
                    ? !who.снаряжение().инструменты().startsWith(who, anchor)
                    : !who.bubble().моя(this));
    }

    @Override
    public void end(BoryaEntity who) {
        if (!GiftReaction.active(who, revision, ты, false)) who.bubble().оборвать(this);
        if (!this.кинул && this.выбор != null) {
            this.кинуть(who);
        }
        this.убратьИзРуки(who);
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.ты = null;
        this.рука = null;
        this.выбор = null;
        anchor = null;
    }

    private static enum Шаг {
        СМОТРИТ,
        ГОВОРИТ;

    }
}

