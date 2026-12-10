/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.task.BedShelter;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public final class BedCarry
implements Task {
    static final int RANK = 15;
    static final int ИДТИ = 1800;
    static final int ПОПЫТОК = 3;
    static final double ДОШЁЛ = 1.0;
    static final double ДАЛЕКО = 100.0;
    private final BedShelter навес = new BedShelter();
    private final Set<BlockPos> плохие = new HashSet<BlockPos>();
    private BedShelter.Место место;
    private int ставит = -1;
    private Vec3d взгляд;
    static final int ПРИЦЕЛ = 6;
    static final double ГЛЯДЯ = 15.0;
    private boolean ищет;
    private boolean кончил;
    private int trip = -1;
    private World sessionWorld;
    private long revision;
    private int шёл;
    private int попыток;

    @Override
    public String name() {
        return "нести кровать";
    }

    @Override
    public int rank() {
        return 15;
    }

    @Override
    public String doing() {
        return this.место == null ? "ищет навес" : "к " + this.место.голова().toShortString();
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.getWorld() instanceof ServerWorld && who.кровать().несёт();
    }

    @Override
    public void begin(BoryaEntity who) {
        sessionWorld=who.getWorld();
        revision=who.interactionRevision();
        BlockPos встать;
        this.кончил = false;
        this.ищет = false;
        this.место = null;
        this.ставит = -1;
        this.trip = -1;
        this.шёл = 0;
        this.попыток = 0;
        this.плохие.clear();
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        who.безЛопаты(true);
        who.вплавь(true);
        BoryaBed к = who.кровать();
        if (к.несуВ() != null && к.несуСмотрит() != null && (встать = BedShelter.годится(мир, к.несуВ(), к.несуСмотрит(), who.getHeight())) != null) {
            double даль = к.взялОтсюда() == null ? 0.0 : Math.sqrt(к.несуВ().getSquaredDistance((Vec3i)к.взялОтсюда()));
            this.идти(who, мир, new BedShelter.Место(к.несуВ(), к.несуСмотрит(), встать, false, даль));
            return;
        }
        this.искать(who, мир);
    }

    private void искать(BoryaEntity who, ServerWorld мир) {
        BlockPos откуда = who.кровать().взялОтсюда();
        if (откуда == null) {
            откуда = who.getBlockPos();
        }
        if (who.getPos().distanceTo(Vec3d.ofCenter((Vec3i)откуда)) > 100.0) {
            this.положитьРядом(who, мир, "унесло далеко от старого места");
            return;
        }
        this.место = null;
        this.ищет = true;
        this.навес.искать(who, откуда, this.плохие);
    }

    private void идти(BoryaEntity who, ServerWorld мир, BedShelter.Место куда) {
        this.место = куда;
        this.шёл = 0;
        this.ставит = -1;
        who.кровать().несуВ(куда.голова(), куда.смотрит());
        if (!who.WalkTo(куда.встать())) {
            this.неДошёл(who, мир, "ноги не взяли цель");
            return;
        }
        this.trip = who.trip();
        McFriend.LOGGER.info("Боря: несу кровать — {}", куда.словами());
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        if (done(who) || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (!who.кровать().несёт()) {
            this.кончил = true;
            return;
        }
        if (this.ищет) {
            this.навес.tick(who);
            if (this.навес.место() != null) {
                this.ищет = false;
                this.идти(who, мир, this.навес.место());
            } else if (this.навес.нет()) {
                this.ищет = false;
                this.положитьРядом(who, мир, "навеса нет: " + this.навес.итог());
            }
            return;
        }
        if (this.место == null) {
            return;
        }
        if (this.ставит >= 0 || this.дошёл(who)) {
            if (this.идёт(who)) {
                who.stop();
            }
            Vec3d цель = BoryaBed.середина(this.место.голова(), this.место.смотрит());
            Gaze.глазами(who, цель);
            who.eyes().workAt(цель,8,true);
            this.взгляд = who.eyes().точка();
            if (++this.ставит >= 6 && (Gaze.вбокДо((MobEntity)who, цель) <= 15.0 || this.ставит >= 30)) {
                this.поставить(who, мир);
            }
            return;
        }
        if (!this.идёт(who)) {
            this.неДошёл(who, мир, String.format(Locale.ROOT, "ноги встали в %.1f бл от места", who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)this.место.встать()))));
            return;
        }
        if (++this.шёл > 1800) {
            who.stop();
            this.неДошёл(who, мир, "за 90 с не дошёл");
        }
    }

    private boolean дошёл(BoryaEntity who) {
        double dz;
        Vec3d к = Vec3d.ofBottomCenter((Vec3i)this.место.встать());
        double dx = who.getX() - к.x;
        return Math.sqrt(dx * dx + (dz = who.getZ() - к.z) * dz) <= 1.0 && Math.abs(who.getY() - к.y) <= 1.0;
    }

    private void поставить(BoryaEntity who, ServerWorld мир) {
        BedShelter.Место м = this.место;
        if (who.getBoundingBox().intersects(new Box(м.голова()).union(new Box(м.ноги())))
                || !FarmApproach.reachablePlacement(who,мир,м.голова()) || !FarmApproach.reachablePlacement(who,мир,м.ноги())
                || BedShelter.годится(мир, м.голова(), м.смотрит(), who.getHeight()) == null || !BoryaBed.никого(мир, who, м.голова(), м.ноги())) {
            this.неДошёл(who, мир, "место заняли");
            return;
        }
        double мимо = Gaze.вбокДо((MobEntity)who, BoryaBed.середина(м.голова(), м.смотрит()));
        who.кровать().мимоПоставил(мимо);
        McFriend.LOGGER.info(String.format(Locale.ROOT, "Боря: ставлю кровать — взгляд мимо места на %.0f° (поворачивался %d тиков)", мимо, this.ставит));
        Gaze.отпустить(who, this.взгляд);
        this.взгляд = null;
        who.swingHand(Hand.OFF_HAND);
        if (!who.кровать().hasCarriedBed(who) || !BoryaBed.поставить(мир, who, who.кровать().несу(), м.голова(), м.смотрит())) {
            this.неДошёл(who, мир, "установка кровати отклонена");
            return;
        }
        who.кровать().поставил(who, м.голова(), "под навес");
        this.кончил = true;
    }

    private void неДошёл(BoryaEntity who, ServerWorld мир, String почему) {
        McFriend.LOGGER.info("Боря: с кроватью до {} не дошёл — {}", (this.место == null ? "места" : this.место.голова().toShortString()), почему);
        if (this.место != null) {
            this.плохие.add(this.место.голова());
        }
        this.место = null;
        this.ставит = -1;
        this.trip = -1;
        Gaze.отпустить(who, this.взгляд);
        this.взгляд = null;
        if (++this.попыток >= 3) {
            this.положитьРядом(who, мир, почему);
            return;
        }
        this.искать(who, мир);
    }

    private void положитьРядом(BoryaEntity who, ServerWorld мир, String почему) {
        who.кровать().положитьРядом(who, мир, почему);
        this.кончил = true;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }
        this.навес.бросить();
        who.безЛопаты(false);
        who.вплавь(false);
        this.ищет = false;
        this.место = null;
        this.ставит = -1;
        this.trip = -1;
        Gaze.отпустить(who, this.взгляд);
        this.взгляд = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || sessionWorld!=who.getWorld() || revision!=who.interactionRevision() || !who.кровать().несёт();
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip && who.цельХода()!=null;
    }
}

