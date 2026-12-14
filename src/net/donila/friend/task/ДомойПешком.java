/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Task;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Position;

final class ДомойПешком
implements Task {
    static final int RANK = 12;
    static final int СНОВА = 40;
    private int trip = -1;
    private int стоит;

    ДомойПешком() {
    }

    @Override
    public String name() {
        return "домой пешком";
    }

    @Override
    public String doing() {
        return "идёт домой пешком";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.другойМир().домойПешком() && who.другойМир().куда() != null && !who.isSleeping() && !who.вОбмороке() && !who.ordered();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.стоит = 0;
        this.пойти(who);
    }

    private void пойти(BoryaEntity who) {
        BlockPos куда = who.другойМир().куда();
        if (куда == null) {
            return;
        }
        who.hurry(true);
        who.вплавь(true);
        who.строить(true);
        this.trip = who.WalkTo(куда) ? who.trip() : -1;
        if (this.trip != -1) McFriend.LOGGER.info("Боря: иду домой пешком — {}, {} бл", куда.toShortString(), String.format(Locale.ROOT, "%.0f", Math.sqrt(куда.getSquaredDistance((Position)who.getPos()))));
    }

    @Override
    public void tick(BoryaEntity who) {
        if (who.trip() != this.trip || who.цельХода() == null) {
            if (++this.стоит >= 40) {
                this.стоит = 0;
                this.пойти(who);
            }
        } else {
            this.стоит = 0;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.другойМир().домойПешком();
    }
}

