/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.skills.BoryaSkills;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Sounds;
import net.donila.friend.task.Afar;
import net.donila.friend.task.HomeIdle;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Task;
import net.donila.friend.task.Tell;
import net.donila.friend.task.Threat;
import net.donila.friend.task.Wood;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockView;

public final class Fear
implements Task {
    static final int RANK = 3;
    static final double БЛИЗКО = 3.0;
    static final long ИСПУГ_НЕ_ЧАЩЕ = 600L;
    static final double ОТЛЕТЕЛА = 6.0;
    private Entity испугалсяКого;
    private long испугалсяВ = -1000L;
    static final double БЕЖАТЬ_ОТ = 6.0;
    static final double БЕЖАТЬ_ДО = 9.0;
    static final double ПОДАЛЬШЕ = 6.0;
    static final int ПОПЫТОК = 24;
    static final int БЕЖАТЬ_ТИКОВ = 200;
    static final int СМОТРЕТЬ_ОТ = 100;
    static final int СМОТРЕТЬ_ДО = 200;
    static final double ПЯТИТЬСЯ_ДО = 5.0;
    static final int ПЯТИТЬСЯ_ТИКОВ = 100;
    static final double ДАЛЕКО = 24.0;
    private Phase phase = Phase.DONE;
    private Entity страшный;
    private int left;
    private int trip = -1;
    private int прошло;
    static final double ЛИЦОМ_ХОД = 0.35;
    static final float ПЯТИТЬСЯ_ХОД = 0.3f;
    private static final double НАЗАД_В_ПРЫЖКЕ = 0.1;

    @Override
    public String name() {
        return "страх";
    }

    @Override
    public int rank() {
        return 3;
    }

    @Override
    public String doing() {
        return this.phase.label;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (BoryaSkills.есть(BoryaSkills.ФОНАРИК)) {
            return false;
        }
        Task сейчас;
        if (this.испугалсяКого != null && (!this.испугалсяКого.isAlive() || this.испугалсяКого.isRemoved() || this.испугалсяКого.getWorld() != who.getWorld() || (double)this.испугалсяКого.distanceTo((Entity)who) > 6.0)) {
            this.испугалсяКого = null;
        }
        if (!((сейчас = who.tasks().current()) == null || сейчас instanceof NothingToDo || сейчас instanceof Afar || сейчас instanceof Tell || сейчас instanceof Wood || сейчас instanceof HomeIdle)) {
            return false;
        }
        return Fear.страшный(who, 3.0) != null;
    }

    @Override
    public void begin(BoryaEntity who) {
        this.страшный = Fear.страшный(who, 3.0);
        this.trip = -1;
        if (this.страшный == null) {
            this.phase = Phase.DONE;
            return;
        }
        this.испугаться(who);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.phase == Phase.DONE) {
            return;
        }
        Entity он = this.страшный;
        if (он == null || !он.isAlive() || он.isRemoved() || он.getWorld() != who.getWorld() || (double)он.distanceTo((Entity)who) > 24.0 || Threat.угроза(он)) {
            this.кончить(who);
            return;
        }
        ++this.прошло;
        switch (this.phase.ordinal()) {
            case 0: {
                boolean дошёл;
                boolean bl = дошёл = !this.идёт(who);
                if (!дошёл && this.прошло <= 200) break;
                if (!дошёл) {
                    who.stop();
                }
                who.удирает(false);
                this.смотреть(who);
                break;
            }
            case 1: {
                if (!((double)он.distanceTo((Entity)who) >= 5.0) && this.прошло <= 100 && Fear.шагНазад(who, он)) break;
                who.крадётся(false);
                this.смотреть(who);
                break;
            }
            case 2: {
                who.eyes().смотреть(он);
                Entity рядом = Fear.страшный(who, 3.0);
                if (рядом != null) {
                    this.страшный = рядом;
                    this.испугаться(who);
                    return;
                }
                if (--this.left > 0) break;
                this.кончить(who);
                break;
            }
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }
        who.hurry(false);
        who.удирает(false);
        who.безЛопаты(false);
        who.крадётся(false);
        who.eyes().отпустить();
        this.phase = Phase.DONE;
        this.страшный = null;
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.phase == Phase.DONE;
    }

    private void испугаться(BoryaEntity who) {
        boolean тотЖеИспуг;
        Entity он = this.страшный;
        Identifier вид = Lines.имя(он);
        long сейчас = who.getWorld().getTime();
        boolean bl = тотЖеИспуг = он == this.испугалсяКого && сейчас - this.испугалсяВ < 600L;
        if (!тотЖеИспуг) {
            this.испугалсяКого = он;
            this.испугалсяВ = сейчас;
        }
        Lines.Фраза фраза = null;
        if (!тотЖеИспуг && !who.молчитБезТебя() && who.said().можно(вид, сейчас)) {
            фраза = Lines.про(он, who.met(), who.getRandom());
        }
        if (фраза != null && !фраза.пусто()) {
            who.said().сказал(вид, сейчас);
            who.met().встретил(вид);
            who.bubble().сказать(фраза, this);
            who.eyes().выходка(фраза.взглядНачала(), фраза.прогон(0));
            McFriend.LOGGER.info("Боря: испугался {} — «{}»", вид, фраза.текст());
        } else if (!тотЖеИспуг) {
            Sounds.ай((Entity)who);
            who.eyes().выходка(5, 1.5f);
            McFriend.LOGGER.info("Боря: испугался {} — молча, кричал меньше минуты назад", вид);
        }
        this.прошло = 0;
        if (фраза != null && фраза.пятится()) {
            this.phase = Phase.BACK;
            who.stop();
            who.крадётся(true);
            who.eyes().смотреть(он);
            return;
        }
        BlockPos куда = this.куда(who, он);
        if (куда == null) {
            McFriend.LOGGER.info("Боря: бежать от {} некуда — смотрю отсюда", вид);
            this.смотреть(who);
            return;
        }
        this.phase = Phase.RUN;
        who.безЛопаты(true);
        who.удирает(true);
        who.eyes().отпустить();
        this.trip = who.WalkTo(куда) ? who.trip() : -1;
    }

    private void смотреть(BoryaEntity who) {
        this.phase = Phase.WATCH;
        this.left = 100 + who.getRandom().nextInt(101);
        this.trip = -1;
        who.безЛопаты(false);
        who.удирает(false);
        if (this.страшный != null) {
            who.eyes().смотреть(this.страшный);
        }
    }

    private void кончить(BoryaEntity who) {
        if (this.идёт(who)) {
            who.stop();
        }
        who.hurry(false);
        who.удирает(false);
        who.безЛопаты(false);
        who.крадётся(false);
        who.eyes().отпустить();
        this.phase = Phase.DONE;
        this.страшный = null;
    }

    private boolean идёт(BoryaEntity who) {
        return this.trip >= 0 && who.trip() == this.trip;
    }

    private BlockPos куда(BoryaEntity who, Entity он) {
        BlockPos рядомСТобой = this.куда(who, он, true);
        return рядомСТобой != null ? рядомСТобой : this.куда(who, он, false);
    }

    private BlockPos куда(BoryaEntity who, Entity он, boolean поводок) {
        double прочьZ;
        Random жребий = who.getRandom();
        Spots.Columns колонны = Spots.of(who.getWorld());
        PlayerEntity игрок = Fear.игрок(who);
        double прочьX = who.getX() - он.getX();
        double прочь = Math.hypot(прочьX, прочьZ = who.getZ() - он.getZ()) < 0.01 ? жребий.nextDouble() * Math.PI * 2.0 : Math.atan2(прочьZ, прочьX);
        for (int попытка = 0; попытка < 24; ++попытка) {
            BlockPos клетка;
            int z;
            double угол = прочь + (жребий.nextDouble() - 0.5) * Math.PI;
            double даль = 6.0 + жребий.nextDouble() * 3.0;
            int x = MathHelper.floor((double)(who.getX() + Math.cos(угол) * даль));
            if (!колонны.loaded(x, z = MathHelper.floor((double)(who.getZ() + Math.sin(угол) * даль))) || поводок && игрок != null && Math.hypot((double)x + 0.5 - игрок.getX(), (double)z + 0.5 - игрок.getZ()) > 24.0 || (клетка = Spots.ground((BlockView)who.getWorld(), x, z, who.getBlockY(), 3, 3, who.getHeight())) == null || Vec3d.ofBottomCenter((Vec3i)клетка).distanceTo(он.getPos()) < 6.0) continue;
            return клетка;
        }
        return null;
    }

    private static PlayerEntity игрок(BoryaEntity who) {
        return who.getWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, entity -> EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
    }

    static boolean шагНазад(BoryaEntity who, Entity он) {
        if (!Fear.шагНазад(who, он.getX(), он.getZ())) {
            return false;
        }
        who.eyes().смотреть(он);
        return true;
    }

    static boolean лицомК(BoryaEntity who, Entity он, BlockPos куда) {
        double кX = он.getX() - who.getX();
        double кZ = он.getZ() - who.getZ();
        double идтиX = (double)куда.getX() + 0.5 - who.getX();
        double идтиZ = (double)куда.getZ() + 0.5 - who.getZ();
        double идти = Math.hypot(идтиX, идтиZ);
        if (Math.hypot(кX, кZ) < 0.01 || идти < 0.01 || !Fear.ровно(who, BlockPos.ofFloored((double)(who.getX() + идтиX / идти * 0.8), (double)who.getY(), (double)(who.getZ() + идтиZ / идти * 0.8)))) {
            return false;
        }
        float лицом = (float)(MathHelper.atan2((double)кZ, (double)кX) * 57.2957763671875) - 90.0f;
        who.setYaw(лицом);
        who.setBodyYaw(лицом);
        double sin = MathHelper.sin((float)(лицом * ((float)Math.PI / 180)));
        double cos = MathHelper.cos((float)(лицом * ((float)Math.PI / 180)));
        who.ходом((float)((идтиZ * cos - идтиX * sin) / идти), (float)((идтиX * cos + идтиZ * sin) / идти), 0.35);
        who.eyes().смотреть(он);
        return true;
    }

    static void телом(BoryaEntity who, Entity он) {
        double кZ;
        double кX = он.getX() - who.getX();
        if (Math.hypot(кX, кZ = он.getZ() - who.getZ()) < 0.01) {
            return;
        }
        float лицом = (float)(MathHelper.atan2((double)кZ, (double)кX) * 57.2957763671875) - 90.0f;
        who.setYaw(лицом);
        who.setBodyYaw(лицом);
    }

    static boolean шагНазад(BoryaEntity who, Vec3d точка) {
        if (!Fear.шагНазад(who, точка.x, точка.z)) {
            return false;
        }
        who.eyes().смотреть(точка, false);
        return true;
    }

    private static boolean шагНазад(BoryaEntity who, double отX, double отZ) {
        double кZ;
        double кX = отX - who.getX();
        double длина = Math.hypot(кX, кZ = отZ - who.getZ());
        if (длина < 0.01) {
            return false;
        }
        BlockPos сзади = BlockPos.ofFloored((double)(who.getX() - кX / длина * 0.8), (double)who.getY(), (double)(who.getZ() - кZ / длина * 0.8));
        if (!Fear.ровно(who, сзади)) {
            return false;
        }
        float лицом = (float)(MathHelper.atan2((double)кZ, (double)кX) * 57.2957763671875) - 90.0f;
        who.setYaw(лицом);
        who.setBodyYaw(лицом);
        who.getMoveControl().strafeTo(-0.3f, 0.0f);
        return true;
    }

    static void назадВПрыжке(BoryaEntity who, Entity он, BlockPos ноги) {
        double кZ;
        double кX = он.getX() - who.getX();
        double длина = Math.hypot(кX, кZ = он.getZ() - who.getZ());
        if (длина < 0.01) {
            return;
        }
        for (double шаг : new double[]{0.8, 1.4}) {
            BlockPos landing=BlockPos.ofFloored(who.getX()-кX/длина*шаг,ноги.getY(),who.getZ()-кZ/длина*шаг);
            if (Fear.ровно(who, ноги, landing) && !net.donila.friend.move.FarmFooting.bedAt(who.getWorld(),landing)) continue;
            return;
        }
        who.setVelocity(-кX / длина * 0.1, who.getVelocity().y, -кZ / длина * 0.1);
    }

    private static boolean ровно(BoryaEntity who, BlockPos клетка) {
        return Fear.ровно(who, who.getBlockPos(), клетка);
    }

    private static boolean ровно(BoryaEntity who, BlockPos ноги, BlockPos клетка) {
        BlockState здесь = who.getWorld().getBlockState(ноги);
        BlockState там = who.getWorld().getBlockState(клетка);
        if (Terrain.wet(там) || Terrain.climbable(там)) {
            return false;
        }
        if (!Terrain.standable((BlockView)who.getWorld(), клетка, who.getHeight(), там)) {
            return false;
        }
        return клетка.getY() == ноги.getY() && Math.abs(Terrain.footHeight((BlockView)who.getWorld(), клетка, там) - Terrain.footHeight((BlockView)who.getWorld(), ноги, здесь)) < 0.6;
    }

    static Entity страшный(BoryaEntity who, double радиус) {
        List<MobEntity> рядом = who.getWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(радиус), кто -> кто.isAlive() && Lines.боится((Entity)кто) && !Threat.угроза((Entity)кто));
        MobEntity ближний = null;
        double ближе = радиус * радиус;
        for (MobEntity кто2 : рядом) {
            double даль = кто2.squaredDistanceTo((Entity)who);
            if (!(даль <= ближе)) continue;
            ближе = даль;
            ближний = кто2;
        }
        return ближний;
    }

    private static enum Phase {
        RUN("убегает от пчелы"),
        BACK("пятится от пчелы"),
        WATCH("смотрит издалека"),
        DONE("отбоялся");

        final String label;

        private Phase(String label) {
            this.label = label;
        }
    }
}

