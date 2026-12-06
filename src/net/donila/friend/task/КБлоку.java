package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.util.math.BlockPos;

/**
 * Боря идёт к блоку, на который смотрел игрок, когда просил через колёсико.
 * Не бьёт блок и не меняет его — только подходит и останавливается рядом.
 */
public final class КБлоку implements Task {
    static final int RANK = 13;
    private BlockPos цель;
    private int начал;
    private boolean сказал;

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
        this.сказал = false;
        if (this.цель != null) {
            who.WalkTo(this.цель);
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.цель == null) {
            return;
        }
        if (!this.сказал) {
            this.сказал = Remark.сказать(who, Lines.К_БЛОКУ, this);
        }
        if (who.age - this.начал > 40 && who.age % 60 == 0) {
            who.WalkTo(this.цель);
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        if (this.цель == null || who.идтиК() == null) {
            return true;
        }
        BlockPos ноги = who.getBlockPos();
        double dx = (double)ноги.getX() - (double)this.цель.getX();
        double dy = (double)ноги.getY() - (double)this.цель.getY();
        double dz = (double)ноги.getZ() - (double)this.цель.getZ();
        boolean пришёл = dx * dx + dz * dz <= 6.25 && Math.abs(dy) <= 2.0;
        return пришёл || who.age - this.начал > 1000;
    }

    @Override
    public void end(BoryaEntity who) {
        who.stop();
        who.закончитьИдти();
        McFriend.LOGGER.debug("Боря: задача перехода к блоку {} завершена за {} с", this.цель, (who.age - this.начал) / 20L);
    }
}
