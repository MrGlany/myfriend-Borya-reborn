/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.mind.Settings;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;

public final class Pickup
implements Task {
    static final int RANK = 3;
    static final double ДАЛЬ = 8.0;
    static final int ДОЛЬШЕ = 200;
    static final int ПЕРЕПОСЛАТЬ = 20;
    private ItemEntity что;
    private int с;
    private int послалВ;
    private boolean дотянулся;
    private BlockPos куда;
    private int trip = -1;

    @Override
    public String name() {
        return "поднимает, что ты бросил";
    }

    @Override
    public int rank() {
        return 3;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        ItemEntity e = who.брошеноМне();
        return e != null && e.isAlive() && e.getWorld() == who.getWorld() && Pickup.лежит(e) && !Pickup.достаёт(who, e) && (double)e.distanceTo((Entity)who) <= 8.0 && !who.isSleeping() && !who.задумался() && !who.цветокМусор(e);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.что = who.брошеноМне();
        this.с = who.age;
        this.послалВ = -1073741824;
        this.дотянулся = false;
        this.куда = null;
        this.trip = -1;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.что == null || !this.что.isAlive() || this.что.getWorld() != who.getWorld()) {
            return;
        }
        Gaze.глазами(who, (Entity)this.что);
        if (Pickup.достаёт(who, this.что)) {
            if (!this.дотянулся) {
                this.дотянулся = true;
                McFriend.LOGGER.info("Боря: дотянулся до {} — жду, когда можно поднять", this.что.getStack().getName().getString());
            }
            if (trip >= 0 && who.trip() == trip) who.stop();
            trip = -1;
            return;
        }
        if (who.age - this.послалВ >= 20 && (trip < 0 || who.trip() != trip || who.цельХода() == null || this.куда == null || this.что.getBlockPos().getSquaredDistance((Vec3i)this.куда) > 2.25)) {
            this.куда = this.что.getBlockPos();
            boolean пошёл = who.WalkTo(this.куда);
            this.trip = пошёл ? who.trip() : -1;
            this.послалВ = who.age;
            McFriend.LOGGER.info("Боря: иду за {}, до неё {} бл{}", new Object[]{this.что.getStack().getName().getString(), String.format(Locale.ROOT, "%.1f", Float.valueOf(this.что.distanceTo((Entity)who))), пошёл ? "" : " — ноги не пошли"});
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
        Gaze.отпустить(who, this.что);
        if (this.что != null && this.что.isAlive() && who.age - this.с > 200) {
            McFriend.LOGGER.info("Боря: за {} не дошёл за 10 с (до неё {} бл{}), бросаю", new Object[]{this.что.getStack().getName().getString(), String.format(Locale.ROOT, "%.1f", Float.valueOf(this.что.distanceTo((Entity)who))), this.дотянулся ? ", дотягивался" : ""});
            who.броски().недойти(this.что);
        }
        this.что = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.что == null || !this.что.isAlive() || this.что.getWorld() != who.getWorld() || who.age - this.с > 200 || (double)this.что.distanceTo((Entity)who) > 12.0;
    }

    @Override
    public String doing() {
        return "идёт за вещью";
    }

    static boolean лежит(ItemEntity e) {
        return e.isOnGround() || e.getVelocity().lengthSquared() < 0.01;
    }

    static boolean достаёт(BoryaEntity who, ItemEntity e) {
        double рука = Settings.get().pickupReach();
        return who.getBoundingBox().expand(рука, 0.5, рука).intersects(e.getBoundingBox());
    }
}

