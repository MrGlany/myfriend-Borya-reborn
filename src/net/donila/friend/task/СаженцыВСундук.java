/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.Task;
import net.donila.friend.task.ДоСундука;
import net.donila.friend.task.Роща;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class СаженцыВСундук
implements Task {
    static final int RANK = 1;
    public static final String ИМЯ = "кладёт саженцы в сундук";
    static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
    private BlockPos решено;
    private boolean кончил;
    private long смотрелВ = -4611686018427387904L;
    private final ДоСундука сундук = new ДоСундука();

    @Override
    public String name() {
        return ИМЯ;
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        ServerWorld мир;
        block8: {
            block7: {
                if (who.tasks().current() == this) {
                    return !this.кончил;
                }
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block7;
                мир = (ServerWorld)world;
                if (Роща.свободен(who)) break block8;
            }
            return false;
        }
        long сейчас = мир.getTime();
        Роща роща = who.роща();
        boolean следом = роща.держит(сейчас);
        if (сейчас - this.смотрелВ < 40L && !следом) {
            return this.решено != null;
        }
        this.смотрелВ = сейчас;
        this.решено = null;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || Роща.вМешке(who) == 0 || !следом && !who.запасБлоков().уСвоегоДома(who)) {
            return false;
        }
        if (роща.досадитьЕщё(мир) || роща.пораСажать(мир, who)) {
            return false;
        }
        this.решено = Роща.сундукСМестом(мир, who, дом);
        return this.решено != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = this.решено == null;
        who.роща().отпустить();
        if (!this.кончил) {
            this.сундук.начатьДом(who, this.решено);
            McFriend.LOGGER.info("Боря: роща — несу {} саженцев в сундук {}", Роща.вМешке(who), this.решено.toShortString());
        }
        this.решено = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        if (this.кончил || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        ДоСундука.Итог итог = this.сундук.тикДом(мир,who,visit->{var allowed=StockSorting.accepted(who,visit,StockSorting.bag(who,Роща::саженец));visit.moveFromBag(who,st->Роща.саженец(st)&&allowed.test(st),Integer.MAX_VALUE);});
        if (итог != ДоСундука.Итог.ИДЁТ) {
            McFriend.LOGGER.info("Боря: роща — саженцы в сундук: {}, с собой осталось {}", (итог == ДоСундука.Итог.ГОТОВО ? "положил" : "не дошёл"), Роща.вМешке(who));
            this.кончил = true;
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            this.сундук.закрыть(мир);
            this.смотрелВ = мир.getTime();
        }
        this.сундук.стоп(who);
        this.кончил = false;
    }

    @Override
    public String doing() {
        return this.сундук.сундук() == null ? "" : "к сундуку " + this.сундук.сундук().toShortString();
    }
}

