/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Task;
import net.donila.friend.task.Посылка;
import net.donila.friend.task.Цветы;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Цветок
implements Task {
    static final int RANK = 11;
    static final int СМОТРЕТЬ = 10;
    static final int ДОВЕРНУТЬСЯ = 12;
    static final int ДОЛЬШЕ = 200;
    static final int ТЫ_КАЖДЫЕ = 10;
    static final int НЕ_ВОЗВРАЩАТЬСЯ = 40;
    private Шаг шаг = Шаг.СМОТРИТ;
    private ItemEntity цветок;
    private PlayerEntity ты;
    private Vec3d рука;
    private Vec3d тыБыл;
    private int с;
    private final Посылка посылка = new Посылка();
    private int взялВ;
    private int смотритС;
    private int неИдтиДо;
    private boolean кончил;
    private long revision;
    private Цветы.Подарок gift;

    @Override
    public String name() {
        return "цветок";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public String doing() {
        return switch (this.шаг.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "идёт к цветку";
            case 1 -> "смотрит на цветок";
            case 2 -> "говорит про цветок";
        };
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.цветы().ждёт(who)) {
            return Цветы.свободен(who) && !who.bubble().говорит();
        }
        return who.age >= this.неИдтиДо && Follow.стоитСТобой(who) && Цветок.лежит(who) != null;
    }

    private static ItemEntity лежит(BoryaEntity who) {
        ItemEntity e = who.брошеноМне(s -> Цветы.вид(s) != null);
        return GiftReaction.ownerDrop(who, e) && Цветы.вид(e.getStack()) != null && !who.цветокМусор(e) && Pickup.лежит(e) && !Pickup.достаёт(who, e) && (double)e.distanceTo((Entity)who) <= 8.0 ? e : null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.с = who.age;
        revision = who.giftReactionRevision();
        gift = null;
        this.цветок = null;
        this.шаг = Шаг.ИДЁТ;
        this.посылка.сброс();
        this.кончил = false;
        this.ты = null;
        this.рука = null;
        this.тыБыл = null;
        if (who.цветы().ждёт(who)) {
            this.смотреть(who);
            return;
        }
        this.шаг = Шаг.ИДЁТ;
        this.цветок = Цветок.лежит(who);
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
                if (this.ты == null) break;
                Gaze.глазами(who, (Entity)this.ты);
            }
        }
    }

    private void идёт(BoryaEntity who) {
        if (who.цветы().ждёт(who)) {
            this.смотреть(who);
            return;
        }
        if (!GiftReaction.ownerDrop(who, this.цветок)) {
            return;
        }
        if (this.тыПошёл(who)) {
            this.неИдтиДо = who.age + 40;
            this.кончил = true;
            return;
        }
        Gaze.глазами(who, (Entity)this.цветок);
        if (Pickup.достаёт(who, this.цветок)) {
            if (посылка.идёт(who)) who.stop();
            return;
        }
        this.посылка.к(who, this.цветок.getBlockPos(), this.цветок.getPos(), 1.5);
    }

    private boolean тыПошёл(BoryaEntity who) {
        PlayerEntity бросил;
        block3: {
            block2: {
                Entity entity = this.цветок.getOwner();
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
        if (!who.цветы().ждёт(who)) { кончил = true; return; }
        Цветы.Подарок первый = who.цветы().первый();
        gift = первый;
        this.шаг = Шаг.СМОТРИТ;
        this.ты = первый.от();
        this.взялВ = who.age;
        this.смотритС = -1;
        this.вРуку(who, первый.что());
        this.рука = Цветок.гдеРука(who);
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

    private void смотрит(BoryaEntity who) {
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

    private void сказать(BoryaEntity who) {
        Цветы цветы = who.цветы();
        if (!цветы.contains(who, gift) || цветы.первый() != gift) {
            this.кончил = true;
            return;
        }
        Identifier запасное = цветы.первый().вид();
        Цветы.Выбор выбор = цветы.выбрать(who);
        if (выбор == null) {
            this.лицо(who, запасное);
            return;
        }
        this.вРуку(who, выбор.вРуке());
        if (this.ты != null) {
            who.eyes().смотреть((Entity)this.ты);
        }
        if (!Remark.сказать(who, выбор.вид(), this, выбор.есть())) {
            McFriend.LOGGER.info("Боря: цветок, сказать не вышло: {}", выбор.вид().getPath());
            this.лицо(who, запасное);
            return;
        }
        цветы.сказал(who, выбор);
        this.шаг = Шаг.ГОВОРИТ;
    }

    private void лицо(BoryaEntity who, Identifier вид) {
        who.цветы().forgetBatch(gift);
        who.eyes().выходка(Цветы.лицо(вид), 1.5f);
        this.кончил = true;
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.кончил || revision != who.giftReactionRevision()
                || this.шаг != Шаг.ИДЁТ && !GiftReaction.active(who, revision, ты, true)) return true;
        if (this.шаг == Шаг.СМОТРИТ
                && (!who.цветы().contains(who, gift) || who.цветы().первый() != gift)) return true;
        return switch (this.шаг.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> {
                if (!(who.цветы().ждёт(who) || GiftReaction.ownerDrop(who, this.цветок) && who.age - this.с <= 200 && !((double)this.цветок.distanceTo((Entity)who) > 12.0))) {
                    yield true;
                }
                yield false;
            }
            case 1 -> false;
            case 2 -> !who.bubble().моя(this);
        };
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.шаг == Шаг.ИДЁТ) {
            if (посылка.идёт(who)) who.stop();
            Gaze.отпустить(who, this.цветок);
        }
        посылка.сброс();
        if (revision == who.giftReactionRevision() && who.цветы().contains(who, gift))
            who.цветы().forgetBatch(gift);
        if (!GiftReaction.active(who, revision, ты, true)) who.bubble().оборвать(this);
        gift = null;
        who.clearOffhand(this);
        Gaze.отпустить(who, this.рука);
        Gaze.отпустить(who, this.ты);
        this.цветок = null;
        this.ты = null;
        this.рука = null;
    }

    public static void убратьИзРуки(BoryaEntity who) {
        if (who.getOffHandStack().isIn(ItemTags.FLOWERS)) {
            who.equipStack(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            who.setEquipmentDropChance(EquipmentSlot.OFFHAND, 0.085f);
        }
    }

    private static enum Шаг {
        ИДЁТ,
        СМОТРИТ,
        ГОВОРИТ;

    }
}

