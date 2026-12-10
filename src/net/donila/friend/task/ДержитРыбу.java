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
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Task;
import net.donila.friend.task.Посылка;
import net.donila.friend.task.Рыба;
import net.donila.friend.task.Цветы;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class ДержитРыбу
implements Task {
    static final int RANK = 11;
    static final int СМОТРЕТЬ = 60;
    static final int ГЛЯДЕТЬ = 40;
    static final int ДОВЕРНУТЬСЯ = 12;
    static final int ДОЛЬШЕ = 200;
    static final int ТЫ_КАЖДЫЕ = 10;
    static final int НЕ_ВОЗВРАЩАТЬСЯ = 40;
    static final float ПРИЩУР_СЕКУНД = 12.0f;
    private static final float ВЫПАДЕТ = 0.085f;
    private Шаг шаг = Шаг.СМОТРИТ;
    private ItemEntity рыба;
    private PlayerEntity ты;
    private Vec3d рука;
    private Vec3d тыБыл;
    private int с;
    private final Посылка посылка = new Посылка();
    private int взялВ;
    private int смотритС;
    private int глядитС;
    private int неИдтиДо;
    private boolean кончил;
    private long revision;

    @Override
    public String name() {
        return "рыба";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return switch (this.шаг.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "идёт к рыбе";
            case 1 -> "смотрит на рыбу";
            case 2 -> "держит рыбу, глядит на тебя";
            case 3 -> "«я в деле»";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        long сейчас = who.getWorld().getTime();
        if (who.рыба().естьПодарок(who)) {
            return Цветы.свободен(who) && !who.bubble().говорит();
        }
        return who.age >= this.неИдтиДо && who.рыба().ждёт(сейчас) && Follow.стоитСТобой(who) && ДержитРыбу.лежит(who) != null;
    }

    private static ItemEntity лежит(BoryaEntity who) {
        ItemEntity e = who.брошеноМне(Рыба::рыба);
        return GiftReaction.ownerDrop(who, e) && Рыба.рыба(e.getStack()) && !who.цветокМусор(e) && Pickup.лежит(e) && !Pickup.достаёт(who, e) && (double)e.distanceTo((Entity)who) <= 8.0 ? e : null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.с = who.age;
        revision = who.giftReactionRevision();
        this.шаг = Шаг.ИДЁТ;
        this.рыба = null;
        this.посылка.сброс();
        this.кончил = false;
        this.ты = null;
        this.рука = null;
        this.тыБыл = null;
        if (who.рыба().естьПодарок(who)) {
            this.смотреть(who);
            return;
        }
        this.шаг = Шаг.ИДЁТ;
        this.рыба = ДержитРыбу.лежит(who);
        this.посылка.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (done(who)) return;
        switch (this.шаг.ordinal()) {
            case 0: {
                this.идёт(who);
                break;
            }
            case 1: {
                this.смотрит(who);
                break;
            }
            case 2: {
                this.глядит(who);
                break;
            }
            case 3: {
                if (this.ты == null) break;
                Gaze.глазами(who, (Entity)this.ты);
            }
        }
    }

    private void идёт(BoryaEntity who) {
        if (who.рыба().естьПодарок(who)) {
            this.смотреть(who);
            return;
        }
        if (!GiftReaction.ownerDrop(who, this.рыба)) {
            return;
        }
        if (this.тыПошёл(who)) {
            this.неИдтиДо = who.age + 40;
            this.кончил = true;
            return;
        }
        Gaze.глазами(who, (Entity)this.рыба);
        if (Pickup.достаёт(who, this.рыба)) {
            if (посылка.идёт(who)) who.stop();
            return;
        }
        this.посылка.к(who, this.рыба.getBlockPos(), this.рыба.getPos(), 1.5);
    }

    private boolean тыПошёл(BoryaEntity who) {
        PlayerEntity бросил;
        block3: {
            block2: {
                Entity entity = this.рыба.getOwner();
                if (!(entity instanceof PlayerEntity)) break block2;
                бросил = (PlayerEntity)entity;
                if ((who.age - this.с) % 10 == 0) break block3;
            }
            return false;
        }
        Vec3d где = бросил.getPos();
        boolean пошёл = this.тыБыл != null && где.distanceTo(this.тыБыл) > 0.5;
        this.тыБыл = где;
        return пошёл;
    }

    private void смотреть(BoryaEntity who) {
        if (посылка.идёт(who)) who.stop();
        посылка.сброс();
        Рыба.Подарок подарок = who.рыба().подарок();
        if (подарок == null || !who.рыба().естьПодарок(who)) {
            кончил = true;
            return;
        }
        this.шаг = Шаг.СМОТРИТ;
        this.ты = подарок.от();
        this.взялВ = who.age;
        this.смотритС = -1;
        who.showOffhand(this, подарок.что());
        who.рыба().забыть();
        this.рука = ДержитРыбу.гдеРука(who);
        who.eyes().смотреть(this.рука, false);
        who.eyes().выходка(3, 12.0f);
        McFriend.LOGGER.info("Боря: держу рыбу, смотрю на неё");
    }

    private static Vec3d гдеРука(BoryaEntity who) {
        float угол = who.bodyYaw * ((float)Math.PI / 180);
        double вперёд = 0.55;
        double влево = 0.3;
        return new Vec3d(who.getX() - (double)MathHelper.sin((float)угол) * вперёд + (double)MathHelper.cos((float)угол) * влево, who.getY() + (double)who.getHeight() * 0.58, who.getZ() + (double)MathHelper.cos((float)угол) * вперёд + (double)MathHelper.sin((float)угол) * влево);
    }

    private void смотрит(BoryaEntity who) {
        if (this.смотритС < 0) {
            if (!who.eyes().наЦели() && who.age - this.взялВ < 12) {
                return;
            }
            this.смотритС = who.age;
        }
        if (who.age - this.смотритС < 60) {
            return;
        }
        Gaze.отпустить(who, this.рука);
        if (!GiftReaction.active(who, revision, ты, true)) {
            this.кончил = true;
            return;
        }
        this.шаг = Шаг.ГЛЯДИТ;
        this.глядитС = who.age;
        who.eyes().смотреть((Entity)this.ты);
    }

    private void глядит(BoryaEntity who) {
        if (!GiftReaction.active(who, revision, ты, true)) {
            this.кончил = true;
            return;
        }
        Gaze.глазами(who, (Entity)this.ты);
        if (who.age - this.глядитС >= 40) {
            this.сказать(who);
        }
    }

    private void сказать(BoryaEntity who) {
        if (!Remark.сказать(who, Lines.РЫБА_В_ДЕЛЕ, this)) {
            McFriend.LOGGER.info("Боря: рыба, «я в деле» сказать не вышло");
            this.кончил = true;
            return;
        }
        McFriend.LOGGER.info("Боря: рыба — «я в деле»");
        this.шаг = Шаг.ГОВОРИТ;
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.кончил || revision != who.giftReactionRevision()
                || this.шаг != Шаг.ИДЁТ && !GiftReaction.active(who, revision, ты, true)) return true;
        return switch (this.шаг.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> {
                if (!(who.рыба().естьПодарок(who) || GiftReaction.ownerDrop(who, this.рыба) && who.age - this.с <= 200 && !((double)this.рыба.distanceTo((Entity)who) > 12.0))) {
                    yield true;
                }
                yield false;
            }
            case 1, 2 -> false;
            case 3 -> !who.bubble().моя(this);
        };
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.шаг == Шаг.ИДЁТ) {
            if (посылка.идёт(who)) who.stop();
            посылка.сброс();
            Gaze.отпустить(who, this.рыба);
        }
        // The displayed gift was consumed from the reaction queue in смотреть.
        // Never clear a newer queued gift on completion of this task.
        if (!GiftReaction.active(who, revision, ты, true)) who.bubble().оборвать(this);
        if (this.шаг != Шаг.ИДЁТ) {
            who.eyes().погасить(3);
        }
        who.clearOffhand(this);
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.рыба = null;
        this.ты = null;
        this.рука = null;
    }

    public static void убратьИзРуки(BoryaEntity who) {
        ItemStack в = who.getOffHandStack();
        if (!в.isEmpty() && Рыба.рыба(в)) {
            who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085f);
        }
    }

    private static enum Шаг {
        ИДЁТ,
        СМОТРИТ,
        ГЛЯДИТ,
        ГОВОРИТ;

    }
}

