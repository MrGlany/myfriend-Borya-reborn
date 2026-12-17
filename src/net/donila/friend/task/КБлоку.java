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
    private static final double OWNER_LEFT_SQ = 8.0 * 8.0;
    private int arrived;
    private net.minecraft.world.World sessionWorld;
    private long revision;
    private Vec3d ownerAtArrival;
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
        sessionWorld=who.getWorld();
        revision=who.interactionRevision();
        this.начал = who.age;
        this.arrived = -1;
        this.ownerAtArrival = null;
        route.сброс();
    }

    @Override
    public void tick(BoryaEntity who) {
        if(!valid(who))return;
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
                var owner = FollowMovement.target(who);
                ownerAtArrival = owner == null ? null : owner.getPos();
            }
            return;
        }
        arrived = -1;
        ownerAtArrival = null;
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

    private boolean ownerLeft(BoryaEntity who) {
        if (arrived < 0 || !who.switched("ходить за мной")) return false;
        var owner = FollowMovement.target(who);
        return owner == null || ownerAtArrival != null && owner.squaredDistanceTo(who) > OWNER_LEFT_SQ
                && owner.getPos().squaredDistanceTo(ownerAtArrival) > 16.0;
    }

    @Override public String doing() { return arrived >= 0 ? "ждёт у указанного места" : ""; }

    private boolean valid(BoryaEntity who){return sessionWorld==who.getWorld() && revision==who.interactionRevision();}

    @Override public boolean done(BoryaEntity who) {
        return !valid(who) || who.идтиК() == null || (цель != null && цель.equals(who.идтиК())
                && (ownerLeft(who) || arrived >= 0 && who.age - arrived >= HOLD_TICKS || who.age - начал > 1000));
    }

    @Override
    public void end(BoryaEntity who) {
        if (route.идёт(who)) who.stop();
        route.сброс();
        if (valid(who) && done(who) && цель != null && цель.equals(who.идтиК())) {
            if (ownerLeft(who)) who.отозватьКСебе();
            else who.закончитьИдти();
        }
        McFriend.LOGGER.debug("Боря: задача перехода к блоку {} завершена за {} с", this.цель, (who.age - this.начал) / 20L);
    }
}
