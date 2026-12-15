/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.box.Box;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Sleep;
import net.donila.friend.task.Task;
import net.donila.friend.task.Wood;
import net.donila.friend.task.ВерстакПоказ;
import net.donila.friend.task.ДеревянныеВещи;
import net.donila.friend.task.ЖелезныеВещи;
import net.donila.friend.task.ЗапасБлоков;
import net.donila.friend.task.ЗапасДерева;
import net.donila.friend.task.ЗапасЖелеза;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Мастерит;
import net.donila.friend.task.Мастерская;
import net.donila.friend.task.Печка;
import net.donila.friend.task.Плавильня;
import net.donila.friend.task.УВхода;
import net.donila.friend.wood.Request;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.World;

public final class ДелаетВещи
implements Task,
Мастерит {
    static final int RANK = 1;
    static final int СМОТРЕТЬ_КАЖДЫЕ = 40;
    static final int У_СУНДУКА = 10;
    static final int ДОЙТИ = 1200;
    static final int ЖДАТЬ_ОТВЕТ = 1200;
    static final double К_ТЕБЕ = 3.5;
    private Шаг решено;
    private Шаг шаг;
    private World workWorld;
    private long workRevision;
    private boolean кончил;
    private BlockPos сундук;
    private ДеревянныеВещи.Вещь вещь;
    private ДеревянныеВещи.Ступень ступень;
    private BlockPos верстак;
    private boolean временный;
    private final List<ДеревянныеВещи.Заказ> делать = new ArrayList<ДеревянныеВещи.Заказ>();
    private int камняНадо;
    private Мастерская мастерская;
    private final List<ЖелезныеВещи.Доспех> доспехи = new ArrayList<ЖелезныеВещи.Доспех>();
    private Плавильня плавильня;
    private BlockPos печка;
    private int железаНадо;
    private boolean ставитПечку;
    private boolean просилВернуть;
    private boolean сказалСломал;
    private Ставит ставит;
    private BlockPos куда;
    private boolean уТебя;
    private long ждётДо;
    private PlayerEntity ты;
    private int trip = -1;
    private BlockPos послан;
    private long идтиНеРаньше;
    private int неВышло;
    private long шагС;
    private boolean уСундука;
    private ContainerVisit открыт;
    private long паузаДо;
    private boolean переложил;
    private Vec3d тыСтоял;
    static final double ТЫ_СДВИНУЛСЯ = 3.0;

    @Override
    public String name() {
        if (this.шаг == null) {
            return "делает себе вещи";
        }
        return switch (this.шаг.ordinal()) {
            default -> throw new MatchException(null, null);
            case 0 -> "берёт инструмент из сундука";
            case 1 -> "берёт дерево из сундука";
            case 2 -> "ставит верстак";
            case 3 -> {
                if (this.мастерская != null && this.мастерская.сейчас() != null) {
                    yield this.мастерская.сейчас().дело();
                }
                yield "делает себе вещи";
            }
            case 4 -> "кладёт дерево в сундук";
            case 5 -> "идёт за деревом";
            case 6 -> "просит дерево";
            case 7 -> "забирает свой верстак";
            case 8 -> "берёт булыжник из сундука";
            case 9 -> "просит булыжник";
            case 10 -> "делает себе вещи";
            case 11 -> "идёт за камнем";
            case 12 -> "берёт железо из сундука";
            case 13 -> "берёт топливо из сундука";
            case 14 -> "просит железо";
            case 15 -> "ставит печку";
            case 16 -> "плавит железо";
            case 17 -> "просит вернуть";
            case 18 -> "подбирает своё у печки";
            case 19 -> "забирает свою печку";
            case 20 -> "просит булыжник";
        };
    }

    @Override
    public ItemStack мастерит() {
        return this.шаг == Шаг.ДЕЛАЕТ && this.мастерская != null ? this.мастерская.мастерит() : ItemStack.EMPTY;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    static boolean делаетРядомСТобой(BoryaEntity who) {
        Task task = who.tasks().current();
        if (!(task instanceof ДелаетВещи)) return false;
        ДелаетВещи д = (ДелаетВещи)task;
        if (д.тыСтоял == null) return false;
        return true;
    }

    static boolean тыУшёл(BoryaEntity who) {
        ДелаетВещи д;
        block3: {
            block2: {
                Task task = who.tasks().current();
                if (!(task instanceof ДелаетВещи)) break block2;
                д = (ДелаетВещи)task;
                if (д.тыСтоял != null) break block3;
            }
            return false;
        }
        PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
        return ты == null || ты.getPos().distanceTo(д.тыСтоял) > 3.0;
    }

    @Override
    public String doing() {
        return (this.шаг == null ? "" : this.шаг.name().toLowerCase()) + (String)(this.делать.isEmpty() ? "" : " " + String.valueOf(this.делать)) + (String)(this.доспехи.isEmpty() ? "" : " " + String.valueOf(this.доспехи)) + (String)(this.ставит == null ? "" : ", верстак: " + this.ставит.name().toLowerCase());
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        ServerWorld мир;
        block6: {
            block5: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block5;
                мир = (ServerWorld)world;
                if (ДеревянныеВещи.добыча() && !who.ordered() && !who.isSleeping() && !who.isTouchingWater() && !who.вОбмороке() && (!who.злится() || who.злитсяЗаПечку()) && who.дрова() == null) break block6;
            }
            return false;
        }
        Task сейчас = who.tasks().current();
        if (!(сейчас == null || сейчас instanceof NothingToDo || сейчас instanceof HomeIdle || сейчас instanceof УВхода)) {
            return false;
        }
        if (who.age % 40 != 0) {
            return false;
        }
        this.решено = this.решить(who, мир);
        return this.решено != null;
    }

    private Шаг решить(BoryaEntity who, ServerWorld мир) {
        МешокБори мешок;
        BlockPos сКамнем;
        BlockPos p2;
        Iterator<ДеревянныеВещи.Заказ> железный2;
        BlockPos уличный;
        ЗапасДерева з = who.запасДерева();
        HomeMemory.Дом дом = who.дом().дом();
        List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.нужны(who);
        this.делать.clear();
        this.сундук = null;
        this.вещь = null;
        this.ступень = null;
        this.верстак = null;
        this.камняНадо = 0;
        this.доспехи.clear();
        this.печка = null;
        this.железаНадо = 0;
        ЖелезныеВещи.Расклад жр = null;
        if (ЖелезныеВещи.делает()) {
            who.запасЖелеза().пересчитать();
            жр = who.запасЖелеза().расклад(who, мир);
            Шаг срочно = this.железоСрочно(who, мир);
            if (срочно != null) {
                return срочно;
            }
        }
        if ((уличный = з.уличныйВерстак()) != null) {
            if (!мир.canSetBlock(уличный) || !мир.getBlockState(уличный).isOf(Blocks.CRAFTING_TABLE)) {
                з.уличныйВерстак(null);
            } else if ((дом == null || ДелаетВещи.верстакДома(who, мир, дом, уличный)) && уличный.getSquaredDistance((Vec3i)who.getBlockPos()) <= 1024.0) {
                this.верстак = уличный;
                return Шаг.УЛИЧНЫЙ;
            }
        }
        if (дом == null && ДеревянныеВещи.тыРядом(who) == null) {
            return null;
        }
        ДеревянныеВещи.Дерево вМешке = ДеревянныеВещи.вМешке(who);
        if (нужны.isEmpty()) {
            Шаг шаг = жр == null ? null : this.железо(who, мир, жр, дом);
            if (шаг != null) {
                return шаг;
            }
            if (жр != null && !жр.доспехиСейчас.isEmpty()) {
                this.доспехи.addAll(жр.доспехиСейчас);
                return this.дерево(who, мир, з, дом, вМешке);
            }
            if (!ДеревянныеВещи.наборПолон(who)) {
                return вМешке.вДосках() >= ДеревянныеВещи.досокНаНабор(who) ? Шаг.НАБОР : this.дерево(who, мир, з, дом, вМешке);
            }
            if (дом != null && who.запасБлоков().уСвоегоДома(who) && ДелаетВещи.лишнееДерево(who) > 0) {
                this.сундук = ДеревянныеВещи.сундукКуда(who, мир, ДеревянныеВещи::дерево);
                return this.сундук != null ? Шаг.ЛИШНЕЕ : null;
            }
            return жр == null ? null : this.железоПотом(who, мир, жр, дом);
        }
        if (дом != null) {
            Iterator<ДеревянныеВещи.Заказ> iterator = нужны.iterator();
            while (iterator.hasNext()) {
                ДеревянныеВещи.Заказ з1 = iterator.next();
                ДеревянныеВещи.Вещь в = з1.вещь();
                List<ItemStack> мои = ДеревянныеВещи.мои(who, в);
                for (BlockPos ящикПоз : ДеревянныеВещи.складыДома(who, мир)) {
                    Inventory ящик = ChestKnowledge.remembered(who, мир, ящикПоз);
                    if (ящик == null || ДеревянныеВещи.готоваяВ(ящик, в, мои, з1.ступень()).isEmpty()) continue;
                    this.сундук = ящикПоз;
                    this.вещь = в;
                    this.ступень = з1.ступень();
                    return Шаг.ГОТОВОЕ;
                }
            }
        }
        Шаг шаг2 = жр == null ? null : this.железо(who, мир, жр, дом);
        if (шаг2 != null) {
            return шаг2;
        }
        int камняУНего = ДеревянныеВещи.камняУНего(who);
        int камняНаВсе = ДеревянныеВещи.камняНа(ДеревянныеВещи.каменные(нужны));
        if (дом != null && камняНаВсе > камняУНего && (сКамнем = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::камень)) != null && (who.bag()) instanceof МешокБори && (мешок = (МешокБори)who.bag()).canInsert(new ItemStack((ItemConvertible)Items.COBBLESTONE))) {
            this.сундук = сКамнем;
            this.камняНадо = камняНаВсе - камняУНего;
            return Шаг.КАМЕНЬ;
        }
        List<ДеревянныеВещи.Заказ> ждутЕщё = ДеревянныеВещи.ждутКамня(нужны, камняУНего);
        if (!ждутЕщё.isEmpty() && дом != null && з.лесенка() != null && who.getBlockPos().getSquaredDistance((Vec3i)з.лесенка()) < 256.0 && Кирка.ступеньКирки() >= 1 && who.естьКирка() && ЗапасБлоков.днём(мир) && !Sleep.тыЛёг(мир, who) && who.meters().value("энергия") >= 5.0) {
            this.камняНадо = ДеревянныеВещи.камняНа(ждутЕщё);
            return Шаг.КОПАТЬ_КАМЕНЬ;
        }
        this.делать.addAll(ДеревянныеВещи.сделаетИз(who, мир, нужны, камняУНего));
        if (жр != null) {
            this.доспехи.addAll(жр.доспехиСейчас);
        }
        if (!this.пусто()) {
            return this.дерево(who, мир, з, дом, вМешке);
        }
        List<ДеревянныеВещи.Заказ> ждут = ДеревянныеВещи.ждутКамня(нужны, камняУНего);
        if (!ждут.isEmpty()) {
            boolean сам = ДеревянныеВещи.добудетСам(who, мир, ДеревянныеВещи.Ступень.КАМЕНЬ);
            if (!сам && !з.камняПросил() && ДеревянныеВещи.тыРядом(who) != null) {
                return Шаг.КАМЕНЬ_ДАЙ;
            }
            if (дом != null && сам && who.естьКирка() && ЗапасБлоков.днём(мир) && !Wood.дождь(мир, who) && !Sleep.тыЛёг(мир, who) && who.meters().value("энергия") >= 5.0) {
                this.камняНадо = ДеревянныеВещи.камняНа(ждут);
                return Шаг.КОПАТЬ_КАМЕНЬ;
            }
            if (!ДеревянныеВещи.наборПолон(who)) {
                return вМешке.вДосках() >= ДеревянныеВещи.досокНаНабор(who) ? Шаг.НАБОР : this.дерево(who, мир, з, дом, вМешке);
            }
            return жр == null ? null : this.железоПотом(who, мир, жр, дом);
        }
        return жр == null ? null : this.железоПотом(who, мир, жр, дом);
    }

    private Шаг дерево(BoryaEntity who, ServerWorld мир, ЗапасДерева з, HomeMemory.Дом дом, ДеревянныеВещи.Дерево вМешке) {
        BlockPos рядом = ДелаетВещи.верстакДома(who, мир, дом);
        boolean верстакЕсть = рядом != null || ДеревянныеВещи.верстакВМешке(who);
        ДеревянныеВещи.Дерево всего = дом == null ? вМешке : вМешке.плюс(ДеревянныеВещи.вСундуках(who, мир));
        int набор = this.пусто() ? ДеревянныеВещи.досокНаНабор(who) : 0;
        int надо = ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), всего.палок()) + набор + this.досокСверх();
        if (всего.вДосках() >= надо) {
            if (вМешке.вДосках() < ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), вМешке.палок()) + набор + this.досокСверх()) {
                this.сундук = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::дерево);
                return this.сундук != null ? Шаг.ДЕРЕВО : null;
            }
            if (this.пусто()) {
                return Шаг.НАБОР;
            }
            if (рядом != null) {
                this.верстак = рядом;
                return Шаг.ДЕЛАЕТ;
            }
            return Шаг.ВЕРСТАК;
        }
        if (з.деревьевНет(мир)) {
            return !з.просилДерево() && ДеревянныеВещи.тыРядом(who) != null ? Шаг.ПРОСИТ : null;
        }
        if (!ЗапасБлоков.днём(мир) || Wood.дождь(мир, who) || Sleep.тыЛёг(мир, who) || who.meters().value("энергия") < 5.0) {
            return null;
        }
        if (дом == null && ДеревянныеВещи.тыРядом(who) == null) {
            return null;
        }
        return Шаг.ПОХОД;
    }

    private static BlockPos верстакДома(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
        return ДеревянныеВещи.верстакРядом(мир, дом == null ? who.getBlockPos() : BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z()));
    }

    private static int лишнееДерево(BoryaEntity who) {
        ДеревянныеВещи.Дерево д = ДеревянныеВещи.вМешке(who);
        int держит = ДеревянныеВещи.наборСДосками() ? Math.min(д.досок(), 3) : 0;
        return Math.max(0, д.вДосках() - держит);
    }

    private static boolean верстакДома(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом, BlockPos кроме) {
        BlockPos центр = BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z());
        BlockPos в = ДеревянныеВещи.верстакРядом(мир, центр);
        return в != null && !в.equals(кроме) && BoryaBed.вДоме(дом, в);
    }

    @Override
    public void begin(BoryaEntity who) {
        this.шаг = this.решено;
        this.решено = null;
        this.workWorld = who.getWorld();
        this.workRevision = who.interactionRevision();
        this.идтиНеРаньше = workWorld.getTime();
        this.кончил = false;
        this.мастерская = null;
        this.временный = false;
        this.ставит = this.шаг == Шаг.ВЕРСТАК || this.шаг == Шаг.ПЕЧКА ? Ставит.СДЕЛАТЬ : null;
        who.запасЖелеза().ставитПечку = this.ставитПечку = this.шаг == Шаг.ПЕЧКА;
        this.плавильня = this.шаг == Шаг.ПЛАВИТ && this.печка != null ? new Плавильня(this.печка) : null;
        this.просилВернуть = false;
        this.сказалСломал = false;
        this.куда = null;
        this.уТебя = false;
        this.ты = null;
        this.trip = -1;
        this.послан = null;
        this.неВышло = 0;
        this.шагС = who.getWorld().getTime();
        this.уСундука = false;
        this.открыт = null;
        this.переложил = false;
        this.паузаДо = 0L;
        PlayerEntity тыТут = who.дом().дом() == null ? ДеревянныеВещи.тыРядом(who) : null;
        this.тыСтоял = тыТут == null ? null : тыТут.getPos();
        McFriend.LOGGER.info("Боря: добыча — {} {}{}{}", new Object[]{this.шаг, this.делать, this.доспехи.isEmpty() ? "" : " " + String.valueOf(this.доспехи), this.шаг == Шаг.КАМЕНЬ ? " (камня взять " + this.камняНадо + ")" : ""});
        if (this.шаг == Шаг.ДЕЛАЕТ && this.верстак != null) {
            this.мастерская = new Мастерская(this.верстак, this.очередь());
        }
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || workWorld == null || who.getWorld() != workWorld
                || who.interactionRevision() != workRevision || !who.isAlive()
                || (this.ты != null && !Threat.validCompanionRecipient(who, this.ты, -1.0));
    }

    @Override
    public void end(BoryaEntity who) {
        ServerWorld мир;
        World world;
        World world2;
        if (this.мастерская != null) {
            this.мастерская.бросить(who);
        }
        if (this.плавильня != null) {
            this.плавильня.бросить(who);
            this.плавильня = null;
        }
        who.запасЖелеза().ставитПечку = false;
        if (this.открыт != null) {
            this.открыт.close();
            this.открыт = null;
        }
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.trip = -1;
        who.вплавь(false);
        ЗапасДерева з = who.запасДерева();
        if (з.ждётОтвета() || this.ставит == Ставит.ЖДЁТ_ПОКАЗ) {
            з.вопрос = "";
            з.ответ = "";
            з.показКончен();
            if (this.ставит == Ставит.ЖДЁТ_ПОКАЗ) {
                this.показ(this.ты, false);
            }
        }
        if (this.временный && this.верстак != null && who.getWorld() == workWorld && (world = who.getWorld()) instanceof ServerWorld && (мир = (ServerWorld)world).getBlockState(this.верстак).isOf(Blocks.CRAFTING_TABLE)) {
            if (this.верстак.getSquaredDistance((Position)who.getPos()) <= 25.0) {
                ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
            } else {
                з.уличныйВерстак(this.верстак);
            }
        }
        this.временный = false;
        this.мастерская = null;
        this.шаг = null;
        this.тыСтоял = null;
        this.ты = null;
        this.workWorld = null;
    }

    @Override
    public void tick(BoryaEntity who) {
        ServerWorld мир;
        block22: {
            block21: {
                World world = who.getWorld();
                if (!(world instanceof ServerWorld)) break block21;
                мир = (ServerWorld)world;
                if (this.шаг != null && !done(who) && мир == workWorld) break block22;
            }
            this.кончил = true;
            return;
        }
        long сейчас = мир.getTime();
        if (this.ты != null && (!Threat.present(who, this.ты) || this.ты.isSpectator() || !who.мой(this.ты))) {
            this.кончил = true;
            return;
        }
        if (who.отвечает()) {
            return;
        }
        switch (this.шаг.ordinal()) {
            case 0: 
            case 1: 
            case 4: 
            case 8: 
            case 12: 
            case 13: {
                this.уСундука(who, мир, сейчас);
                break;
            }
            case 2: 
            case 15: {
                this.верстак(who, мир, сейчас);
                break;
            }
            case 16: {
                this.плавит(who, мир);
                break;
            }
            case 14: {
                this.попросить(who, мир, сейчас, Lines.ЖЕЛЕЗО_ДАЙ, who.запасЖелеза()::попросил, "железо");
                break;
            }
            case 20: {
                this.попросить(who, мир, сейчас, Lines.ПЕЧКА_КАМЕНЬ_ДАЙ, who.запасЖелеза()::попросилКамень, "булыжник на печку");
                break;
            }
            case 17: {
                this.верни(who, мир, сейчас);
                break;
            }
            case 18: {
                this.подобрать(who, мир, сейчас);
                break;
            }
            case 19: {
                this.уличнаяПечка(who, мир, сейчас);
                break;
            }
            case 3: {
                this.делает(who, мир);
                break;
            }
            case 5: {
                this.поход(who, мир);
                break;
            }
            case 6: {
                this.просит(who, мир, сейчас);
                break;
            }
            case 7: {
                this.уличный(who, мир, сейчас);
                break;
            }
            case 9: {
                this.проситКамень(who, мир, сейчас);
                break;
            }
            case 11: {
                who.запасДерева().копатьКамня(this.камняНадо);
                McFriend.LOGGER.info("Боря: добыча — камня не хватает на {}: иду копать себе {} камня", ДеревянныеВещи.ждутКамня(ДеревянныеВещи.нужны(who), ДеревянныеВещи.камняУНего(who)), this.камняНадо);
                this.кончил = true;
                break;
            }
            case 10: {
                boolean полон = ДеревянныеВещи.собратьНабор(who, мир);
                McFriend.LOGGER.info("Боря: добыча — набор с собой {}: верстак {}, палок {}, досок {}", new Object[]{полон ? "собран" : "собран не весь", ДеревянныеВещи.верстакВМешке(who), Box.count(who.bag(), ДеревянныеВещи::палка), Box.count(who.bag(), ДеревянныеВещи::доска)});
                this.кончил = true;
            }
        }
    }

    private void уСундука(BoryaEntity who, ServerWorld мир, long сейчас) {
        if (!BehaviorMining.canChange(мир, this.сундук) || !Лишнее.цел(мир,this.сундук)) {
            this.кончил = true;
            return;
        }
        if (!this.уСундука) {
            if (!this.подойти(who, мир, this.сундук, 1.8)) {
                if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
                    McFriend.LOGGER.info("Боря: добыча — до сундука {} не дошёл", this.сундук.toShortString());
                    this.кончил = true;
                }
                return;
            }
            who.stop();
            this.trip = -1;
            this.открыт = ContainerVisit.openHome(мир, this.сундук, who);
            if (this.открыт == null) { this.кончил = true; return; }
            Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
            this.уСундука = true;
            this.паузаДо = сейчас + 10L;
            return;
        }
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.сундук));
        if (сейчас < this.паузаДо) {
            return;
        }
        if (!this.переложил) {
            if(this.открыт==null){this.кончил=true;return;}
            if(this.открыт.modded())workModStock(who,мир,this.открыт);
            else {
                Inventory ящик=this.открыт.inventory(who);
                if(ящик==null){this.кончил=true;return;}
                switch (this.шаг.ordinal()) {
                    case 0: {
                        this.взятьГотовое(who, ящик);
                        break;
                    }
                    case 1: {
                        this.взятьДерево(who, ящик);
                        break;
                    }
                    case 4: {
                        this.положитьДерево(who, ящик);
                        break;
                    }
                    case 8: {
                        this.взятьКамень(who, ящик);
                        break;
                    }
                    case 12: {
                        this.взятьЖелезо(who, ящик);
                        break;
                    }
                    case 13: {
                        this.взятьТопливо(who, ящик);
                        break;
                    }
                }
                ящик.markDirty();
            }
            who.swingHand(Hand.MAIN_HAND);
            this.переложил = true;
            this.паузаДо = сейчас + 10L;
            return;
        }
        if (this.открыт != null) this.открыт.close();
        this.открыт = null;
        this.кончил = true;
    }

    private void workModStock(BoryaEntity who,ServerWorld world,ContainerVisit visit) {
        switch(this.шаг) {
            case ГОТОВОЕ -> {
                Inventory snapshot=visit.observation(who);
                if(snapshot==null)return;
                ItemStack selected=ДеревянныеВещи.готоваяВ(snapshot,this.вещь,ДеревянныеВещи.мои(who,this.вещь),this.ступень);
                if(!selected.isEmpty())visit.moveToBag(who,s->ItemStack.areItemsAndComponentsEqual(s,selected),1);
            }
            case ДЕРЕВО -> {
                boolean table=верстакДома(who,world,who.дом().дом())!=null||ДеревянныеВещи.верстакВМешке(who);
                for(int i=0;i<256;i++){
                    var wood=ДеревянныеВещи.вМешке(who);
                    int need=ДеревянныеВещи.досокНа(this.делать,!table&&!this.пусто(),wood.палок())
                            +(this.пусто()?ДеревянныеВещи.досокНаНабор(who):0)+this.досокСверх();
                    if(wood.вДосках()>=need||visit.moveToBag(who,ДеревянныеВещи::дерево,1)==0)break;
                }
            }
            case ЛИШНЕЕ -> {
                int sticks=ДеревянныеВещи.наборНужен()?2:0, boards=ДеревянныеВещи.наборСДосками()?3:0;
                visit.moveFromBag(who,ДеревянныеВещи::бревно,Integer.MAX_VALUE);
                visit.moveFromBag(who,ДеревянныеВещи::доска,Math.max(0,Box.count(who.bag(),ДеревянныеВещи::доска)-boards));
                visit.moveFromBag(who,ДеревянныеВещи::палка,Math.max(0,Box.count(who.bag(),ДеревянныеВещи::палка)-sticks));
            }
            case КАМЕНЬ -> visit.moveToBag(who,ДеревянныеВещи::камень,this.камняНадо);
            case ЖЕЛЕЗО -> {
                int ingots=visit.moveToBag(who,ЖелезныеВещи::слиток,this.железаНадо);
                visit.moveToBag(who,ЖелезныеВещи::сырьё,this.железаНадо-ingots);
                visit.moveToBag(who,ЖелезныеВещи::уголь,ЖелезныеВещи.угляНа(ЖелезныеВещи.сырьяУНего(who))-ЖелезныеВещи.угляУНего(who));
                who.запасЖелеза().пересчитать();
            }
            case ТОПЛИВО -> {
                visit.moveToBag(who,ЖелезныеВещи::уголь,ЖелезныеВещи.угляНа(this.железаНадо)-ЖелезныеВещи.угляУНего(who));
                if(ЖелезныеВещи.угляУНего(who)<=0)for(int i=0;i<256;i++){
                    if(ДеревянныеВещи.вМешке(who).вДосках()>=ЖелезныеВещи.досокНаПлавку(this.железаНадо)
                            ||visit.moveToBag(who,st->ДеревянныеВещи.бревно(st)||ДеревянныеВещи.доска(st),1)==0)break;
                }
            }
            default -> {}
        }
    }

    private void взятьГотовое(BoryaEntity who, Inventory ящик) {
        ItemStack готовая = ДеревянныеВещи.готоваяВ(ящик, this.вещь, ДеревянныеВещи.мои(who, this.вещь), this.ступень);
        if (готовая.isEmpty()) {
            return;
        }
        ItemStack взял = готовая.split(1);
        ItemStack остаток = who.stow(взял);
        if (!остаток.isEmpty()) {
            готовая.increment(остаток.getCount());
            return;
        }
        McFriend.LOGGER.info("Боря: добыча — взял из сундука {}", взял.getItem());
    }

    private void взятьДерево(BoryaEntity who, Inventory ящик) {
        boolean верстакЕсть = ДелаетВещи.верстакДома(who, (ServerWorld)who.getWorld(), who.дом().дом()) != null || ДеревянныеВещи.верстакВМешке(who);
        int взял = 0;
        while (ДеревянныеВещи.вМешке(who).вДосках() < ДеревянныеВещи.досокНа(this.делать, !верстакЕсть && !this.пусто(), ДеревянныеВещи.вМешке(who).палок()) + (this.пусто() ? ДеревянныеВещи.досокНаНабор(who) : 0) + this.досокСверх()) {
            int было = взял;
            for (int i = 0; i < ящик.size(); ++i) {
                ItemStack s = ящик.getStack(i);
                if (!ДеревянныеВещи.дерево(s)) continue;
                ItemStack одно = s.split(1);
                ItemStack остаток = who.stow(одно);
                if (!остаток.isEmpty()) {
                    s.increment(остаток.getCount());
                    continue;
                }
                ++взял;
                break;
            }
            if (взял != было) continue;
            break;
        }
        McFriend.LOGGER.info("Боря: добыча — взял из сундука дерева {} шт., в мешке {}", взял, ДеревянныеВещи.вМешке(who));
    }

    private void положитьДерево(BoryaEntity who, Inventory ящик) {
        int палокОставить = ДеревянныеВещи.наборНужен() ? 2 : 0;
        int досокОставить = ДеревянныеВещи.наборСДосками() ? 3 : 0;
        int сколько = Box.move(who.bag(), ящик, ДеревянныеВещи::бревно, Integer.MAX_VALUE);
        сколько += Box.move(who.bag(), ящик, ДеревянныеВещи::доска, Math.max(0, Box.count(who.bag(), ДеревянныеВещи::доска) - досокОставить));
        McFriend.LOGGER.info("Боря: добыча — положил в сундук дерева {} шт.", (сколько += Box.move(who.bag(), ящик, ДеревянныеВещи::палка, Math.max(0, Box.count(who.bag(), ДеревянныеВещи::палка) - палокОставить))));
    }

    private void взятьКамень(BoryaEntity who, Inventory ящик) {
        int взял = 0;
        for (int i = 0; i < ящик.size() && взял < this.камняНадо; ++i) {
            ItemStack s = ящик.getStack(i);
            if (!ДеревянныеВещи.камень(s)) continue;
            int n = Math.min(s.getCount(), this.камняНадо - взял);
            ItemStack остаток = who.stow(s.split(n));
            взял += n - остаток.getCount();
            if (остаток.isEmpty()) continue;
            s.increment(остаток.getCount());
            break;
        }
        McFriend.LOGGER.info("Боря: добыча — взял из сундука камня {} (нужно было {}), у меня {}", new Object[]{взял, this.камняНадо, ДеревянныеВещи.камняУНего(who)});
    }

    private void верстак(BoryaEntity who, ServerWorld мир, long сейчас) {
        ЗапасДерева з = who.запасДерева();
        HomeMemory.Дом дом = who.дом().дом();
        switch (this.ставит.ordinal()) {
            case 0: {
                if (this.ставитПечку ? !Печка.вМешке(who) && !Печка.сделать(who, мир) : !ДеревянныеВещи.верстакВМешке(who) && !ДеревянныеВещи.сделатьВерстак(who, мир)) {
                    McFriend.LOGGER.info("Боря: добыча — {}", (this.ставитПечку ? "на печку не хватило булыжника" : "на верстак не хватило досок"));
                    this.кончил = true;
                    return;
                }
                this.ставит = Ставит.РЕШИТЬ;
                break;
            }
            case 1: {
                if (дом == null) {
                    this.куда = ДеревянныеВещи.гдеПоставить(мир, who, who.getBlockPos());
                    this.временный = true;
                    this.ставит = Ставит.ПОСТАВИТЬ;
                } else {
                    this.ты = ДеревянныеВещи.тыРядом(who);
                    if (this.ты != null) {
                        this.ставит = Ставит.К_ТЕБЕ;
                        this.шагС = сейчас;
                    } else {
                        this.куда = this.наУлице(who, мир, дом);
                        this.ставит = Ставит.ИДТИ;
                        this.шагС = сейчас;
                    }
                }
                if (this.ставит == Ставит.К_ТЕБЕ || this.куда != null) break;
                McFriend.LOGGER.info("Боря: добыча — некуда поставить верстак");
                this.кончил = true;
                break;
            }
            case 2: {
                if (this.ты == null || !this.ты.isAlive() || (double)this.ты.distanceTo((Entity)who) > 32.0) {
                    this.ставит = Ставит.РЕШИТЬ;
                    this.ты = null;
                    this.куда = this.наУлице(who, мир, дом);
                    Ставит ставит = this.ставит = this.куда != null ? Ставит.ИДТИ : Ставит.РЕШИТЬ;
                    if (this.куда == null) {
                        this.кончил = true;
                    }
                    return;
                }
                if (!this.подойти(who, мир, this.ты.getBlockPos(), 3.5)) {
                    if (сейчас - this.шагС > 1200L) {
                        this.кончил = true;
                    }
                    return;
                }
                who.stop();
                this.trip = -1;
                з.вопрос = "верстак";
                з.ответ = "";
                this.ждётДо = сейчас + 1200L;
                Remark.сказать(who, this.ставитПечку ? Lines.ПЕЧКА_ГДЕ : Lines.ВЕРСТАК_ГДЕ, this);
                McFriend.LOGGER.info("Боря: добыча — спрашиваю, где поставить {}", (this.ставитПечку ? "печку" : "верстак"));
                this.ставит = Ставит.ЖДЁТ_ОТВЕТ;
                break;
            }
            case 3: {
                if (this.ты != null) {
                    Gaze.глазами(who, this.ты.getEyePos());
                }
                if ("покажу".equals(з.ответ) && this.ты != null) {
                    з.вопрос = "";
                    з.ответ = "";
                    з.ждатьПоказа(this.ты.getUuid());
                    this.показ(this.ты, true);
                    this.ждётДо = сейчас + 1200L;
                    who.ответить(this.ставитПечку ? Lines.ПЕЧКА_ПОКАЖУ : Lines.ВЕРСТАК_ПОКАЖУ, this.ты);
                    this.ты.sendMessage((Text)Text.translatable((String)(this.ставитПечку ? "mcfriend.furnace.show" : "mcfriend.table.show")), true);
                    this.ставит = Ставит.ЖДЁТ_ПОКАЗ;
                    McFriend.LOGGER.info("Боря: добыча — «Сейчас покажу»: жду твой щелчок по блоку");
                    return;
                }
                boolean где = "где хочешь".equals(з.ответ);
                if (!где && сейчас <= this.ждётДо) break;
                з.вопрос = "";
                з.ответ = "";
                if (где && this.ты != null) {
                    who.ответить(this.ставитПечку ? Lines.ПЕЧКА_ГДЕ_ХОЧЕШЬ : Lines.ВЕРСТАК_ГДЕ_ХОЧЕШЬ, this.ты);
                }
                this.куда = this.уСебя(who, мир, дом);
                this.уТебя = this.ты != null;
                this.ставит = this.куда != null ? Ставит.ИДТИ : Ставит.РЕШИТЬ;
                this.шагС = сейчас;
                McFriend.LOGGER.info("Боря: добыча — {}: ставлю у себя {}", (где ? "«Ставь где хочешь»" : "ответа нет"), this.куда);
                if (this.куда != null) break;
                this.кончил = true;
                break;
            }
            case 4: {
                BlockPos показано = з.показано();
                if (this.ты != null) {
                    Gaze.глазами(who, this.ты.getEyePos());
                }
                if (показано != null) {
                    з.показКончен();
                    this.показ(this.ты, false);
                    this.куда = показано;
                    this.уТебя = true;
                    this.ставит = Ставит.ИДТИ;
                    this.шагС = сейчас;
                    McFriend.LOGGER.info("Боря: добыча — ты показал место верстаку {}", показано.toShortString());
                    break;
                }
                if (сейчас <= this.ждётДо) break;
                з.показКончен();
                this.показ(this.ты, false);
                this.куда = this.уСебя(who, мир, дом);
                this.уТебя = this.ты != null;
                this.ставит = this.куда != null ? Ставит.ИДТИ : Ставит.РЕШИТЬ;
                this.шагС = сейчас;
                if (this.куда != null) break;
                this.кончил = true;
                break;
            }
            case 5: {
                if (this.подойти(who, мир, this.куда, 2.5)) {
                    who.stop();
                    this.trip = -1;
                    this.ставит = Ставит.ПОСТАВИТЬ;
                    break;
                }
                if (сейчас - this.шагС <= 1200L && this.неВышло < 3) break;
                McFriend.LOGGER.info("Боря: добыча — до места верстака {} не дошёл", this.куда.toShortString());
                this.кончил = true;
                break;
            }
            case 6: {
                if (this.куда == null || !ДеревянныеВещи.можноПоставить(мир, who, this.куда)) {
                    this.куда = ДеревянныеВещи.гдеПоставить(мир, who, this.куда != null ? this.куда : who.getBlockPos());
                }
                Gaze.глазами(who, this.куда == null ? who.getEyePos() : Vec3d.ofCenter((Vec3i)this.куда));
                if (this.ставитПечку) {
                    if (this.куда == null || !Печка.поставить(who, мир, this.куда)) {
                        McFriend.LOGGER.info("Боря: добыча — печку поставить не вышло");
                        this.кончил = true;
                        return;
                    }
                    who.запасЖелеза().печка(this.куда, дом != null && !BoryaBed.вДоме(дом, this.куда));
                    McFriend.LOGGER.info("Боря: добыча — поставил печку {}{}", this.куда.toShortString(), (who.запасЖелеза().уличная() ? " на улице" : ""));
                    if (this.уТебя && this.ты != null && (double)this.ты.distanceTo((Entity)who) <= 16.0) {
                        who.ответить(Lines.ПЕЧКА_ПОСТАВИЛ, this.ты);
                    }
                    this.кончил = true;
                    return;
                }
                if (this.куда == null || !ДеревянныеВещи.поставитьВерстак(who, мир, this.куда)) {
                    McFriend.LOGGER.info("Боря: добыча — верстак поставить не вышло");
                    this.кончил = true;
                    return;
                }
                this.верстак = this.куда;
                McFriend.LOGGER.info("Боря: добыча — поставил верстак {}{}", this.куда.toShortString(), (this.временный ? " на время" : ""));
                if (дом != null && !BoryaBed.вДоме(дом, this.куда)) {
                    з.уличныйВерстак(this.куда);
                }
                if (!this.временный && this.уТебя && this.ты != null && (double)this.ты.distanceTo((Entity)who) <= 16.0) {
                    who.ответить(Lines.ВЕРСТАК_ПОСТАВИЛ, this.ты);
                }
                this.шаг = Шаг.ДЕЛАЕТ;
                this.мастерская = new Мастерская(this.верстак, this.очередь());
            }
        }
    }

    private void показ(PlayerEntity ты, boolean on) {
        ServerPlayerEntity игрок;
        if (ты instanceof ServerPlayerEntity && ServerPlayNetworking.canSend((ServerPlayerEntity)(игрок = (ServerPlayerEntity)ты), ВерстакПоказ.TYPE)) {
            ServerPlayNetworking.send((ServerPlayerEntity)игрок, (CustomPayload)new ВерстакПоказ(on, this.ставитПечку));
        }
    }

    private BlockPos уСебя(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
        BlockPos у;
        BlockPos кровать = who.кровать().где();
        if (кровать != null && (у = ДеревянныеВещи.гдеПоставить(мир, who, кровать)) != null && (дом == null || BoryaBed.вДоме(дом, у))) {
            return у;
        }
        return ДеревянныеВещи.гдеПоставить(мир, who, who.getBlockPos());
    }

    private BlockPos наУлице(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом) {
        if (дом == null) {
            return ДеревянныеВещи.гдеПоставить(мир, who, who.getBlockPos());
        }
        BlockPos лучшее = null;
        double лучше = Double.MAX_VALUE;
        int cx = (int)Math.floor(дом.x());
        int cz = (int)Math.floor(дом.z());
        for (int dx = -16; dx <= 16; ++dx) {
            for (int dz = -16; dz <= 16; ++dz) {
                double отКрая = ЗапасБлоков.отКраяДома(дом, (double)(cx + dx) + 0.5, (double)(cz + dz) + 0.5);
                if (отКрая < 2.0 || отКрая > 6.0) continue;
                for (int y = дом.низ() - 2; y <= дом.низ() + 2; ++y) {
                    BlockPos p = new BlockPos(cx + dx, y, cz + dz);
                    double д = p.getSquaredDistance((Position)who.getPos());
                    if (!(д < лучше) || BoryaBed.вДоме(дом, p) || !ДеревянныеВещи.можноПоставить(мир, who, p) || !мир.isSkyVisible(p)) continue;
                    лучше = д;
                    лучшее = p.toImmutable();
                }
            }
        }
        return лучшее;
    }

    public static ActionResult щелчок(PlayerEntity игрок, World level, Hand рука, BlockHitResult куда) {
        ServerWorld мир;
        block6: {
            block5: {
                if (level.isClient() || !(level instanceof ServerWorld)) break block5;
                мир = (ServerWorld)level;
                if (рука == Hand.MAIN_HAND) break block6;
            }
            return ActionResult.PASS;
        }
        for (BoryaEntity б : мир.getNonSpectatingEntities(BoryaEntity.class, игрок.getBoundingBox().expand(64.0))) {
            BlockPos клетка;
            if (!net.donila.friend.net.BoryaAccess.owns(игрок, б) || !б.запасДерева().ждётПоказа(игрок.getUuid())) continue;
            BlockPos blockPos = клетка = мир.getBlockState(куда.getBlockPos()).isReplaceable() ? куда.getBlockPos() : куда.getBlockPos().offset(куда.getSide());
            if (!net.donila.friend.net.BoryaAccess.canModify(мир, игрок.getUuid(), клетка) || !ДеревянныеВещи.можноПоставить(мир, б, клетка)) {
                игрок.sendMessage((Text)Text.translatable((String)(б.запасЖелеза().ставитПечку ? "mcfriend.furnace.cant" : "mcfriend.table.cant")), true);
                return ActionResult.SUCCESS;
            }
            б.запасДерева().показал(клетка);
            игрок.sendMessage((Text)Text.translatable((String)(б.запасЖелеза().ставитПечку ? "mcfriend.furnace.shown" : "mcfriend.table.shown")), true);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    private boolean пусто() {
        return this.делать.isEmpty() && this.доспехи.isEmpty();
    }

    private int досокСверх() {
        return this.доспехи.stream().mapToInt(ЖелезныеВещи.Доспех::досокСверх).sum();
    }

    private List<ДеревянныеВещи.Изделие> очередь() {
        ArrayList<ДеревянныеВещи.Изделие> всё = new ArrayList<ДеревянныеВещи.Изделие>();
        for (ДеревянныеВещи.Заказ з : this.делать) {
            if (з.вещь() == ДеревянныеВещи.Вещь.ЛОПАТА || з.вещь() == ДеревянныеВещи.Вещь.МОТЫГА) continue;
            всё.add(з);
        }
        всё.addAll(this.доспехи);
        for (ДеревянныеВещи.Заказ з : this.делать) {
            if (з.вещь() != ДеревянныеВещи.Вещь.ЛОПАТА && з.вещь() != ДеревянныеВещи.Вещь.МОТЫГА) continue;
            всё.add(з);
        }
        return всё;
    }

    private Шаг железоСрочно(BoryaEntity who, ServerWorld мир) {
        PlayerEntity кто;
        ЗапасЖелеза ж = who.запасЖелеза();
        if (ж.долг() > 0 && (кто = ж.должник(мир)) != null && кто.isAlive() && (double)кто.distanceTo((Entity)who) <= 16.0 && who.canSee((Entity)кто)) {
            return Шаг.ВЕРНИ;
        }
        BlockPos сломана = ж.сломана();
        return сломана != null && мир.canSetBlock(сломана) && сломана.getSquaredDistance((Vec3i)who.getBlockPos()) <= 2304.0 ? Шаг.ПОДОБРАТЬ : null;
    }

    private static boolean топливо(ItemStack s) {
        return ЖелезныеВещи.уголь(s) || ДеревянныеВещи.бревно(s) || ДеревянныеВещи.доска(s);
    }

    private static boolean подДождём(BoryaEntity who, ServerWorld мир, HomeMemory.Дом дом, BlockPos печка) {
        return Wood.дождь(мир, who) && !BoryaBed.вДоме(дом, печка) && мир.isSkyVisible(печка.up());
    }

    static int плавить(ЖелезныеВещи.Расклад р) {
        return Math.min(Math.max(0, р.наЦель - р.слитков - р.вПечке), р.сырья);
    }

    private Шаг железо(BoryaEntity who, ServerWorld мир, ЖелезныеВещи.Расклад р, HomeMemory.Дом дом) {
        BlockPos с;
        if (дом == null) {
            return null;
        }
        int приНём = р.слитков + р.сырья + р.вПечке;
        if (р.вСундуках > 0 && приНём < р.наЦель && (с = ДеревянныеВещи.сундукС(who, мир, ЖелезныеВещи::железо)) != null) {
            this.сундук = с;
            this.железаНадо = р.наЦель - приНём;
            return Шаг.ЖЕЛЕЗО;
        }
        int плавить = ДелаетВещи.плавить(р);
        if (плавить <= 0) {
            return null;
        }
        BlockPos печка = Печка.выбрать(who, мир, BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z()));
        if (печка == null) {
            return this.печкуСтавить(who, мир);
        }
        if (ДелаетВещи.подДождём(who, мир, дом, печка)) {
            return null;
        }
        // Fuel is sought from known supplies, not from unseen furnace slots.
        if (!Печка.естьЧемТопить(who)) {
            BlockPos с2 = ДеревянныеВещи.сундукС(who, мир, ДелаетВещи::топливо);
            if (с2 != null) {
                this.сундук = с2;
                this.железаНадо = плавить;
                return Шаг.ТОПЛИВО;
            }
        }
        this.печка = печка;
        return Шаг.ПЛАВИТ;
    }

    private Шаг печкуСтавить(BoryaEntity who, ServerWorld мир) {
        if (Печка.вМешке(who) || ДеревянныеВещи.камняУНего(who) >= 8) {
            return Шаг.ПЕЧКА;
        }
        BlockPos сКамнем = ДеревянныеВещи.сундукС(who, мир, ДеревянныеВещи::камень);
        if (сКамнем != null) {
            this.сундук = сКамнем;
            this.камняНадо = 8 - ДеревянныеВещи.камняУНего(who);
            return Шаг.КАМЕНЬ;
        }
        PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
        return !who.запасЖелеза().просилКамень() && ты != null && who.canSee((Entity)ты) ? Шаг.ПЕЧКА_КАМЕНЬ : null;
    }

    private Шаг железоПотом(BoryaEntity who, ServerWorld мир, ЖелезныеВещи.Расклад р, HomeMemory.Дом дом) {
        PlayerEntity ты;
        BlockPos другая;
        BlockPos своя;
        AbstractFurnaceBlockEntity печь;
        ЗапасЖелеза ж = who.запасЖелеза();
        if (ж.плавит() != null && дом != null && мир.canSetBlock(ж.плавит()) && (печь = Печка.тут(мир, ж.плавит())) != null && !ДелаетВещи.подДождём(who, мир, дом, ж.плавит())) {
            // The companion remembers its own batch; check actual progress only upon returning.
            BlockPos с = !Печка.естьЧемТопить(who) ? ДеревянныеВещи.сундукС(who,мир,ДелаетВещи::топливо) : null;
            if(с!=null){this.сундук=с;this.железаНадо=Math.max(1,ж.моёВПечке());return Шаг.ТОПЛИВО;}
            this.печка=ж.плавит();
            return Шаг.ПЛАВИТ;
        }
        if (ж.уличная() && ж.плавит() == null && дом != null && мир.canSetBlock(своя = ж.печка()) && Печка.тут(мир, своя) != null && своя.getSquaredDistance((Vec3i)who.getBlockPos()) <= 1024.0 && (другая = Печка.свободнаяРядом(who,мир, BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z()), своя)) != null && BoryaBed.вДоме(дом, другая)) {
            this.печка = своя;
            return Шаг.УЛИЧНАЯ;
        }
        if (р.неХватает() > 0 && !ж.просил() && (ты = ДеревянныеВещи.тыРядом(who)) != null && who.canSee((Entity)ты)) {
            return Шаг.ЖЕЛЕЗО_ДАЙ;
        }
        return null;
    }

    private void плавит(BoryaEntity who, ServerWorld мир) {
        if (this.плавильня == null || this.плавильня.тик(who, мир, this)) {
            this.плавильня = null;
            who.запасЖелеза().проверить(who, мир);
            Шаг срочно = this.железоСрочно(who, мир);
            if (срочно != null) {
                this.шаг = срочно;
                this.просилВернуть = false;
                this.сказалСломал = false;
                this.шагС = мир.getTime();
                this.trip = -1;
                this.послан = null;
                this.неВышло = 0;
                McFriend.LOGGER.info("Боря: добыча — {} сразу, от печки", срочно);
                return;
            }
            this.кончил = true;
        }
    }

    private void попросить(BoryaEntity who, ServerWorld мир, long сейчас, Identifier вид, Runnable отметить, String что) {
        PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
        if (ты == null || !who.canSee((Entity)ты)) {
            this.кончил = true;
            return;
        }
        if (!this.подойти(who, мир, ты.getBlockPos(), 3.5)) {
            if (сейчас - this.шагС > 1200L) {
                this.кончил = true;
            }
            return;
        }
        who.stop();
        this.trip = -1;
        ЖелезныеВещи.Расклад р = вид.equals(Lines.ЖЕЛЕЗО_ДАЙ) ? ЖелезныеВещи.посчитать(who, мир) : null;
        who.ответить(вид, ты, р != null && р.всего() <= 0 ? Set.of("железа нет") : Set.of());
        отметить.run();
        McFriend.LOGGER.info("Боря: железо — попросил у тебя {}{}", что, р == null ? "" : ", своего железа " + р.всего() + ", нужно " + р.нужно);
        this.кончил = true;
    }

    private void верни(BoryaEntity who, ServerWorld мир, long сейчас) {
        ЗапасЖелеза ж = who.запасЖелеза();
        if (ж.долг() <= 0) {
            if (this.просилВернуть && this.ты != null) {
                who.ответить(Lines.ПЕЧКА_ВЕРНУЛ, this.ты);
                McFriend.LOGGER.info("Боря: железо — ты вернул, спасибо");
            }
            this.кончил = true;
            return;
        }
        PlayerEntity кто = ж.должник(мир);
        if (кто == null || !кто.isAlive()) {
            this.кончил = true;
            return;
        }
        if (!this.просилВернуть) {
            boolean рядом;
            boolean bl = рядом = (double)кто.distanceTo((Entity)who) <= 6.0 && who.canSee((Entity)кто);
            if (!рядом && !this.подойти(who, мир, кто.getBlockPos(), 3.5)) {
                if (сейчас - this.шагС > 1200L || (double)кто.distanceTo((Entity)who) > 32.0) {
                    this.кончил = true;
                }
                return;
            }
            who.stop();
            this.trip = -1;
            this.ты = кто;
            this.просилВернуть = true;
            this.ждётДо = сейчас + 200L;
            who.ответить(ж.фразаВерни(), кто);
            McFriend.LOGGER.info("Боря: железо — прошу вернуть: {} {}, жду {} с", new Object[]{ж.долг(), ж.долгЧто(), 10});
            return;
        }
        Gaze.глазами(who, кто.getEyePos());
        if (сейчас > this.ждётДо) {
            ServerPlayerEntity игрок;
            ж.наказать(who, мир, кто instanceof ServerPlayerEntity ? (игрок = (ServerPlayerEntity)кто) : null);
            this.кончил = true;
        }
    }

    private void подобрать(BoryaEntity who, ServerWorld мир, long сейчас) {
        ЗапасЖелеза ж = who.запасЖелеза();
        BlockPos где = ж.сломана();
        if (где == null) {
            this.кончил = true;
            return;
        }
        if (!this.подойти(who, мир, ДеревянныеВещи.гдеВстать(мир, who, где), 1.6)) {
            if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
                McFriend.LOGGER.info("Боря: железо — до сломанной печки {} не дошёл", где.toShortString());
                ж.сломануЗабыть();
                this.кончил = true;
            }
            return;
        }
        who.stop();
        this.trip = -1;
        if (!this.сказалСломал) {
            this.сказалСломал = true;
            PlayerEntity кто = ж.сломалКто(мир);
            if (кто != null && кто.isAlive() && (double)кто.distanceTo((Entity)who) <= 16.0 && who.canSee((Entity)кто)) {
                who.ответить(Lines.ПЕЧКА_СЛОМАЛ, кто);
                return;
            }
        }
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)где));
        who.swingHand(Hand.MAIN_HAND);
        ж.подобратьСЗемли(who, мир);
        this.кончил = true;
    }

    private void уличнаяПечка(BoryaEntity who, ServerWorld мир, long сейчас) {
        ЗапасЖелеза ж = who.запасЖелеза();
        if (this.печка == null || Печка.тут(мир, this.печка) == null) {
            ж.печка(null, false);
            this.кончил = true;
            return;
        }
        if (!this.подойти(who, мир, this.печка, 2.5)) {
            if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
                this.кончил = true;
            }
            return;
        }
        who.stop();
        this.trip = -1;
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.печка));
        if (Печка.забрать(who, мир, this.печка)) {
            McFriend.LOGGER.info("Боря: железо — забрал свою печку с улицы {}", this.печка.toShortString());
        }
        ж.печка(null, false);
        this.кончил = true;
    }

    private void взятьЖелезо(BoryaEntity who, Inventory ящик) {
        int взял = 0;
        block0: for (int круг = 0; круг < 2 && взял < this.железаНадо; ++круг) {
            for (int i = 0; i < ящик.size() && взял < this.железаНадо; ++i) {
                ItemStack s = ящик.getStack(i);
                if (круг == 0 ? !ЖелезныеВещи.слиток(s) : !ЖелезныеВещи.сырьё(s)) continue;
                int n = Math.min(s.getCount(), this.железаНадо - взял);
                ItemStack остаток = who.stow(s.split(n));
                взял += n - остаток.getCount();
                if (остаток.isEmpty()) continue;
                s.increment(остаток.getCount());
                круг = 2;
                continue block0;
            }
        }
        int угля = this.взятьУголь(who, ящик, ЖелезныеВещи.угляНа(ЖелезныеВещи.сырьяУНего(who)) - ЖелезныеВещи.угляУНего(who));
        who.запасЖелеза().пересчитать();
        McFriend.LOGGER.info("Боря: железо — взял из сундука железа {} (нужно было {}), угля {}; у меня слитков {}, сырья {}", new Object[]{взял, this.железаНадо, угля, ЖелезныеВещи.слитковУНего(who), ЖелезныеВещи.сырьяУНего(who)});
    }

    private int взятьУголь(BoryaEntity who, Inventory ящик, int надо) {
        int взял = 0;
        for (int i = 0; i < ящик.size() && взял < надо; ++i) {
            ItemStack s = ящик.getStack(i);
            if (!ЖелезныеВещи.уголь(s)) continue;
            int n = Math.min(s.getCount(), надо - взял);
            ItemStack остаток = who.stow(s.split(n));
            взял += n - остаток.getCount();
            if (остаток.isEmpty()) continue;
            s.increment(остаток.getCount());
            break;
        }
        return взял;
    }

    private void взятьТопливо(BoryaEntity who, Inventory ящик) {
        int угля = this.взятьУголь(who, ящик, ЖелезныеВещи.угляНа(this.железаНадо) - ЖелезныеВещи.угляУНего(who));
        int дерева = 0;
        if (ЖелезныеВещи.угляУНего(who) <= 0) {
            int досок = ЖелезныеВещи.досокНаПлавку(this.железаНадо);
            block0: for (int i = 0; i < ящик.size() && ДеревянныеВещи.вМешке(who).вДосках() < досок; ++i) {
                ItemStack s = ящик.getStack(i);
                while (!s.isEmpty() && (ДеревянныеВещи.бревно(s) || ДеревянныеВещи.доска(s)) && ДеревянныеВещи.вМешке(who).вДосках() < досок) {
                    ItemStack остаток = who.stow(s.split(1));
                    if (!остаток.isEmpty()) {
                        s.increment(остаток.getCount());
                        i = ящик.size();
                        continue block0;
                    }
                    ++дерева;
                }
            }
        }
        McFriend.LOGGER.info("Боря: железо — взял из сундука топливо: угля {}, дерева {} (на {} руды)", new Object[]{угля, дерева, this.железаНадо});
    }

    private void делает(BoryaEntity who, ServerWorld мир) {
        if (this.мастерская == null) {
            this.кончил = true;
            return;
        }
        if (!this.мастерская.тик(who, мир, this)) {
            return;
        }
        McFriend.LOGGER.info("Боря: добыча — за верстаком {}: сделал {}{}", new Object[]{this.мастерская.шаг(), this.мастерская.сделал, this.мастерская.почему.isEmpty() ? "" : ", " + this.мастерская.почему});
        if (this.временный && this.верстак != null) {
            ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
            this.временный = false;
        }
        this.мастерская = null;
        this.кончил = true;
    }

    private void поход(BoryaEntity who, ServerWorld мир) {
        HomeMemory.Дом дом = who.дом().дом();
        List<ДеревянныеВещи.Заказ> нужны = ДеревянныеВещи.наДерево(who, мир);
        ДеревянныеВещи.Дерево есть = ДеревянныеВещи.своё(who, мир, 0);
        int брёвен = Math.max(1, ДеревянныеВещи.брёвенСебе(who, мир, нужны, 0));
        BlockPos откуда = дом == null ? who.getBlockPos() : BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z());
        Request р = new Request(who.getUuid(), откуда);
        р.себе = true;
        р.сколько = брёвен;
        р.переменБыло = who.запасДерева().перемен();
        who.дрова(р);
        р.идуОткуда = who.getPos();
        McFriend.LOGGER.info("Боря: добыча — иду за деревом себе: {} брёвен (нужно {}, есть досок {})", new Object[]{брёвен, нужны, есть.вДосках()});
        this.кончил = true;
    }

    private void просит(BoryaEntity who, ServerWorld мир, long сейчас) {
        PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
        if (ты == null) {
            this.кончил = true;
            return;
        }
        if (!this.подойти(who, мир, ты.getBlockPos(), 3.5)) {
            if (сейчас - this.шагС > 1200L) {
                this.кончил = true;
            }
            return;
        }
        who.stop();
        this.trip = -1;
        who.ответить(Lines.ИНСТР_ДЕРЕВА_НЕТ, ты);
        who.запасДерева().попросилДерево();
        McFriend.LOGGER.info("Боря: добыча — деревьев нет, попросил у тебя дерево");
        this.кончил = true;
    }

    private void проситКамень(BoryaEntity who, ServerWorld мир, long сейчас) {
        PlayerEntity ты = ДеревянныеВещи.тыРядом(who);
        if (ты == null || !who.canSee((Entity)ты)) {
            this.кончил = true;
            return;
        }
        if (!this.подойти(who, мир, ты.getBlockPos(), 3.5)) {
            if (сейчас - this.шагС > 1200L) {
                this.кончил = true;
            }
            return;
        }
        who.stop();
        this.trip = -1;
        who.ответить(Lines.КАМЕНЬ_ДАЙ, ты);
        who.запасДерева().попросилКамень();
        McFriend.LOGGER.info("Боря: добыча — {}: попросил у тебя булыжник", (Кирка.ступеньКирки() < 1 ? "навыка кирки нет" : "камня рядом нет"));
        this.кончил = true;
    }

    private void уличный(BoryaEntity who, ServerWorld мир, long сейчас) {
        if (this.верстак == null || !мир.getBlockState(this.верстак).isOf(Blocks.CRAFTING_TABLE)) {
            who.запасДерева().уличныйВерстак(null);
            this.кончил = true;
            return;
        }
        if (!this.подойти(who, мир, this.верстак, 2.5)) {
            if (сейчас - this.шагС > 1200L || this.неВышло >= 3) {
                this.кончил = true;
            }
            return;
        }
        who.stop();
        this.trip = -1;
        Gaze.глазами(who, Vec3d.ofCenter((Vec3i)this.верстак));
        ДеревянныеВещи.забратьВерстак(who, мир, this.верстак);
        who.запасДерева().уличныйВерстак(null);
        McFriend.LOGGER.info("Боря: добыча — забрал свой верстак с улицы {}", this.верстак.toShortString());
        this.кончил = true;
    }

    private boolean подойти(BoryaEntity who, ServerWorld мир, BlockPos куда, double близко) {
        if (куда == null || who.getWorld() != мир || !BehaviorMining.canChange(мир, куда)) return false;
        boolean ушла;
        double dz;
        double dx = who.getX() - ((double)куда.getX() + 0.5);
        if (Math.hypot(dx, dz = who.getZ() - ((double)куда.getZ() + 0.5)) <= близко && Math.abs(who.getY() - (double)куда.getY()) < 2.5) {
            return true;
        }
        long сейчас = мир.getTime();
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        boolean bl = ушла = this.послан == null || this.послан.getSquaredDistance((Vec3i)куда) > 9.0;
        if ((!идёт || ушла) && сейчас >= this.идтиНеРаньше) {
            who.вплавь(true);
            if (who.WalkTo(куда)) {
                this.trip = who.trip();
                this.послан = куда.toImmutable();
            } else {
                ++this.неВышло;
            }
            this.идтиНеРаньше = сейчас + 20L;
        }
        return false;
    }

    static enum Шаг {
        ГОТОВОЕ,
        ДЕРЕВО,
        ВЕРСТАК,
        ДЕЛАЕТ,
        ЛИШНЕЕ,
        ПОХОД,
        ПРОСИТ,
        УЛИЧНЫЙ,
        КАМЕНЬ,
        КАМЕНЬ_ДАЙ,
        НАБОР,
        КОПАТЬ_КАМЕНЬ,
        ЖЕЛЕЗО,
        ТОПЛИВО,
        ЖЕЛЕЗО_ДАЙ,
        ПЕЧКА,
        ПЛАВИТ,
        ВЕРНИ,
        ПОДОБРАТЬ,
        УЛИЧНАЯ,
        ПЕЧКА_КАМЕНЬ;

    }

    private static enum Ставит {
        СДЕЛАТЬ,
        РЕШИТЬ,
        К_ТЕБЕ,
        ЖДЁТ_ОТВЕТ,
        ЖДЁТ_ПОКАЗ,
        ИДТИ,
        ПОСТАВИТЬ;

    }
}

