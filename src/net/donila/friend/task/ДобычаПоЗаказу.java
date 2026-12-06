package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Выполняет заказ игрока «добыть N блоков этого типа». */
public final class ДобычаПоЗаказу implements Task {
    private static final int РАДИУС = 48;
    // Бюджет скана за один проход (проход раз в 4 тика). 20k позиций давали
    // заметный лаг-спайк, 8k — всё ещё тяжёлый тик. 1500 позиций укладываются
    // в доли миллисекунды, а нужные блоки обычно находятся в первых сотнях.
    private static final int СКАНИРОВАНИЕ_ЗА_ТИК = 1500;
    // Сколько тиков заказ может висеть без единого выкопанного блока, прежде
    // чем Боря честно сдастся. Раньше недостижимые цели гонялись по кругу и
    // «добывает по заказу» висело вечно (issue #5).
    private static final long ПРЕДЕЛ_БЕЗ_ДОБЫЧИ = 3600L;

    private Iterator<BlockPos> сканер;
    private final List<BlockPos> цели = new ArrayList<BlockPos>();
    private long следующая = -1L;
    private long идтиДо = -1L;
    private long дойтиДо = -1L;
    private BlockPos цельПлан;
    private int trip = -1;
    private BlockPos бью;
    private double сделано;
    private int взмах;
    private long последнийДобыт;
    private Block отдаюБлок;
    private int отдаюСколько;

    @Override
    public String name() {
        return "добывает по заказу";
    }

    @Override
    public int rank() {
        // Выше Follow (10): иначе «иди за мной» перебивал заказ, и Боря
        // стоял с надписью «добывает по заказу», ничего не делая.
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.заказДобычи().активен() && who.getWorld() instanceof ServerWorld
            && !who.isSleeping() && !who.вОбмороке() && !who.ordered()
            && Поесть.сытость(who) >= 2.0;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.отдаюБлок = ДобычаПоЗаказу.блок(who.заказДобычи().блок());
        this.отдаюСколько = who.заказДобычи().надо();
        this.начатьПоиск(who);
        this.цели.clear();
        this.цельПлан = null;
        this.дойтиДо = -1L;
        this.trip = -1;
        this.бью = null;
        this.сделано = 0.0;
        this.взмах = 0;
        this.следующая = -1L;
        this.последнийДобыт = who.getWorld().getTime();
    }

    @Override
    public void end(BoryaEntity who) {
        if (who.getWorld() instanceof ServerWorld мир && this.бью != null) {
            мир.setBlockBreakingInfo(who.getId(), this.бью, -1);
        }
        // Заказ отменён или выполнен — отдаём добытое заказчику, а не держим
        // в мешке. Раньше при прерывании блоки оставались у Бори.
        if (!who.заказДобычи().активен()) {
            this.отдатьДобытое(who);
        }
        this.бью = null;
        who.stop();
        this.цельПлан = null;
        this.дойтиДо = -1L;
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !who.заказДобычи().активен() || Поесть.сытость(who) < 2.0;
    }

