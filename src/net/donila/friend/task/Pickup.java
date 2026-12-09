/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.drop.Drops;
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
    private final NearbyDropPickup loose = new NearbyDropPickup((who,item) -> Drops.ownMiningDrop(who,item)
            || !who.подЗемлёй().playerOre(item), true);
    private boolean looseMode, looseFinished;
    private int nextLooseScan;

    @Override
    public String name() {
        return "поднимает, что ты бросил";
    }

    @Override
    public int rank() {
        return 3;
    }

    @Override public int rank(BoryaEntity who) { return mayCollectLoose(who) ? 11 : RANK; }

    private boolean mayCollectLoose(BoryaEntity who) {
        Task current = who.tasks().current();
        return (current == null || current == this || current instanceof Follow || current instanceof NothingToDo || current instanceof HomeIdle)
                && who.идтиК() == null && !who.отозванКСебе() && !who.isSleeping() && !who.вОбмороке()
                && !who.ordered() && !who.fleeing() && !who.выбирается() && !who.дерётсяСейчас()
                && !who.враги().настороже() && !who.isTouchingWater() && !who.isOnFire() && !who.isInLava()
                && !who.свояШахта().вПоходе() && who.стройки().первый() == null && !who.заказДобычи().активен()
                && (!who.switched("ходить за мной") || FollowMovement.ownerDistanceSq(who) <= FollowMovement.MINE_NEAR_SQ);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        ItemEntity e = who.брошеноМне();
        if (Drops.availableTo(who, e) && Pickup.лежит(e) && !Pickup.достаёт(who, e) && e.distanceTo(who) <= 8.0
                && !who.isSleeping() && !who.задумался() && !who.цветокМусор(e)) { looseMode=false; return true; }
        if (!mayCollectLoose(who) || !(who.getWorld() instanceof net.minecraft.server.world.ServerWorld world)
                || who.age < nextLooseScan) return false;
        nextLooseScan=who.age+10;
        looseMode=loose.hasNearby(who,world);
        return looseMode;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.что = looseMode ? null : who.брошеноМне();
        looseFinished=false;
        if (looseMode) loose.scanNow();
        this.с = who.age;
        this.послалВ = -1073741824;
        this.дотянулся = false;
        this.куда = null;
        this.trip = -1;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (looseMode) {
            looseFinished = !(who.getWorld() instanceof net.minecraft.server.world.ServerWorld world)
                    || !loose.tick(who,world,()->{});
            return;
        }
        if (!Drops.availableTo(who, this.что)) {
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
        if (looseMode) { loose.suspend(who); looseMode=false; return; }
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
        if (looseMode) return looseFinished || !mayCollectLoose(who) || who.age-this.с > ДОЛЬШЕ;
        return !Drops.availableTo(who, this.что) || who.age - this.с > 200 || (double)this.что.distanceTo((Entity)who) > 12.0;
    }

    @Override
    public String doing() {
        return looseMode ? "подбирает вещи с земли" : "идёт за вещью";
    }

    static boolean лежит(ItemEntity e) {
        return e.isOnGround() || e.getVelocity().lengthSquared() < 0.01;
    }

    static boolean достаёт(BoryaEntity who, ItemEntity e) {
        double рука = Settings.get().pickupReach();
        return who.getBoundingBox().expand(рука, 0.5, рука).intersects(e.getBoundingBox());
    }
}

