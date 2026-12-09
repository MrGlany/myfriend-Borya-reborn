/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Task;
import net.donila.friend.task.Teleport;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class HomeIdle
implements Task {
    static final int RANK = 0;
    public static final double ВОКРУГ = 32.0;
    private static final int СТОЯТЬ_ОТ = 100;
    private static final int СТОЯТЬ_ДО = 400;
    private int trip = -1;
    private long стоитДо;
    private long идтиНеРаньше;
    private int неВышло;
    private String делает = "";
    private final NothingToDo жизнь = new NothingToDo(true);
    private boolean живёт;
    private boolean сперваДомой;
    private boolean guiding;
    private boolean entranceDone;
    private BlockPos guideGoal;
    private int guideFailures;
    private Set<UUID> обходил;
    private long обходилВ;
    private static final double НОВЫЙ_ЗЛОЙ = 24.0;
    private static final long ПЕРЕСЧЁТ_В_КРУГЕ = 40L;
    private static final double ДОШЁЛ = 6.0;

    public HomeIdle() {
        this.жизнь.хозяин(this);
        this.обходил = Set.of();
    }

    boolean живёт() {
        return this.живёт;
    }

    private void броситьЖизнь(BoryaEntity who) {
        if (this.живёт) {
            this.живёт = false;
            this.жизнь.end(who);
        }
    }

    private static Set<UUID> знаетЗлых(BoryaEntity who) {
        HashSet<UUID> кто = new HashSet<UUID>();
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || м.isRemoved() || !((double)м.distanceTo((Entity)who) <= 24.0) || !who.враги().знает(м)) continue;
            кто.add(м.getUuid());
        }
        return кто;
    }

    private boolean обойтиЗаново(BoryaEntity who, long сейчас) {
        boolean вКруге = false;
        for (MobEntity м : who.враги().злые()) {
            if (!м.isAlive() || м.isRemoved() || (double)м.distanceTo((Entity)who) > 24.0 || !who.враги().знает(м)) continue;
            if (!this.обходил.contains(м.getUuid())) {
                return true;
            }
            вКруге |= (double)м.distanceTo((Entity)who) < 16.0;
        }
        return вКруге && сейчас - this.обходилВ >= 40L;
    }

    @Override
    public String name() {
        return "дома";
    }

    @Override
    public int rank() {
        return 0;
    }

    @Override public int rank(BoryaEntity who) { return who.ведётДомойИзШахты() ? 18 : RANK; }

    @Override
    public String doing() {
        return this.живёт ? this.жизнь.doing() : this.делает;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        return who.уДома() && who.дом().дом() != null && !who.isSleeping() && !who.вОбмороке();
    }

    @Override
    public void begin(BoryaEntity who) {
        this.trip = -1;
        this.стоитДо = 0L;
        this.идтиНеРаньше = 0L;
        this.обходил = Set.of();
        this.обходилВ = who.getWorld().getTime();
        this.делает = "";
        this.сперваДомой = true;
        this.неВышло = 0;
        this.живёт = false;
        this.guiding = false;
        who.домДошёл(false);
        McFriend.LOGGER.info("Боря: дома — тебя рядом нет, я у дома");
    }

    @Override
    public void tick(BoryaEntity who) {
        double отДома;
        World world;
        HomeMemory.Дом дом = who.дом().дом();
        if (дом == null || !((world = who.getWorld()) instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        if (who.ведётДомойИзШахты()) { guide(who,мир,дом); return; }
        if (guiding) { stopGuide(who); guiding=false; }
        boolean идёт = this.trip >= 0 && who.trip() == this.trip;
        int способ = WalkerEntity.СПОСОБ_ЗЛЫЕ;
        if (способ >= 1 && who.ищетДорогу()) {
            this.обходилВ = мир.getTime();
        }
        if (способ <= 2 && идёт && who.age % 10 == 0 && who.вПутиДомой() && (способ < 1 || !who.ищетДорогу()) && this.обойтиЗаново(who, мир.getTime())) {
            who.stop();
            this.trip = -1;
            this.идтиНеРаньше = 0L;
            идёт = false;
        }
        if ((отДома = Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z())) <= 6.0 || отДома <= 32.0 && this.неВышло > 1) {
            this.сперваДомой = false;
            who.домДошёл(true);
        }
        if (отДома > 32.0 || this.сперваДомой) {
            this.броситьЖизнь(who);
            if (мир.getTime() % 20L == 0L && (this.неВышло > 1 || who.шахта().нельзяЗаТобой() && who.шахта().онГлубоко()) && Teleport.выбраться(who, дом)) {
                this.trip = -1;
                this.неВышло = 0;
                this.идтиНеРаньше = 0L;
                return;
            }
            if (!идёт && мир.getTime() >= this.идтиНеРаньше) {
                BlockPos куда = BlockPos.ofFloored((double)дом.x(), (double)дом.низ(), (double)дом.z());
                if (this.trip >= 0) {
                    ++this.неВышло;
                }
                who.hurry(true);
                who.вплавь(!Tiredness.устал(who));
                this.обходил = HomeIdle.знаетЗлых(who);
                this.обходилВ = мир.getTime();
                int n = this.trip = who.WalkTo(куда) ? who.trip() : -1;
                if (this.trip < 0) {
                    ++this.неВышло;
                }
                this.идтиНеРаньше = мир.getTime() + (long)(this.неВышло > 1 ? 200 : 40);
                this.делает = this.неВышло > 1 ? "не может дойти домой" : "идёт домой";
            }
            return;
        }
        this.неВышло = 0;
        if (идёт && !this.живёт) {
            return;
        }
        if (!this.живёт) {
            this.живёт = true;
            this.trip = -1;
            who.hurry(false);
            who.вплавь(false);
            this.жизнь.begin(who);
        }
        this.жизнь.tick(who);
    }

    static boolean reachedHome(BoryaEntity who, HomeMemory.Дом home) {
        return Math.hypot(who.getX()-home.x(),who.getZ()-home.z()) <= 6.0
                && who.getY() >= home.низ()-2 && who.getY() <= home.верх()+2;
    }

    BlockPos guideTarget(BoryaEntity who, ServerWorld world, HomeMemory.Дом home) {
        BlockPos entrance=who.шахта().вход();
        if (!entranceDone && entrance!=null && world.getWorldBorder().contains(entrance)
                && world.isInBuildLimit(entrance) && entrance.getY()>who.getY()+2) return entrance;
        return BlockPos.ofFloored(home.x(),home.низ(),home.z());
    }

    private void stopGuide(BoryaEntity who) {
        if (trip>=0 && who.trip()==trip) who.stop();
        trip=-1;
    }

    private void guide(BoryaEntity who, ServerWorld world, HomeMemory.Дом home) {
        if (!guiding) {
            броситьЖизнь(who); stopGuide(who);
            guiding=true; entranceDone=false; guideGoal=null; guideFailures=0; идтиНеРаньше=0;
        }
        if (reachedHome(who,home)) {
            stopGuide(who); who.домДошёл(true); who.завершитьПутьИзШахты();
            сперваДомой=false; неВышло=0; guiding=false; делает="дома";
            return;
        }
        BlockPos entrance=who.шахта().вход();
        if (entrance!=null && who.squaredDistanceTo(net.minecraft.util.math.Vec3d.ofBottomCenter(entrance))<=16.0
                && Math.abs(who.getY()-entrance.getY())<=2) entranceDone=true;
        var owner=Threat.companionPlayer(who,-1.0);
        if (owner!=null && owner.squaredDistanceTo(who)>144.0) {
            stopGuide(who); делает="ждёт тебя по дороге домой"; return;
        }
        BlockPos goal=guideTarget(who,world,home);
        if (!goal.equals(guideGoal)) {
            stopGuide(who); guideGoal=goal; guideFailures=0; идтиНеРаньше=0;
        }
        if (trip>=0 && who.trip()==trip && who.цельХода()!=null) return;
        if (world.getTime()<идтиНеРаньше) return;
        if (trip>=0) guideFailures++;
        who.hurry(false); who.вплавь(false); who.строить(false); who.копатьЗаБлоками(false);
        trip=who.WalkTo(goal)?who.trip():-1;
        if (trip<0) guideFailures++;
        boolean exit=!entranceDone && goal.equals(entrance);
        делает=guideFailures>=2?"ищет другую дорогу домой":exit?"идёт к выходу из шахты":"ведёт тебя домой";
        идтиНеРаньше=world.getTime()+(guideFailures>=2?100:20);
        if (exit && guideFailures>=2) { entranceDone=true; guideGoal=null; }
    }

    @Override
    public void end(BoryaEntity who) {
        this.броситьЖизнь(who);
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }
        who.hurry(false);
        who.вплавь(false);
        this.trip = -1;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return !this.claims(who);
    }
}