    @Override
    public void tick(BoryaEntity who) {
        ЗаказДобычи заказ = who.заказДобычи();
        if (!заказ.активен() || !(who.getWorld() instanceof ServerWorld мир)) {
            return;
        }
        if (заказ.хозяин() == null || !заказ.хозяин().equals(who.хозяин()) || владелец(who) == null) {
            this.последнийДобыт = мир.getTime();
            return;
        }
        long сейчас = мир.getTime();
        // Заказ не может длиться бесконечно: если за отведённое время Боря так
        // и не выкопал ни одного блока — сдаёмся, а не стоим афк (issue #5).
        if (сейчас - this.последнийДобыт > ПРЕДЕЛ_БЕЗ_ДОБЫЧИ) {
            Remark.сказать(who, Lines.ЗАКАЗ_НЕТ, null);
            заказ.сбросить();
            return;
        }
        Block нужный = ДобычаПоЗаказу.блок(заказ.блок());
        if (нужный == null || нужный == Blocks.AIR) {
            Remark.сказать(who, Lines.ЗАКАЗ_НЕ_ЗНАЮ, null);
            заказ.сбросить();
            return;
        }
        if (this.цели.isEmpty()) {
            // Скан держим раз в 4 тика, а копание идёт каждый тик — иначе
            // прогресс разрушения растягивается вчетверо.
            if (сейчас < this.следующая) {
                return;
            }
            this.следующая = сейчас + 4L;
            this.искать(who, мир, нужный);
            if (this.цели.isEmpty()) {
                if (this.сканер == null || !this.сканер.hasNext()) {
                    Remark.сказать(who, Lines.ЗАКАЗ_НЕТ, null);
                    заказ.сбросить();
                }
                return;
            }
        }
        BlockPos цель = this.цели.get(0);
        if (!net.donila.friend.net.BoryaAccess.canModify(мир, заказ.хозяин(), цель) || мир.getBlockState(цель).getBlock() != нужный) {
            this.убратьЦель(who);
            this.сброситьУдар();
            return;
        }
        if (!(who.squaredDistanceTo(Vec3d.ofCenter(цель)) <= 16.0)) {
            if (!цель.equals(this.цельПлан)) {
                this.цельПлан = цель;
                this.дойтиДо = сейчас + 1200L;
            }
            // Если блок недостижим (в стене, под лавой, за забором), не стоим
            // над ним вечно: через минуту выкидываем цель и ищем следующую.
            if (сейчас > this.дойтиДо) {
                this.убратьЦель(who);
                this.сброситьУдар();
                this.цельПлан = null;
                this.дойтиДо = -1L;
                return;
            }
            if (this.trip < 0 || who.trip() != this.trip || сейчас > this.идтиДо) {
                // WalkTo вернул false — дороги нет. Не ждём таймаут, сразу
                // пробуем следующий блок.
                if (!who.WalkTo(цель)) {
                    this.убратьЦель(who);
                    this.сброситьУдар();
                    this.цельПлан = null;
                    this.дойтиДо = -1L;
                    return;
                }
                this.trip = who.trip();
                this.идтиДо = сейчас + 600L;
            }
            return;
        }
        this.цельПлан = null;
        this.дойтиДо = -1L;
        BlockState состояние = мир.getBlockState(цель);
        if (!Breaking.breakable(мир, цель, состояние)) {
            this.убратьЦель(who);
            this.сброситьУдар();
            return;
        }
        if (!цель.equals(this.бью)) {
            this.бью = цель;
            this.сделано = 0.0;
            this.взмах = 0;
            who.инструментДля(состояние);
        }
        ItemStack инструмент = who.getMainHandStack();
        // Без подходящего инструмента блок не даст дропа — не гробим его зря.
        if (!Breaking.сДобычей(состояние, инструмент)) {
            this.убратьЦель(who);
            this.сброситьУдар();
            return;
        }
        who.копаетДелом();
        if (this.взмах++ % 6 == 0) {
            who.swingHand(Hand.MAIN_HAND);
        }
        double тиков = Math.max(1.0, Breaking.ticksКакНаЗемле(мир, цель, состояние, who));
        this.сделано += 1.0 / тиков;
        мир.setBlockBreakingInfo(who.getId(), цель, Math.min(9, (int)(this.сделано * 10.0)));
        if (this.сделано < 1.0) {
            return;
        }
        мир.setBlockBreakingInfo(who.getId(), цель, -1);
        this.сброситьУдар();
        for (ItemStack дроп : Block.getDroppedStacks(состояние, мир, цель, null, who, инструмент)) {
            if (!(who.bag() instanceof SimpleInventory мешок) || !мешок.addStack(дроп).isEmpty()) {
                net.donila.friend.drop.Toss.подНоги(who, дроп, Vec3d.ofCenter(цель));
            }
        }
        мир.breakBlock(цель, false, (net.minecraft.entity.Entity)who);
        this.убратьЦель(who);
        заказ.добыл(1);
        this.последнийДобыт = сейчас;
        if (!заказ.активен()) {
            Remark.сказать(who, Lines.ЗАКАЗ_ГОТОВО, null);
            who.stop();
        }
    }

