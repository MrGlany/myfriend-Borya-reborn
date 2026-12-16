/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.function.Consumer;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Посылка;
import net.minecraft.block.ChestBlock;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

final class ДоСундука {
    static final int ДОЙТИ = 1200;
    static final int ПАУЗА = 10;
    private BlockPos сундук;
    private World chestWorld;
    private ContainerVisit visit;
    private int шаг;
    private boolean survey;
    private int пауза;
    private int начал;
    private final FarmApproach approach = new FarmApproach(1200);

    ДоСундука() {
    }

    void начать(BoryaEntity who, BlockPos сундук) { начать(who,сундук,null); }

    void начать(BoryaEntity who, BlockPos сундук, java.util.function.Supplier<Inventory> authorized) {
        this.survey=false;
        this.сундук = сундук;
        if (visit != null) visit.close();
        this.chestWorld = who.getWorld();
        this.visit = chestWorld instanceof ServerWorld world ? ContainerVisit.capture(world, сундук, who, authorized) : null;
        this.шаг = 0;
        this.пауза = 0;
        this.начал = who.age;
        approach.begin(who);
    }

    void начатьДом(BoryaEntity who,BlockPos pos) {
        начать(who,pos);
        if(chestWorld instanceof ServerWorld world)visit=ContainerVisit.captureHome(world,pos,who);
    }

    void survey(BoryaEntity who,BlockPos pos) {
        начатьДом(who,pos);
        survey=true;
    }

    BlockPos сундук() {
        return this.сундук;
    }

    Итог тик(ServerWorld мир, BoryaEntity who, Consumer<Inventory> дело) {
        return tickInternal(мир,who,дело,null);
    }

    Итог тикДом(ServerWorld мир,BoryaEntity who,Consumer<ContainerVisit> дело) {
        return tickInternal(мир,who,null,дело);
    }

    private Итог tickInternal(ServerWorld мир,BoryaEntity who,Consumer<Inventory> дело,Consumer<ContainerVisit> homeAction) {
        if (this.сундук == null || visit == null || this.chestWorld != мир || who.getWorld() != мир
                || !BehaviorMining.canChange(мир, this.сундук)
                || !net.donila.friend.home.StockAccess.routePermitted(мир,this.сундук,who.хозяин())) {
            approach.stop(who);закрыть(мир);return Итог.НЕ_ДОШЁЛ;
        }
        Vec3d aim = Vec3d.ofCenter(сундук);
        if (this.шаг == 0) {
            if (approach.expired(who)) return Итог.НЕ_ДОШЁЛ;
            if (!approach.ready(who,мир,aim,сундук,null,null)) return Итог.ИДЁТ;
            if (!visit.open(who)) return Итог.НЕ_ДОШЁЛ;
            this.шаг=1;
            this.пауза=8+who.getRandom().nextInt(7);
            return Итог.ИДЁТ;
        }
        if (!FarmApproach.reachable(who,мир,aim,сундук)) { закрыть(мир); return Итог.НЕ_ДОШЁЛ; }
        Gaze.глазами(who,aim);
        who.eyes().workAction(aim, false);
        if (this.пауза > 0) {
            --this.пауза;
            return Итог.ИДЁТ;
        }
        if (this.шаг == 1) {
            Inventory ящик = survey || homeAction!=null ? visit.observation(who) : visit.inventory(who);
            if (ящик == null) {
                закрыть(мир);
                return Итог.НЕ_ДОШЁЛ;
            }
            if(homeAction!=null)homeAction.accept(visit);
            else if(!survey) {
                дело.accept(ящик);
                ящик.markDirty();
                who.bag().markDirty();
            }
            who.swingHand(Hand.MAIN_HAND);
            this.шаг = 2;
            this.пауза = 7+who.getRandom().nextInt(6);
            return Итог.ИДЁТ;
        }
        visit.close();
        this.шаг = 3;
        return Итог.ГОТОВО;
    }

    void закрыть(ServerWorld мир) {
        if (visit != null) visit.close();
        visit = null;
        this.шаг = 0;
    }

    void стоп(BoryaEntity who) { approach.stop(who); }

    static enum Итог {
        ИДЁТ,
        ГОТОВО,
        НЕ_ДОШЁЛ;

    }
}

