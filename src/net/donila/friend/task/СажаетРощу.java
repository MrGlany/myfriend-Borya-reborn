/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Task;
import net.donila.friend.task.ДоСундука;
import net.donila.friend.task.ИзРощиДомой;
import net.donila.friend.task.Посылка;
import net.donila.friend.task.Роща;
import net.donila.friend.task.Сажалка;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public final class СажаетРощу
implements Task {
    static final int RANK = 1;
    public static final String БЕРЁТ = "берёт саженцы из сундука";
    public static final String САЖАЕТ = "сажает рощу";
    public static final String ДОМОЙ = "идёт домой";
    static final int СМОТРЕТЬ_КАЖДЫЕ = 100;
    static final int ДОЙТИ = 2400;
    static final double ПРИШЁЛ = 8.0;
    private Шаг шаг = Шаг.ВЗЯТЬ;
    private BlockPos решено;
    private boolean кончил;
    private boolean назадНачат;
    private long смотрелВ = -4611686018427387904L;
    private int начал;
    // Дошёл ли он до рощи: если 30 секунд не приближается ни на полблока —
    // значит, дороги туда нет, и стоять дальше бессмысленно.
    static final int ТОПЧЕТСЯ = 600;
    private double ближе = Double.MAX_VALUE;
    private int топчется;
    // Тики, когда ходок без цели и не считает дорогу: значит пути нет. Ходок
    // переспрашивает маршрут раз в 20 тиков, поэтому счётчик не обнуляется
    // сразу, а медленно остывает — иначе он никогда не накопится.
    static final int БЕЗ_ДОРОГИ = 60;
    private int безДороги;
    // Сколько раз уже ходил в это же место и вернулся ни с чем.
    static final int ЗАХОДОВ = 3;
    private BlockPos заходВ;
    private int заходов;
    private final ДоСундука сундук = new ДоСундука();
    private final Посылка посылка = new Посылка();
    private final Сажалка сажалка = new Сажалка();
    private final ИзРощиДомой домой = new ИзРощиДомой();
    private static final BlockPos СУНДУК_НЕ_НУЖЕН = new BlockPos(0, -10000, 0);

    @Override
    public String name() {
        return switch (this.шаг.ordinal()) {
            case 0 -> БЕРЁТ;
            case 3 -> "кладёт саженцы в сундук";
            case 4 -> ДОМОЙ;
            default -> САЖАЕТ;
        };
    }

    @Override
    public int rank() {
        return 1;
    }

    public boolean plantingPhase() {
        return !this.кончил && (this.шаг == Шаг.ВЗЯТЬ || this.шаг == Шаг.ИДТИ || this.шаг == Шаг.САЖАТЬ);
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.getWorld() instanceof ServerWorld world && who.роща().plantingPaused(world.getTime())) {
            this.решено = null;
            return false;
        }
        ServerWorld мир;
        block7: {
            block6: {
                if (who.tasks().current() == this) {
                    return !this.кончил;
                }
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block6;
                мир = (ServerWorld)world;
                if (Роща.свободен(who)) break block7;
            }
            return false;
        }
        long сейчас = мир.getTime();
        Роща роща = who.роща();
        if (сейчас - this.смотрелВ < 100L && !роща.держит(сейчас)) {
            return this.решено != null;
        }
        this.смотрелВ = сейчас;
        this.решено = null;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !роща.рядом(who) || !роща.пораСажать(мир, who)) {
            return false;
        }
        boolean изСундука = Роща.вСундуках(мир, who, дом) > 0 && роща.надо(мир) > Роща.клетокВМешке(who);
        this.решено = изСундука ? Роща.сундукССаженцами(мир, who, дом) : СУНДУК_НЕ_НУЖЕН;
        return this.решено != null;
    }

    private void пошёл(BoryaEntity who) {
        this.шаг = Шаг.ИДТИ;
        this.начал = who.age;
        this.ближе = Double.MAX_VALUE;
        this.топчется = 0;
        this.безДороги = 0;
        this.посылка.сброс();
        Роща роща = who.роща();
        BlockPos место = роща.угол();
        if (место != null) {
            if (место.equals(this.заходВ)) {
                ++this.заходов;
            } else {
                this.заходВ = место;
                this.заходов = 1;
            }
            // Задачу могут перезапускать снова и снова, и каждый раз он честно
            // доходит до воды и встаёт. Три пустых захода — место негодное.
            if (this.заходов > ЗАХОДОВ && who.getWorld() instanceof ServerWorld) {
                McFriend.LOGGER.info("Боря: роща — в {} хожу {} раз без толку, бросаю место", место.toShortString(), this.заходов - 1);
                this.сказатьНеДойти(who);
                роща.неДойти((ServerWorld)who.getWorld());
                this.кончил = true;
                return;
            }
        }
        McFriend.LOGGER.info("Боря: роща — с собой {} саженцев, иду сажать в {}{}", new Object[]{Роща.вМешке(who), роща.середина() == null ? "?" : роща.середина().toShortString(), роща.досадить() ? " (досаживаю)" : ""});
        if (Роща.тыРядом(who) && who.запасБлоков().уСвоегоДома(who)) {
            Remark.сказать(who, Lines.РОЩА_ИДУ, this, роща.метки());
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = Шаг.ВЗЯТЬ;
        this.кончил = this.решено == null;
        this.назадНачат = false;
        this.начал = who.age;
        this.посылка.сброс();
        this.сажалка.сброс();
        who.роща().отпустить();
        if (!this.кончил) {
            if (this.решено == СУНДУК_НЕ_НУЖЕН) {
                this.пошёл(who);
            } else {
                this.сундук.начать(who, this.решено);
                McFriend.LOGGER.info("Боря: роща — беру саженцы из сундука {}, с собой {}", this.решено.toShortString(), Роща.вМешке(who));
            }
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
        Роща роща = who.роща();
        if (plantingPhase() && роща.plantingPaused(мир.getTime())) return;
        switch (this.шаг.ordinal()) {
            case 0: {
                ДоСундука.Итог итог = this.сундук.тик(мир, who, ящик -> Роща.взять(who, ящик, роща.надо(мир) - Роща.клетокВМешке(who)));
                if (итог == ДоСундука.Итог.ИДЁТ) {
                    return;
                }
                if (итог == ДоСундука.Итог.НЕ_ДОШЁЛ || Роща.вМешке(who) == 0) {
                    McFriend.LOGGER.info("Боря: роща — из сундука ничего не взял ({})", (итог == ДоСундука.Итог.ГОТОВО ? "пусто" : "не дошёл"));
                    this.кончил = true;
                    return;
                }
                this.пошёл(who);
                break;
            }
            case 1: {
                BlockPos ц = роща.середина();
                if (ц == null) {
                    this.назад();
                    return;
                }
                double бл = Math.hypot(who.getX() - ((double)ц.getX() + 0.5), who.getZ() - ((double)ц.getZ() + 0.5));
                if (бл <= 8.0) {
                    if (this.посылка.идёт(who)) {
                        who.stop();
                    }
                    this.сажалка.начать(мир, who, роща);
                    this.шаг = Шаг.САЖАТЬ;
                    return;
                }
                if (бл < this.ближе - 0.5) {
                    this.ближе = бл;
                    this.топчется = 0;
                } else if (++this.топчется > ТОПЧЕТСЯ) {
                    McFriend.LOGGER.info("Боря: роща — к {} не подойти, осталось {} бл: бросаю это место", ц.toShortString(), Math.round(бл));
                    this.сказатьНеДойти(who);
                    роща.неДойти(мир);
                    this.назад();
                    return;
                }
                // Ходок остался без цели и ничего не считает — дороги туда нет.
                boolean дорогиНет = who.цельХода() == null && !who.ищетДорогу() && who.plan().isEmpty();
                if (дорогиНет) {
                    if (++this.безДороги > БЕЗ_ДОРОГИ) {
                        McFriend.LOGGER.info("Боря: роща — к {} дороги нет, осталось {} бл: бросаю это место", ц.toShortString(), Math.round(бл));
                        this.сказатьНеДойти(who);
                        роща.неДойти(мир);
                        this.назад();
                        return;
                    }
                } else {
                    this.безДороги = Math.max(0, this.безДороги - 1);
                }
                if (who.age - this.начал > 2400) {
                    McFriend.LOGGER.info("Боря: роща — до рощи не дошёл, несу саженцы назад");
                    роща.неДойти(мир);
                    this.назад();
                    return;
                }
                this.посылка.к(who, ц, Vec3d.ofBottomCenter((Vec3i)ц), 2.0);
                break;
            }
            case 2: {
                if (!this.сажалка.тик(мир, who, роща)) {
                    return;
                }
                int посадил = this.сажалка.посадил();
                int хотел = this.сажалка.запланировано();
                McFriend.LOGGER.info("Боря: роща — посадил {} из {}, саженцев с собой {}", посадил, хотел, Роща.вМешке(who));
                if (посадил > 0 || хотел == 0) {
                    this.заходов = 0;
                }
                роща.досадить(false);
                if (посадил == 0 && хотел > 0) {
                    // Запланировал лунки, но ни к одной не подошёл: место негодное.
                    this.сказатьНеДойти(who);
                    роща.неДойти(мир);
                }
                if (Роща.вМешке(who) > 0) {
                    this.назад();
                    break;
                }
                if (!who.запасБлоков().уСвоегоДома(who)) {
                    this.шаг = Шаг.ДОМОЙ;
                    this.домой.начать(who);
                    break;
                }
                this.кончил = true;
                break;
            }
            case 3: {
                if (!this.назадНачат) {
                    BlockPos с;
                    HomeMemory.Дом дом = who.дом().дом();
                    BlockPos blockPos = с = дом == null ? null : Роща.сундукСМестом(мир, who, дом);
                    if (с == null) {
                        this.кончил = true;
                        return;
                    }
                    this.сундук.начать(who, с);
                    this.назадНачат = true;
                }
                if (this.сундук.тик(мир, who, ящик -> Box.move(who.bag(), ящик, Роща::саженец, Integer.MAX_VALUE)) == ДоСундука.Итог.ИДЁТ) break;
                McFriend.LOGGER.info("Боря: роща — остаток в сундук, с собой {}", Роща.вМешке(who));
                this.кончил = true;
                break;
            }
            case 4: {
                if (!this.домой.тик(мир, who)) break;
                this.кончил = true;
            }
        }
    }

    private void назад() {
        this.шаг = Шаг.НАЗАД;
        this.назадНачат = false;
    }

    /** Коротко бурчит, что до места не дойти. Только если ты рядом. */
    private void сказатьНеДойти(BoryaEntity who) {
        if (Роща.тыРядом(who)) {
            Remark.сказать(who, Lines.РОЩА_НЕ_ДОЙТИ, this, who.роща().метки());
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        World world;
        if (this.кончил || !((world = who.getWorld()) instanceof ServerWorld)) {
            return true;
        }
        ServerWorld мир = (ServerWorld)world;
        if (plantingPhase() && who.роща().plantingPaused(мир.getTime())) return true;
        if (this.шаг == Шаг.ИДТИ || this.шаг == Шаг.САЖАТЬ) {
            return Роща.пораБросить(мир, who) || Роща.льёт(мир, who.роща().середина());
        }
        return false;
    }

    @Override
    public void end(BoryaEntity who) {
        World world;
        boolean перебили;
        Роща роща = who.роща();
        boolean bl = перебили = !this.кончил && (this.шаг == Шаг.ИДТИ || this.шаг == Шаг.САЖАТЬ) && Роща.вМешке(who) > 0;
        if (перебили) {
            роща.досадить(true);
            McFriend.LOGGER.info("Боря: роща — посадку перебили, с собой {} саженцев: досажу потом", Роща.вМешке(who));
        }
        if ((world = who.getWorld()) instanceof ServerWorld) {
            ServerWorld мир = (ServerWorld)world;
            this.сундук.закрыть(мир);
            if (перебили && Роща.льёт(мир, роща.середина())) {
                роща.держать(мир.getTime());
            }
            this.смотрелВ = перебили ? -4611686018427387904L : мир.getTime();
        }
        this.сундук.стоп(who);
        if (this.посылка.идёт(who)) {
            who.stop();
        }
        this.сажалка.стоп(who);
        this.сажалка.сброс();
        this.домой.стоп(who);
        this.кончил = false;
        this.шаг = Шаг.ВЗЯТЬ;
    }

    @Override
    public String doing() {
        return this.шаг.name().toLowerCase(Locale.ROOT);
    }

    private static enum Шаг {
        ВЗЯТЬ,
        ИДТИ,
        САЖАТЬ,
        НАЗАД,
        ДОМОЙ;

    }
}

