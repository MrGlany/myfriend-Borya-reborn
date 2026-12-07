/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Печка;
import net.donila.friend.task.Посылка;
import net.donila.friend.task.Поесть;
import net.donila.friend.task.ДеревянныеВещи;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

/**
 * Готовит еду: нашёл сырое мясо или рыбу — идёт к свободной печке, кладёт
 * партию и топливо, ждёт и забирает готовое. Так игроку Боря не отдаёт
 * сырое (см. {@link Поесть#можноДать}), а сам ест приготовленное.
 */
public final class Готовит
implements Task {
    static final int RANK = 12;
    static final int ПАРТИЯ = 2;
    static final int ДОЙТИ = 1200;
    static final int ЖДАТЬ = 2400;
    static final int ИСКАТЬ_КАЖДЫЕ = 20;
    private static final Map<Item, Item> ЖАРКА = Map.of(
        Items.BEEF, Items.COOKED_BEEF,
        Items.PORKCHOP, Items.COOKED_PORKCHOP,
        Items.MUTTON, Items.COOKED_MUTTON,
        Items.CHICKEN, Items.COOKED_CHICKEN,
        Items.RABBIT, Items.COOKED_RABBIT,
        Items.COD, Items.COOKED_COD,
        Items.SALMON, Items.COOKED_SALMON);

    private final Посылка посылка = new Посылка();
    private BlockPos печка;
    private Шаг шаг = Шаг.ИДТИ;
    private long начал;
    private long ждёмС;
    private long искалВ = Long.MIN_VALUE;
    private ServerWorld plannedWorld;
    private FurnaceVisit visit;
    private Item batchRaw;
    private int batchRemaining;
    private int неВышло;
    private boolean кончил;

    static boolean сырое(ItemStack s) {
        return s != null && !s.isEmpty() && ЖАРКА.containsKey(s.getItem());
    }

    private static Item сырьяБольше(Inventory мешок) {
        HashMap<Item, Integer> счёт = new HashMap<Item, Integer>();
        for (int i = 0; i < мешок.size(); ++i) {
            ItemStack s = мешок.getStack(i);
            if (!Готовит.сырое(s)) continue;
            счёт.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        return счёт.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    private static boolean естьСырое(Inventory мешок) {
        for (int i = 0; i < мешок.size(); ++i) {
            if (Готовит.сырое(мешок.getStack(i))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String name() {
        return "готовит еду";
    }

    @Override
    public String doing() {
        return switch (this.шаг) {
            case ИДТИ -> "идёт к печке";
            case КЛАДУ, ЖДУ -> "жарит еду";
        };
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        if (who.ordered() || who.погиб() || who.вОбмороке() || who.isSleeping()
            || who.isTouchingWater() || who.отвечает()) {
            return false;
        }
        if (!Готовит.естьСырое(who.bag())) {
            return false;
        }
        long сейчас = мир.getTime();
        if (plannedWorld != мир) {
            plannedWorld = мир;
            this.печка = null;
            this.искалВ = Long.MIN_VALUE;
        }
        if (this.искалВ != Long.MIN_VALUE && сейчас - this.искалВ < ИСКАТЬ_КАЖДЫЕ) {
            return false;
        }
        this.искалВ = сейчас;
        if (!Печка.естьЧемТопить(who)) {
            return false;
        }
        BlockPos своя = this.печка;
        if (своя != null && Печка.свободнаЕда(мир, своя)) {
            return true;
        }
        BlockPos рядом = Печка.свободнаяРядомЕда(мир, who.getBlockPos(), null);
        if (рядом == null) {
            this.печка = null;
            this.искалВ = сейчас + (long)ИСКАТЬ_КАЖДЫЕ * 9L;
            return false;
        }
        this.печка = рядом.toImmutable();
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        ServerWorld мир = (ServerWorld)who.getWorld();
        this.visit = plannedWorld == мир && Печка.свободнаЕда(мир, this.печка) ? FurnaceVisit.open(мир, this.печка, true) : null;
        this.кончил = visit == null;
        this.batchRaw = null;
        this.batchRemaining = 0;
        this.шаг = Шаг.ИДТИ;
        this.посылка.сброс();
        this.неВышло = 0;
        this.начал = мир.getTime();
        this.ждёмС = 0L;
        if (!this.кончил) {
            McFriend.LOGGER.info("Боря: есть сырое — иду жарить в печку {}", this.печка.toShortString());
        }
    }

    @Override
    public void tick(BoryaEntity who) {
        World world = who.getWorld();
        if (this.кончил || !(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        long сейчас = мир.getTime();
        AbstractFurnaceBlockEntity печь = visit == null ? null : visit.resolve(who, this.шаг != Шаг.ИДТИ);
        if (печь == null) {
            McFriend.LOGGER.info("Боря: печка {} пропала — еду не жарю", this.печка.toShortString());
            this.кончил = true;
            return;
        }
        switch (this.шаг) {
            case ИДТИ: {
                if (this.подошёл(who)) {
                    if (this.посылка.идёт(who)) {
                        who.stop();
                    }
                    this.шаг = Шаг.КЛАДУ;
                    break;
                }
                if (сейчас - this.начал > (long)ДОЙТИ || this.неВышло > 4) {
                    McFriend.LOGGER.info("Боря: до печки {} не дошёл — еду не жарю", this.печка.toShortString());
                    this.кончил = true;
                    break;
                }
                Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.печка));
                Vec3d target = Vec3d.ofCenter(this.печка);
                if (!this.посылка.пора(who, target, 1.5)) break;
                BlockPos куда = ДеревянныеВещи.гдеВстать(мир, who, this.печка);
                if (куда == null) {
                    this.посылка.отметить(who);
                    ++this.неВышло;
                } else if (!this.посылка.к(who, куда, target, 1.5)) {
                    ++this.неВышло;
                } else {
                    this.неВышло = 0;
                }
                break;
            }
            case КЛАДУ: {
                Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.печка));
                if (!Печка.свободнаЕда(мир, this.печка)) {
                    this.кончил = true;
                    break;
                }
                Item вид = Готовит.сырьяБольше(who.bag());
                if (вид == null) {
                    this.кончил = true;
                    break;
                }
                int легло = Готовит.положить(who, печь, вид, ПАРТИЯ);
                if (легло <= 0) {
                    this.кончил = true;
                    break;
                }
                this.batchRaw = вид;
                this.batchRemaining = легло;
                if (!Печка.топить(who, мир, печь, легло) && Печка.огня(мир, печь) <= 0) {
                    this.кончил = true;
                    break;
                }
                who.swingHand(Hand.MAIN_HAND);
                печь.markDirty();
                this.шаг = Шаг.ЖДУ;
                this.ждёмС = сейчас;
                McFriend.LOGGER.info("Боря: жарю {} × {} в печке {}", легло, вид, this.печка.toShortString());
                break;
            }
            case ЖДУ: {
                Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.печка));
                if ((сейчас - this.ждёмС) % 10L != 0L) {
                    break;
                }
                ItemStack вход = печь.getStack(0);
                ItemStack выход = печь.getStack(2);
                if ((!вход.isEmpty() && !вход.isOf(batchRaw))
                        || (!выход.isEmpty() && !выход.isOf(ЖАРКА.get(batchRaw)))) {
                    this.кончил = true;
                    break;
                }
                // A missing item is not a future claim on somebody else's food.
                batchRemaining = Math.min(batchRemaining, вход.getCount() + выход.getCount());
                int взял = takeBatch(who, печь, 2, ЖАРКА.get(batchRaw));
                if (взял > 0) who.swingHand(Hand.MAIN_HAND);
                if (batchRemaining == 0) {
                    this.шаг = Шаг.КЛАДУ;
                    break;
                }
                if (!вход.isEmpty() && Печка.огня(мир, печь) <= 0
                        && !Печка.топить(who, мир, печь, Math.min(batchRemaining, вход.getCount()))
                        && Печка.огня(мир, печь) <= 0) {
                    this.кончил = true;
                    break;
                }
                if (сейчас - this.ждёмС > (long)ЖДАТЬ) {
                    McFriend.LOGGER.info("Боря: печка {} слишком долго греется — бросаю", this.печка.toShortString());
                    this.кончил = true;
                }
                break;
            }
        }
    }

    private boolean подошёл(BoryaEntity who) {
        double dx = who.getX() - ((double)this.печка.getX() + 0.5);
        double dz = who.getZ() - ((double)this.печка.getZ() + 0.5);
        return Math.hypot(dx, dz) <= 2.0 && Math.abs(who.getY() - (double)this.печка.getY()) < 2.5;
    }

    private static int положить(BoryaEntity who, AbstractFurnaceBlockEntity печь, Item вид, int сколько) {
        ItemStack вход = печь.getStack(0);
        if (!вход.isEmpty() && !вход.isOf(вид)) {
            return 0;
        }
        int место = вход.isEmpty() ? new ItemStack(вид).getMaxCount() : вход.getMaxCount() - вход.getCount();
        ItemStack взял = Toss.take(who.bag(), new ItemStack(вид), Math.min(сколько, место));
        if (взял.isEmpty()) {
            return 0;
        }
        if (вход.isEmpty()) {
            печь.setStack(0, взял);
        } else {
            вход.increment(взял.getCount());
        }
        return взял.getCount();
    }

    private int takeBatch(BoryaEntity who, AbstractFurnaceBlockEntity furnace, int slot, Item expected) {
        ItemStack stack = furnace.getStack(slot);
        if (expected == null || !stack.isOf(expected) || batchRemaining <= 0) return 0;
        int count = Math.min(stack.getCount(), batchRemaining);
        ItemStack remainder = who.stow(stack.copyWithCount(count));
        int moved = count - remainder.getCount();
        if (moved > 0) {
            furnace.removeStack(slot, moved);
            furnace.markDirty();
            batchRemaining -= moved;
        }
        return moved;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || who.getWorld() != plannedWorld;
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.посылка.идёт(who)) {
            who.stop();
        }
        if (this.печка != null) {
            Gaze.отпустить(who, Vec3d.ofCenter((Vec3i)this.печка));
            AbstractFurnaceBlockEntity furnace = visit == null ? null : visit.resolve(who, true);
            if (furnace != null && batchRaw != null && batchRemaining > 0) {
                ItemStack input = furnace.getStack(0), output = furnace.getStack(2);
                if ((input.isEmpty() || input.isOf(batchRaw))
                        && (output.isEmpty() || output.isOf(ЖАРКА.get(batchRaw)))) {
                    batchRemaining = Math.min(batchRemaining, input.getCount() + output.getCount());
                    takeBatch(who, furnace, 2, ЖАРКА.get(batchRaw));
                    takeBatch(who, furnace, 0, batchRaw);
                }
            }
        }
        this.посылка.сброс();
        this.visit = null;
        this.batchRaw = null;
        this.batchRemaining = 0;
    }

    private static enum Шаг {
        ИДТИ,
        КЛАДУ,
        ЖДУ;

    }
}
