package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Боря идёт к блоку, на который смотрел игрок, когда просил через колёсико.
 * Не бьёт блок и не меняет его — только подходит и останавливается рядом.
 */
public final class КБлоку implements Task {
    static final int RANK = 13;
    private BlockPos цель;
    private int начал;
    private static final int HOLD_TICKS = 400;
    private int arrived;
    private final Посылка route = new Посылка();

    @Override
    public String name() {
        return "идёт к блоку";
    }

    @Override
    public int rank() {
        return RANK;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.идтиК() != null && !who.isSleeping() && !who.вОбмороке();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.цель = who.идтиК();
        this.начал = who.age;
        this.arrived = -1;
        route.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        BlockPos requested = who.идтиК();
        if (requested == null) return;
        if (!requested.equals(цель)) {
            if (route.идёт(who)) who.stop();
            begin(who);
        }
        if (near(who)) {
            if (arrived < 0) {
                if (route.идёт(who)) who.stop();
                route.сброс();
                arrived = who.age;
            }
            return;
        }
        arrived = -1;
        route.к(who, цель, Vec3d.ofCenter(цель), 1.0);
    }

    private boolean near(BoryaEntity who) {
        if (цель == null) return false;
        BlockPos ноги = who.getBlockPos();
        double dx = (double)ноги.getX() - (double)this.цель.getX();
        double dy = (double)ноги.getY() - (double)this.цель.getY();
        double dz = (double)ноги.getZ() - (double)this.цель.getZ();
        boolean пришёл = dx * dx + dz * dz <= 6.25 && Math.abs(dy) <= 2.0;
        return пришёл;
    }

    @Override public String doing() { return arrived >= 0 ? "ждёт у указанного места" : ""; }

    @Override public boolean done(BoryaEntity who) {
        return who.идтиК() == null || (цель != null && цель.equals(who.идтиК())
                && (arrived >= 0 && who.age - arrived >= HOLD_TICKS || who.age - начал > 1000));
    }

    @Override
    public void end(BoryaEntity who) {
        if (route.идёт(who)) who.stop();
        route.сброс();
        if (done(who) && цель != null && цель.equals(who.идтиК())) who.закончитьИдти();
        McFriend.LOGGER.debug("Боря: задача перехода к блоку {} завершена за {} с", this.цель, (who.age - this.начал) / 20L);
    }
}
