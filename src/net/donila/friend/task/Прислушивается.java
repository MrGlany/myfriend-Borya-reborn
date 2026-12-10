/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Locale;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Task;
import net.donila.friend.task.ПодЗемлёй;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;

public final class Прислушивается
implements Task {
    static final int RANK = 11;
    static final int ДОЛЬШЕ = 120;
    static final int ЗАМИРАЕТ = 25;
    static final int СЛУШАЕТ_ОТ = 20;
    static final int СЛУШАЕТ_ДО = 40;
    private int сказатьВ;
    private boolean сказал;
    static final double ТЫ_ПОШЁЛ = 0.6;
    static final double МЕЖДУ = 1.5;
    static final double ЖМЁТСЯ = 1.2;
    private MobEntity моб;
    private Vec3d звук;
    private PlayerEntity ты;
    private boolean небоится;
    private boolean кончил;
    private int с;
    private Vec3d тыГде;
    private int тыПошёлВ;
    private int trip = -1;
    private boolean наМесте;

    @Override
    public String name() {
        return "прислушивается";
    }

    @Override
    public String doing() {
        return this.небоится ? "встал между тобой и звуком" : "жмётся к тебе";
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
        return who.подЗемлёй().услышал(who) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ты = ПодЗемлёй.ты(who);
        this.моб = this.ты == null ? null : who.подЗемлёй().взятьУслышанного();
        this.с = who.age;
        this.кончил = !Threat.present(who, this.моб) || this.ты == null;
        this.trip = -1;
        this.наМесте = false;
        this.тыПошёлВ = -1;
        if (this.кончил) {
            return;
        }
        who.подЗемлёй().слушает(who, this.моб);
        who.враги().оглянулся(this.моб);
        this.звук = this.моб.getEyePos();
        this.небоится = ПодЗемлёй.небоится(who, this.моб);
        this.тыГде = this.ты.getPos();
        who.stop();
        who.eyes().смотреть(this.звук, false);
        this.сказал = false;
        this.сказатьВ = this.с + 20 + who.getRandom().nextInt(21);
        McFriend.LOGGER.info("Боря: под землёй слышу злого, не вижу — {} в {} бл: {}", new Object[]{this.моб.getType().getName().getString(), String.format(Locale.ROOT, "%.1f", Float.valueOf(this.моб.distanceTo((Entity)who))), this.небоится ? "встаю между тобой и звуком" : "жмусь к тебе"});
    }

    @Override
    public void tick(BoryaEntity who) {
        boolean пошёл;
        if (this.кончил) return;
        if (!Threat.validCompanionRecipient(who, this.ты, 16.0) || !Threat.present(who, this.моб)) {
            this.кончил = true;
            return;
        }
        who.eyes().бой(this.небоится ? 10 : 15);
        Gaze.at((MobEntity)who, this.звук);
        boolean bl = пошёл = this.ты.getPos().distanceTo(this.тыГде) > 0.6;
        if (пошёл && this.тыПошёлВ < 0) {
            this.тыПошёлВ = who.age;
        }
        if (!this.сказал && (who.age >= this.сказатьВ || this.тыПошёлВ >= 0 && who.age - this.тыПошёлВ >= 25)) {
            boolean сказано;
            this.сказал = true;
            long рано = who.подЗемлёй().проВидРано(who, this.моб);
            boolean bl2 = сказано = рано < 0L && ПодЗемлёй.сказатьПроЗлого(who, this.моб, this, false, this.небоится);
            if (сказано) {
                who.подЗемлёй().проВидСказал(who, this.моб);
            }
            McFriend.LOGGER.info("Боря: дослушал — слышно злых, не видных: {}{}", who.враги().слышноНевидных(), сказано ? "" : (рано >= 0L ? ", промолчал: про этот вид говорил " + рано + " с назад" : ", промолчал"));
        }
        if (пошёл) {
            if (who.age - this.тыПошёлВ >= 25) {
                this.кончил = true;
            }
            return;
        }
        if (this.trip < 0 && !this.наМесте && who.age - this.с >= 10) {
            BlockPos место = this.место(who);
            if (место == null || who.getPos().distanceTo(Vec3d.ofBottomCenter((Vec3i)место)) <= 0.8) {
                this.наМесте = true;
            } else {
                this.trip = who.WalkTo(место) ? who.trip() : -1;
            }
        }
    }

    private BlockPos место(BoryaEntity who) {
        Vec3d т = this.ты.getPos();
        Vec3d кЗвуку = this.звук.subtract(т).multiply(1.0, 0.0, 1.0);
        if (кЗвуку.length() < 0.001) {
            кЗвуку = who.getPos().subtract(т).multiply(1.0, 0.0, 1.0);
        }
        if (кЗвуку.length() < 0.001) {
            return null;
        }
        Vec3d точка = т.add(кЗвуку.normalize().multiply(this.небоится ? 1.5 : -1.2));
        BlockPos ц = BlockPos.ofFloored((Position)точка);
        BlockPos лучшая = null;
        double ближе = Double.MAX_VALUE;
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dy = -1; dy <= 1; ++dy) {
                for (int dz = -1; dz <= 1; ++dz) {
                    double даль;
                    BlockPos к = ц.add(dx, dy, dz);
                    if (к.equals(this.ты.getBlockPos()) || !Terrain.standable((BlockView)who.getWorld(), к, who.getHeight()) || !((даль = Vec3d.ofBottomCenter((Vec3i)к).squaredDistanceTo(точка)) < ближе)) continue;
                    ближе = даль;
                    лучшая = к;
                }
            }
        }
        return лучшая;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.кончил || !Threat.validCompanionRecipient(who, this.ты, 16.0)
                || !Threat.present(who, this.моб) || who.age - this.с > 120 || who.враги().видит(this.моб);
    }

    @Override
    public void end(BoryaEntity who) {
        if (!Threat.validCompanionRecipient(who, this.ты, 16.0)) who.bubble().оборвать(this);
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        if (this.звук != null) {
            Gaze.отпустить(who, this.звук);
        }
        this.моб = null;
        this.ты = null;
        this.trip = -1;
    }
}