    private void сброситьУдар() {
        this.бью = null;
        this.сделано = 0.0;
        this.взмах = 0;
    }

    /** Убирает отработанную цель и заново выбирает ближайшую к текущей позиции. */
    private void убратьЦель(BoryaEntity who) {
        if (!this.цели.isEmpty()) {
            this.цели.remove(0);
        }
        this.цели.sort(java.util.Comparator.comparingDouble(п -> п.getSquaredDistance(who.getBlockPos())));
    }

    private void начатьПоиск(BoryaEntity who) {
        BlockPos центр = who.getBlockPos();
        // Ищем блоки рядом с заказчиком, а не вокруг Бори: иначе он уходил
        // на 40–50 блоков от игрока и бегал туда-сюда (issue #5).
        ServerPlayerEntity владелец = ДобычаПоЗаказу.владелец(who);
        if (владелец != null && владелец.getServerWorld() == who.getWorld()) {
            центр = владелец.getBlockPos();
        }
        int низ = Math.max(-64, центр.getY() - 32);
        int вверх = Math.min(320, центр.getY() + 32);
        this.сканер = BlockPos.iterate(центр.getX() - РАДИУС, низ, центр.getZ() - РАДИУС,
                центр.getX() + РАДИУС, вверх, центр.getZ() + РАДИУС).iterator();
    }

    private void отдатьДобытое(BoryaEntity who) {
        if (this.отдаюБлок == null || this.отдаюБлок == Blocks.AIR || this.отдаюСколько <= 0) {
            return;
        }
        ServerPlayerEntity владелец = ДобычаПоЗаказу.владелец(who);
        int осталось = this.отдаюСколько;
        Inventory мешок = who.bag();
        for (int i = 0; i < мешок.size() && осталось > 0; ++i) {
            ItemStack стек = мешок.getStack(i);
            if (стек.isEmpty() || стек.getItem() != this.отдаюБлок.asItem()) {
                continue;
            }
            int взять = Math.min(стек.getCount(), осталось);
            ItemStack дать = стек.split(взять);
            осталось -= взять;
            if (дать.isEmpty()) {
                continue;
            }
            if (владелец != null && владелец.getServerWorld() == who.getWorld()) {
                владелец.getInventory().offerOrDrop(дать);
            } else {
                who.dropStack(дать);
            }
        }
        this.отдаюБлок = null;
        this.отдаюСколько = 0;
    }

    private static ServerPlayerEntity владелец(BoryaEntity who) {
        UUID ид = who.заказДобычи().хозяин();
        if (ид == null) {
            return null;
        }
        MinecraftServer сервер = who.getServer();
        return сервер == null ? null : сервер.getPlayerManager().getPlayer(ид);
    }

    private void искать(BoryaEntity who, ServerWorld мир, Block нужный) {
        Placed отметки = Placed.of(мир);
        ServerPlayerEntity владелец = ДобычаПоЗаказу.владелец(who);
        BlockPos рядом = владелец != null && владелец.getServerWorld() == who.getWorld() ? владелец.getBlockPos() : null;
        int просканировано = 0;
        while (this.сканер != null && this.сканер.hasNext() && просканировано++ < СКАНИРОВАНИЕ_ЗА_ТИК) {
            BlockPos где = this.сканер.next();
            if (отметки.есть(где) || !net.donila.friend.net.BoryaAccess.canModify(мир, who.заказДобычи().хозяин(), где)) {
                continue;
            }
            if (рядом != null && где.getSquaredDistance(рядом) > 1024.0) {
                continue;
            }
            if (мир.getBlockState(где).getBlock() == нужный) {
                this.цели.add(где.toImmutable());
                if (this.цели.size() >= who.заказДобычи().надо()) {
                    break;
                }
            }
        }
        if (!this.цели.isEmpty()) {
            this.цели.sort(java.util.Comparator.comparingDouble(п -> п.getSquaredDistance(who.getBlockPos())));
        }
    }

    private static Block блок(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        String полное = id.indexOf(':') < 0 ? "minecraft:" + id : id;
        Identifier и = Identifier.tryParse(полное);
        return и == null ? null : Registries.BLOCK.get(и);
    }
}
