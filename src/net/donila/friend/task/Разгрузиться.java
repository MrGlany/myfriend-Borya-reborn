/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Follow;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Pickup;
import net.donila.friend.task.Task;
import net.donila.friend.task.Wood;
import net.donila.friend.task.Инвентарь;
import net.donila.friend.task.КСундуку;
import net.donila.friend.task.Лишнее;
import net.donila.friend.task.ПодбираетРуду;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.УВхода;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class Разгрузиться
implements Task {
    static final int RANK = 12;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 20;
    static final double НАЗАД_ДАЛЬШЕ_НЕТ = 64.0;
    static final long ПЕРЕРЫВ_ЗА_МНОЙ = 600L;
    private КСундуку поход = new КСундуку(64.0);
    private Шаг шаг;
    private BlockPos решено;
    private Инвентарь.Запрос решёнЗапрос;
    private boolean кнопка;
    private boolean заМной;
    private ItemEntity вещь;
    private long смотрелВ = -4611686018427387904L;
    private long закончилЗаМнойВ = -4611686018427387904L;
    private boolean кончил;

    @Override
    public String name() {
        return "идёт разгрузиться";
    }

    @Override
    public String doing() {
        return this.шаг == Шаг.НАЗАД ? "назад за вещью" : (this.поход.сундук() == null ? "" : "к сундуку " + this.поход.сундук().toShortString());
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        BlockPos сундук;
        World world;
        if (who.tasks().current() == this) {
            return !this.кончил;
        }
        if (who.ordered() || who.isSleeping() || who.isTouchingWater() || who.вОбмороке() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        Task сейчас = who.tasks().current();
        long t = мир.getTime();
        Инвентарь.Запрос з = who.инвентарь().запрос();
        if (Инвентарь.актуален(who, з, t) && Разгрузиться.прерываю(сейчас) && (сундук = who.инвентарь().сундук(who, мир, з.даль())) != null) {
            this.решено = сундук;
            this.решёнЗапрос = з;
            return true;
        }
        if (!who.switched("ходить за мной") || !(сейчас instanceof Follow) || t - this.закончилЗаМнойВ < 600L) {
            return false;
        }
        if (t - this.смотрелВ < 20L) {
            return false;
        }
        this.смотрелВ = t;
        if (!Лишнее.забит(who) || Лишнее.мест(who) == 0) {
            return false;
        }
        сундук = who.инвентарь().сундук(who, мир, 32.0);
        if (сундук == null) {
            this.смотрелВ = t + 80L;
            return false;
        }
        this.решено = сундук;
        this.решёнЗапрос = null;
        return true;
    }

    private static boolean прерываю(Task сейчас) {
        return сейчас == null || сейчас instanceof Wood || сейчас instanceof Поесть || сейчас instanceof ПодбираетРуду || сейчас instanceof Follow || сейчас instanceof NothingToDo || сейчас instanceof HomeIdle || сейчас instanceof УВхода;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        this.шаг = Шаг.К_СУНДУКУ;
        long сейчас = who.getWorld().getTime();
        if (this.решено == null) {
            this.кончил = true;
            return;
        }
        Инвентарь.Запрос з = this.решёнЗапрос;
        this.заМной = з == null;
        this.кнопка = з == null || з.кнопка();
        this.вещь = з == null ? null : з.вещь();
        this.поход = new КСундуку(з == null ? 32.0 : з.даль());
        this.поход.начать(who, this.решено, сейчас);
        who.инвентарь().снятьЗапрос();
        who.hurry(this.кнопка);
        PlayerEntity ты = Инвентарь.ты(who);
        if (ты != null && !who.злится()) {
            who.ответить(this.кнопка ? Lines.ИНВ_ДОГОНЮ : Lines.ИНВ_ДОМОЙ, ты);
        }
        McFriend.LOGGER.info("Боря: инвентарь — иду разгрузиться в сундук {}{}{}", new Object[]{this.решено.toShortString(), this.кнопка ? ", с «Иди за мной» — потом догоню" : "", this.вещь == null ? "" : ", потом назад за " + this.вещь.getStack().getName().getString()});
        this.решено = null;
        this.решёнЗапрос = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        World world;
        if (this.кончил || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        long сейчас = мир.getTime();
        if (this.шаг == Шаг.К_СУНДУКУ) {
            switch (this.поход.тик(who, мир, сейчас)) {
                case ИДЁТ: {
                    break;
                }
                case ГОТОВО: {
                    this.назад(who, сейчас);
                    break;
                }
                case НЕ_ДОШЁЛ: {
                    who.инвентарь().неДошёл(сейчас);
                    this.кончил = true;
                }
            }
            return;
        }
        if (this.вещь == null || !this.вещь.isAlive()) {
            this.кончил = true;
            return;
        }
        Gaze.глазами(who, (Entity)this.вещь);
        if (Pickup.достаёт(who, this.вещь)) {
            this.поход.стоп(who);
            who.притянуть(this.вещь);
            this.кончил = true;
            return;
        }
        if (!this.поход.подойти(who, this.вещь.getBlockPos(), 1.2) && this.поход.неВышло(сейчас)) {
            McFriend.LOGGER.info("Боря: инвентарь — назад к {} не дошёл, дело найдёт само", this.вещь.getStack().getName().getString());
            this.кончил = true;
        }
    }

    private void назад(BoryaEntity who, long сейчас) {
        if (this.вещь == null || !this.вещь.isAlive() || (double)this.вещь.distanceTo((Entity)who) > 64.0) {
            this.кончил = true;
            return;
        }
        this.шаг = Шаг.НАЗАД;
        this.поход.заново(сейчас);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил;
    }

    @Override
    public void end(BoryaEntity who) {
        this.поход.стоп(who);
        World world = who.getWorld();
        if (world instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            this.поход.закрыть(мир);
        }
        if (this.вещь != null) {
            Gaze.отпустить(who, this.вещь);
        }
        if (this.поход.положено > 0) {
            who.инвентарь().разгрузился();
        }
        if (this.заМной) {
            this.закончилЗаМнойВ = who.getWorld().getTime();
        }
        who.hurry(false);
        this.поход.положено = 0;
        this.вещь = null;
        this.шаг = null;
    }

    private static enum Шаг {
        К_СУНДУКУ,
        НАЗАД;

    }
}

