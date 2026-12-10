/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.Цветы;
import net.donila.friend.task.Ценности;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class ДержитЦенное
implements Task {
    static final int RANK = 11;
    private Шаг шаг = Шаг.СМОТРИТ;
    private Ценности.Подарок подарок;
    private PlayerEntity ты;
    private Vec3d рука;
    private int взялВ;
    private int смотритС;
    private boolean кончил;
    private long revision;

    @Override
    public String name() {
        return "ценное";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return this.шаг == Шаг.СМОТРИТ ? "смотрит, что дали" : "говорит про ценное";
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() instanceof ДержитЦенное) {
            return true;
        }
        return (Цветы.свободен(who) || Follow.самСтоит(who)) && !who.bubble().говорит() && who.ценности().первый(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = Шаг.СМОТРИТ;
        revision = who.giftReactionRevision();
        this.ты = null;
        this.рука = null;
        this.кончил = false;
        this.подарок = who.ценности().первый(who);
        if (this.подарок == null) {
            this.кончил = true;
            return;
        }
        who.stop();
        this.ты = this.подарок.от();
        this.взялВ = who.age;
        this.смотритС = -1;
        who.showOffhand(this, this.подарок.вещь());
        who.показывать(true);
        this.рука = ДержитЦенное.гдеРука(who);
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
            if (this.ты != null) {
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
        if (who.age - this.смотритС < 10) {
            return;
        }
        if (this.ты != null) {
            who.eyes().смотреть((Entity)this.ты);
        }
        Ценности ц = who.ценности();
        if (!Remark.сказать(who, Ценности.вид(this.подарок), this, Ценности.метки(this.подарок), Ценности.метки(this.подарок))) {
            ц.забыть(this.подарок);
            this.кончил = true;
            return;
        }
        ц.сказал(this.подарок, who.getWorld().getTime());
        this.шаг = Шаг.ГОВОРИТ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || !GiftReaction.active(who, revision, ты, false)
                || (this.шаг == Шаг.СМОТРИТ ? !who.ценности().contains(who, подарок) : !who.bubble().моя(this));
    }

    @Override
    public void end(BoryaEntity who) {
        if (!GiftReaction.active(who, revision, ты, false)) who.bubble().оборвать(this);
        who.clearOffhand(this);
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.ты = null;
        this.рука = null;
        this.подарок = null;
    }

    private static enum Шаг {
        СМОТРИТ,
        ГОВОРИТ;

    }
}

