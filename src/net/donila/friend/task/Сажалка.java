/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Посылка;
import net.donila.friend.task.Роща;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;

final class Сажалка {
    static final double РУКА = 4.0;
    static final int ПАУЗА = 12;
    static final int К_ЛУНКЕ = 400;
    private final List<Роща.Лунка> план = new ArrayList<Роща.Лунка>();
    private Роща.Лунка сейчас;
    private int пауза;
    private int начал;
    private int посадил;
    private int запланировано;
    private final Посылка посылка = new Посылка();
    private final FarmApproach approach = new FarmApproach(400);

    Сажалка() {
    }

    void начать(ServerWorld мир, BoryaEntity who, Роща роща) {
        this.сброс();
        this.план.addAll(роща.план(мир, who, who.getRandom()));
        this.запланировано = this.план.size();
        McFriend.LOGGER.info("Боря: роща — сажать {} лунок, саженцев с собой {}", this.план.size(), Роща.вМешке(who));
    }

    /** Сколько лунок было в плане — чтобы отличить «нечего сажать» от «не дошёл». */
    int запланировано() {
        return this.запланировано;
    }

    boolean пусто() {
        return this.план.isEmpty() && this.сейчас == null;
    }

    int посадил() {
        return this.посадил;
    }

    void сброс() {
        this.план.clear();
        this.сейчас = null;
        this.пауза = 0;
        this.посадил = 0;
        this.запланировано = 0;
        this.посылка.сброс();
    }

    void стоп(BoryaEntity who) {
        approach.stop(who);
        if (this.посылка.идёт(who)) {
            who.stop();
        }
    }

    boolean тик(ServerWorld мир, BoryaEntity who, Роща роща) {
        Vec3d куда;
        if (роща.plantingPaused(мир.getTime())) {
            this.стоп(who);
            this.сброс();
            return true;
        }
        if (this.пауза > 0) {
            --this.пауза;
            return false;
        }
        if (this.сейчас == null) {
            if (this.план.isEmpty()) {
                return true;
            }
            this.сейчас = this.план.remove(0);
            this.начал = who.age;
            this.посылка.сброс();
            approach.begin(who);
        }
        BlockPos ц = this.сейчас.где().get(0);
        куда = Vec3d.ofCenter(ц).add(0, -0.35, 0);
        if (approach.expired(who)) {
            approach.stop(who);
            this.сейчас = null;
            return false;
        }
        if (!approach.ready(who, мир, куда, ц, null, null)) return false;
        boolean reachable = this.сейчас.где().stream().allMatch(p -> FarmApproach.reachablePlacement(who, мир, p));
        if (!reachable) {
            approach.stop(who);
            this.сейчас = null;
            return false;
        }
        if (роща.посадить(мир, who, this.сейчас)) {
            ++this.посадил;
        }
        approach.stop(who);
        this.сейчас = null;
        this.пауза = 12;
        return false;
    }
}

