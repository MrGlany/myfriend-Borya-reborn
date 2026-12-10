/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.Teleport;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.Посылка;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.BedItem;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class ПослеСна
implements Task {
    static final int RANK = 12;
    static final double БЛИЖЕ = 3.0;
    static final int ПЕШКОМ = 300;
    static final long ЖИВЁТ = 2400L;
    static final double ЗА_СПИНОЙ = 6.0;
    private PlayerEntity ты;
    private int с;
    private final Посылка посылка = new Посылка();
    private int trip = -1;
    private int retryAfter;
    private boolean кончил;
    private long revision;
    private PendingReturns.Entry bedReturn;

    @Override
    public String name() {
        return "после сна в шахте";
    }

    @Override
    public String doing() {
        return "несёт тебе кровать";
    }

    @Override
    public int rank() {
        return 12;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        boolean проснулся;
        World world;
        if (who.tasks().current() == this) {
            return !done(who);
        }
        if (who.age - retryAfter < 0 || who.isSleeping() || who.вОбмороке() || !((world = who.getWorld()) instanceof ServerWorld)) {
            return false;
        }
        ServerWorld мир = (ServerWorld)world;
        Кирка к = who.кирка();
        boolean bl = проснулся = к.validWake(who, мир);
        if (!проснулся && к.проснулсяВ >= 0L) {
            к.проснулсяВ = -1L;
        }
        return проснулся && Кирка.ты(мир, who, 512.0) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.кончил = false;
        revision = who.interactionRevision();
        bedReturn = null;
        this.ты = null;
        this.с = who.age;
        this.посылка.сброс();
        this.trip = -1;
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            this.кончил = true;
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        Кирка к = who.кирка();
        this.ты = Кирка.ты(мир, who, 512.0);
        if (!к.validWake(who, мир) || !validRecipient(who)) {
            this.кончил = true;
            return;
        }
        к.проснулсяВ = -1L;
        if (к.тыБылТут) {
            Remark.сказать(who, Lines.СОН_ТЫ_ТУТ, null);
            this.кончил = true;
            return;
        }
        if (!this.снять(who, мир, к.кроватьПослеСна)) {
            this.кончил = true;
            return;
        }
        this.показать(who);
        McFriend.LOGGER.info("Боря: сон в шахте — несу тебе кровать, ты в {} бл", String.format(Locale.ROOT, "%.0f", Float.valueOf(who.distanceTo((Entity)this.ты))));
        if ((double)who.distanceTo((Entity)this.ты) > 60.0) {
            this.перенестись(who);
        }
    }

    static boolean естьКровать(BoryaEntity who) {
        for (int i = 0; i < who.bag().size(); ++i) {
            if (!(who.bag().getStack(i).getItem() instanceof BedItem)) continue;
            return true;
        }
        return false;
    }

    static BlockPos изголовье(BlockPos где, BlockState s) {
        return s.get(BedBlock.PART) == BedPart.HEAD ? где.toImmutable() : где.offset((Direction)s.get(BedBlock.FACING)).toImmutable();
    }

    private boolean снять(BoryaEntity who, ServerWorld мир, BlockPos где) {
        SimpleInventory мешок;
        if (где == null || !validRecipient(who) || !net.donila.friend.home.BedTransfer.available(мир, где)
                || !(мир.getBlockState(где).getBlock() instanceof BedBlock)
                || !net.minecraft.registry.Registries.BLOCK.getId(мир.getBlockState(где).getBlock()).toString().equals(who.кирка().wakeBedType)) {
            return false;
        }
        BlockState s = мир.getBlockState(где);
        BlockPos голова = ПослеСна.изголовье(где, s);
        if (!net.donila.friend.home.BedTransfer.available(мир, голова)) return false;
        BlockState г = мир.getBlockState(голова);
        if (!(г.getBlock() instanceof BedBlock) || голова.equals(who.кровать().где())) {
            return false;
        }
        ItemStack кровать = new ItemStack((ItemConvertible)г.getBlock());
        Inventory inventory = who.bag();
        if (!(inventory instanceof SimpleInventory) || !(мешок = (SimpleInventory)inventory).canInsert(кровать)) {
            return false;
        }
        who.swingHand(Hand.MAIN_HAND);
        var returns = who.снаряжение().returns();
        // Reserve this exact produced bed, never a different bed in the bag.
        bedReturn = returns.accept(кровать, ты.getUuid(), who.age + 600);
        if (bedReturn == null) return false;
        if (!net.donila.friend.home.BedTransfer.remove(who, мир, голова)) {
            returns.discard(bedReturn);
            bedReturn = null;
            return false;
        }
        McFriend.LOGGER.info("Боря: сон в шахте — снял кровать {}, несу тебе", голова.toShortString());
        return true;
    }

    private void показать(BoryaEntity who) {
        if (who.снаряжение().returns().contains(bedReturn)) who.showOffhand(this, bedReturn.stack());
    }

    private void убрать(BoryaEntity who) {
        who.clearOffhand(this);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.кончил) return;
        if (!validRecipient(who) || !who.снаряжение().returns().contains(bedReturn) || who.age - this.с > 600) {
            this.кончил = true;
            return;
        }
        if ((double)who.distanceTo((Entity)this.ты) <= 3.0) {
            if (trip >= 0 && who.trip() == trip) who.stop();
            Gaze.at((MobEntity)who, this.ты.getEyePos());
            Remark.сказать(who, Lines.СОН_ТЫ_НЕДАЛЕКО, null);
            this.кинуть(who);
            return;
        }
        if ((who.age - this.с > 300 || (double)who.distanceTo((Entity)this.ты) > 60.0) && this.перенестись(who)) {
            return;
        }
        if (this.посылка.пора(who, this.ты.getPos(), 2.0)) {
            BlockPos к = Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), this.ты.getBlockPos(), 1, 2, 2, 2, who.getBlockPos(), who.getHeight());
            this.посылка.кТебе(who, к != null ? к : this.ты.getBlockPos(), this.ты.getPos(), 2.0);
            if (this.посылка.идёт(who)) this.trip = who.trip();
        }
    }

    private boolean перенестись(BoryaEntity who) {
        if (!validRecipient(who)) return false;
        if (!Teleport.заСпину(who, this.ты, 6.0) && !Teleport.поближе(who, this.ты)) {
            return false;
        }
        Gaze.at((MobEntity)who, this.ты.getEyePos());
        Remark.сказать(who, Lines.СОН_ОДИН_ДАЛЕКО, null);
        this.кинуть(who);
        McFriend.LOGGER.info("Боря: сон в шахте — проснулся один, ты далеко: перенёсся к тебе с кроватью");
        return true;
    }

    private void кинуть(BoryaEntity who) {
        this.убрать(who);
        if (validRecipient(who)) who.снаряжение().returns().release(who, bedReturn);
        this.кончил = true;
    }

    private boolean validRecipient(BoryaEntity who) {
        return revision == who.interactionRevision() && Threat.validCompanionRecipient(who, ты, 512.0);
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || !validRecipient(who) || !who.снаряжение().returns().contains(bedReturn);
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        this.убрать(who);
        // Interrupted delivery remains a real UUID-bound return, including after reload.
        who.снаряжение().returns().release(who, bedReturn);
        bedReturn = null;
        Gaze.отпустить(who, this.ты != null ? this.ты.getEyePos() : null);
        this.ты = null;
        this.trip = -1;
    }
}

