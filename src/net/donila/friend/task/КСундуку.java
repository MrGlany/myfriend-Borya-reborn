/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Лишнее;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

final class КСундуку {
    static final int ДОЙТИ_ДОЛЬШЕ = 1200;
    static final int У_СУНДУКА = 10;
    static final int СУНДУКОВ = 4;
    private final double даль;
    private BlockPos сундук;
    private World chestWorld;
    private ContainerVisit visit;
    private BlockPos открыт;
    private boolean уСундука;
    private boolean переложил;
    private long паузаДо;
    private long шагС;
    private int trip = -1;
    private BlockPos послан;
    private long идтиНеРаньше;
    private int неВышло;
    private double дальПослал = Double.MAX_VALUE;
    private int сундуков;
    int положено;

    КСундуку(double даль) {
        this.даль = даль;
    }

    void начать(BoryaEntity who, BlockPos сундук, long сейчас) {
        this.сундук = сундук;
        if (visit != null) visit.close();
        this.chestWorld = who.getWorld();
        this.visit = chestWorld instanceof ServerWorld world ? ContainerVisit.captureHome(world, сундук, who) : null;
        this.шагС = сейчас;
        this.уСундука = false;
        this.переложил = false;
        this.trip = -1;
        this.послан = null;
        this.идтиНеРаньше = 0L;
        this.неВышло = 0;
        this.дальПослал = Double.MAX_VALUE;
        this.сундуков = 1;
        this.положено = 0;
    }

    BlockPos сундук() {
        return this.сундук;
    }

    Итог тик(BoryaEntity who, ServerWorld мир, long сейчас) {
        if (this.chestWorld != мир || who.getWorld() != мир) return Итог.НЕ_ДОШЁЛ;
        if (this.уСундука && who.getPos().squaredDistanceTo(Vec3d.ofCenter(this.сундук)) > 12.25) {
            закрыть(мир);
            return Итог.НЕ_ДОШЁЛ;
        }
        if (visit == null || !Лишнее.цел(мир, this.сундук)
                || !net.donila.friend.home.StockAccess.routePermitted(мир,this.сундук,who.хозяин())) {
            this.стоп(who);
            this.закрыть(мир);
            return this.следующий(who, мир, сейчас) ? Итог.ИДЁТ : Итог.ГОТОВО;
        }
        if (!this.уСундука) {
            if (!this.подойти(who, this.сундук, 1.8)) {
                if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
                    McFriend.LOGGER.info("Боря: инвентарь — до сундука {} не дошёл", this.сундук.toShortString());
                    return Итог.НЕ_ДОШЁЛ;
                }
                return Итог.ИДЁТ;
            }
            this.стоп(who);
            if (!visit.open(who)) { закрыть(мир); return Итог.НЕ_ДОШЁЛ; }
            this.открыт = this.сундук;
            Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
            this.уСундука = true;
            this.паузаДо = сейчас + 10L;
            return Итог.ИДЁТ;
        }
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
        who.eyes().workAction(Vec3d.ofCenter(this.сундук), false);
        if (сейчас < this.паузаДо) {
            return Итог.ИДЁТ;
        }
        if (!this.переложил) {
            int n = Лишнее.положить(who,visit,this.даль);
            this.положено += n;
            McFriend.LOGGER.info("Боря: инвентарь — положил лишнее в сундук {}: {} шт., лишнего осталось мест {}", new Object[]{this.сундук.toShortString(), n, Лишнее.мест(who)});
            who.swingHand(Hand.MAIN_HAND);
            this.переложил = true;
            this.паузаДо = сейчас + 10L;
            return Итог.ИДЁТ;
        }
        this.закрыть(мир);
        return this.следующий(who, мир, сейчас) ? Итог.ИДЁТ : Итог.ГОТОВО;
    }

    private boolean следующий(BoryaEntity who, ServerWorld мир, long сейчас) {
        if (this.сундуков >= 4 || Лишнее.мест(who) == 0) {
            return false;
        }
        BlockPos другой = Лишнее.сундук(who, мир, this.даль);
        if (другой == null || другой.equals(this.сундук) || другой.equals(Box.otherHalf(мир,this.сундук))) {
            return false;
        }
        int было = this.сундуков;
        int положено = this.положено;
        this.начать(who, другой, сейчас);
        this.сундуков = было + 1;
        this.положено = положено;
        return true;
    }

    boolean подойти(BoryaEntity who, BlockPos куда, double близко) {
        double dz;
        double dx = who.getX() - ((double)куда.getX() + 0.5);
        if (Math.hypot(dx, dz = who.getZ() - ((double)куда.getZ() + 0.5)) <= близко && Math.abs(who.getY() - (double)куда.getY()) < 2.5) {
            return true;
        }
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        boolean ушла = this.послан == null || this.послан.getSquaredDistance((Vec3i)куда) > 9.0;
        long сейчас = who.getWorld().getTime();
        if ((!идёт || ушла) && сейчас >= this.идтиНеРаньше) {
            double даль = Math.hypot(dx, dz);
            if (!идёт && !ушла && this.trip >= 0 && даль > this.дальПослал - 1.0) {
                ++this.неВышло;
            }
            if (who.WalkTo(куда)) {
                this.trip = who.trip();
                this.послан = куда.toImmutable();
            } else {
                ++this.неВышло;
            }
            this.дальПослал = даль;
            this.идтиНеРаньше = сейчас + 20L;
        }
        return false;
    }

    void заново(long сейчас) {
        this.trip = -1;
        this.послан = null;
        this.идтиНеРаньше = 0L;
        this.неВышло = 0;
        this.дальПослал = Double.MAX_VALUE;
        this.шагС = сейчас;
    }

    boolean неВышло(long сейчас) {
        return сейчас - this.шагС > 1200L || this.неВышло >= 3;
    }

    void стоп(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.trip = -1;
    }

    void закрыть(ServerWorld мир) {
        if (visit != null) visit.close();
        visit = null;
        this.открыт = null;
    }

    static enum Итог {
        ИДЁТ,
        ГОТОВО,
        НЕ_ДОШЁЛ;

    }
}

