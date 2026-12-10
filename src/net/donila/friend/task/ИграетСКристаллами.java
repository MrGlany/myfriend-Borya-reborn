/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.Постройки;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;

final class ИграетСКристаллами
implements Task {
    static final int RANK = 11;
    static final int БЕГАЕТ_ТИКОВ = 160;
    static final int ИГРАЕТ_ТИКОВ = 900;
    static final int ФРАЗА_РАЗ_В = 400;
    private Как как;
    private PlayerEntity ты;
    private int с;
    private boolean кончил;
    private int trip = -1;
    private List<BlockPos> куда = List.of();
    private int шаг;
    private BlockPos кристалл;
    static final int ТРОГАЕТ_РАЗ = 3;
    private int касаний;
    private final Map<BlockPos, Integer> трогал = new HashMap<BlockPos, Integer>();
    private net.minecraft.world.World rememberedWorld;
    private java.util.UUID rememberedOwner;
    static final int ПОМНИТ_ТИКОВ = 1200;
    private int тронетВ;
    static final double ДОСТАЁТ = 2.5;
    static final double ДОШЁЛ_ДОСТАЁТ = 3.0;
    static final double С_ЗАПАСОМ = 2.2;
    private boolean дошёл;
    private final Set<BlockPos> недостал = new HashSet<BlockPos>();
    private int фразаВ;

    ИграетСКристаллами() {
    }

    @Override
    public String name() {
        return "играет с кристаллами";
    }

    @Override
    public String doing() {
        return this.как == Как.БЕГАЕТ ? "бегает по кристаллам" : "играет с кристаллами";
    }

    @Override
    public int rank() {
        return 11;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (who.tasks().current() == this) {
            return !this.кончил;
        }
        if (!ПодЗемлёй.свободен(who) || who.bubble().говорит()) {
            return false;
        }
        PlayerEntity ты = ПодЗемлёй.ты(who);
        return ты != null && (double)who.distanceTo((Entity)ты) <= 8.0 && (who.постройки().звенеть(who) || who.постройки().играть(who));
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ты = ПодЗемлёй.ты(who);
        if (rememberedWorld != who.getWorld() || !java.util.Objects.equals(rememberedOwner, who.хозяин())) {
            rememberedWorld = who.getWorld();
            rememberedOwner = who.хозяин();
            this.трогал.clear();
            this.тронетВ = who.age;
        }
        this.куда = List.of();
        this.с = who.age;
        this.кончил = this.ты == null;
        this.trip = -1;
        this.шаг = 0;
        this.кристалл = null;
        this.фразаВ = -400;
        if (this.кончил) {
            return;
        }
        if (who.постройки().звенеть(who)) {
            this.как = Как.БЕГАЕТ;
            this.звон(who, who.getBlockPos().down(), 1.0f);
            boolean сказал = Remark.сказать(who, Lines.ШАХТА_ЖЕОДА, this, Set.of("зазвенел"), Set.of("зазвенел"));
            who.met().встретил(Lines.ШАХТА_ЖЕОДА);
            ArrayList<BlockPos> пол = new ArrayList<BlockPos>();
            for (BlockPos р : who.постройки().аметист()) {
                BlockPos ноги = р.up();
                if (!(р.getSquaredDistance((Vec3i)who.getBlockPos()) <= 49.0) || !Terrain.standable((BlockView)who.getWorld(), ноги, who.getHeight())) continue;
                пол.add(ноги);
            }
            Collections.shuffle(пол, new Random(who.getRandom().nextLong()));
            this.куда = пол.subList(0, Math.min(5, пол.size()));
            McFriend.LOGGER.info("Боря: жеода — зазвенело под лапой{}, бегаю: {} мест", (сказал ? ", сказал" : ""), this.куда.size());
            this.дальше(who);
            return;
        }
        this.как = Как.ИГРАЕТ;
        this.трогал.values().removeIf(т -> who.age - т > 1200 || т > who.age);
        this.касаний = 0;
        this.недостал.clear();
        this.кристалл = this.следующий(who, null);
        boolean bl = this.кончил = this.кристалл == null;
        if (!this.кончил) {
            this.подойти(who);
            McFriend.LOGGER.info("Боря: жеода — ты стоишь, играю с кристаллом {}", this.кристалл.toShortString());
        }
    }

    private void дальше(BoryaEntity who) {
        if (this.шаг >= this.куда.size()) {
            this.кончил = true;
            return;
        }
        who.hurry(true);
        this.trip = who.WalkTo(this.куда.get(this.шаг++)) ? who.trip() : -1;
    }

    private BlockPos следующий(BoryaEntity who, BlockPos кроме) {
        BlockPos лучший = null;
        int когда = Integer.MAX_VALUE;
        for (BlockPos к : who.постройки().кристаллы(who)) {
            int т = this.трогал.getOrDefault(к, Integer.MIN_VALUE);
            if (к.equals(кроме) || this.недостал.contains(к) || т >= когда || !this.достать(who, к)) continue;
            когда = т;
            лучший = к;
        }
        return лучший;
    }

    private boolean достать(BoryaEntity who, BlockPos к) {
        return Vec3d.ofCenter((Vec3i)к).distanceTo(who.getPos()) <= 2.5 || ИграетСКристаллами.место(who, к) != null;
    }

    private static BlockPos место(BoryaEntity who, BlockPos к) {
        Vec3d середина = Vec3d.ofCenter((Vec3i)к);
        return Spots.near((BlockView)who.getWorld(), Spots.of(who.getWorld()), к, 1, 2, 2, 2, who.getBlockPos(), who.getHeight(), где -> Vec3d.ofBottomCenter((Vec3i)где).distanceTo(середина) <= 2.2);
    }

    private void перейти(BoryaEntity who) {
        this.касаний = 0;
        BlockPos другой = this.следующий(who, this.кристалл);
        if (другой == null) {
            return;
        }
        Gaze.отпустить(who, Vec3d.ofCenter((Vec3i)this.кристалл));
        McFriend.LOGGER.info("Боря: жеода — потрогал {} {} раза, к другому кристаллу {}", new Object[]{this.кристалл.toShortString(), 3, другой.toShortString()});
        this.кристалл = другой;
        who.присесть(false);
        this.подойти(who);
    }

    private void подойти(BoryaEntity who) {
        this.дошёл = false;
        if (Vec3d.ofCenter((Vec3i)this.кристалл).distanceTo(who.getPos()) <= 2.2) {
            who.stop();
            this.дошёл = true;
            return;
        }
        BlockPos к = ИграетСКристаллами.место(who, this.кристалл);
        if (к == null || к.equals(who.getBlockPos())) {
            who.stop();
            this.дошёл = true;
            return;
        }
        who.hurry(false);
        this.trip = who.WalkTo(к) ? who.trip() : -1;
    }

    private void недостать(BoryaEntity who, double даль) {
        this.недостал.add(this.кристалл);
        BlockPos другой = this.следующий(who, this.кристалл);
        McFriend.LOGGER.info("Боря: жеода — до кристалла {} не достать, {} бл; {}", new Object[]{this.кристалл.toShortString(), String.format(Locale.ROOT, "%.2f", даль), другой == null ? "других нет, кончил" : "к другому " + другой.toShortString()});
        if (другой == null) {
            this.кончил = true;
            return;
        }
        Gaze.отпустить(who, Vec3d.ofCenter((Vec3i)this.кристалл));
        this.кристалл = другой;
        this.касаний = 0;
        who.присесть(false);
        this.подойти(who);
    }

    private void звон(BoryaEntity who, BlockPos где, float высота) {
        float какПриХодьбе = 0.5f + who.getRandom().nextFloat() * 1.2f;
        who.getWorld().playSound(null, где, SoundEvents.BLOCK_AMETHYST_BLOCK_STEP, SoundCategory.BLOCKS, 1.0f, 1.0f);
        who.getWorld().playSound(null, где, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.3f, какПриХодьбе);
        McFriend.LOGGER.info("Боря: жеода — шаг по аметисту и звон в {} ({}), высота {}", new Object[]{где.toShortString(), this.как == Как.БЕГАЕТ ? "бегает" : "трогает лапой", String.format(Locale.ROOT, "%.2f", Float.valueOf(какПриХодьбе))});
    }

    @Override
    public void tick(BoryaEntity who) {
        double даль;
        if (this.кончил || this.ты == null) {
            return;
        }
        if (!Threat.validCompanionRecipient(who, this.ты, 8.0)) {
            this.кончил = true;
            return;
        }
        if (this.как == Как.БЕГАЕТ) {
            BlockState под = who.getWorld().getBlockState(who.getBlockPos().down());
            if (who.age % 6 == 0 && (под.isOf(Blocks.AMETHYST_BLOCK) || под.isOf(Blocks.BUDDING_AMETHYST))) {
                this.звон(who, who.getBlockPos().down(), 0.6f + who.getRandom().nextFloat() * 1.2f);
            }
            if (who.trip() != this.trip || who.цельХода() == null) {
                this.дальше(who);
            }
            if (who.age - this.с > 160) {
                this.кончил = true;
            }
            return;
        }
        if (!who.постройки().тыУЖеоды(who) || who.age - this.с > 900 || !Постройки.кристалл(who.getWorld().getBlockState(this.кристалл))) {
            this.кончил = true;
            return;
        }
        Vec3d точка = Vec3d.ofCenter((Vec3i)this.кристалл);
        Gaze.at((MobEntity)who, точка);
        Vec3d глядит = who.eyes().точка();
        if (глядит == null || глядит.squaredDistanceTo(точка) > 1.0E-4) {
            who.eyes().смотреть(точка, false);
        }
        if ((даль = точка.distanceTo(who.getPos())) > 2.5) {
            if (!this.дошёл && who.trip() == this.trip && who.цельХода() != null) {
                return;
            }
            this.дошёл = true;
            if (даль > 3.0) {
                this.недостать(who, даль);
                return;
            }
        }
        who.присесть(true);
        if (who.age >= this.тронетВ) {
            this.тронетВ = who.age + 25 + who.getRandom().nextInt(25);
            who.swingHand(Hand.MAIN_HAND);
            this.звон(who, this.кристалл, 0.5f + who.getRandom().nextFloat() * 1.5f);
            if (who.age - this.фразаВ >= 400 && !who.bubble().говорит()) {
                who.смотретьПокаГоворит(точка, this);
                if (Remark.сказать(who, Lines.ШАХТА_ЖЕОДА_ИГРАЕТ, this)) {
                    this.фразаВ = who.age;
                }
            }
            this.трогал.put(this.кристалл, who.age);
            if (++this.касаний >= 3) {
                this.перейти(who);
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (!Threat.validCompanionRecipient(who, this.ты, 8.0)) who.bubble().оборвать(this);
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        who.присесть(false);
        if (this.кристалл != null) {
            Gaze.отпустить(who, Vec3d.ofCenter((Vec3i)this.кристалл));
        }
        this.trip = -1;
        this.ты = null;
        this.кристалл = null;
        this.куда = List.of();
        this.недостал.clear();
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || !Threat.validCompanionRecipient(who, this.ты, 8.0);
    }

    private static enum Как {
        БЕГАЕТ,
        ИГРАЕТ;

    }
}

