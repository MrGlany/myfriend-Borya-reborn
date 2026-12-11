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
    private boolean guideExcavating, naturalExhausted;
    private int naturalFailures, excavationFailures;
    private long progressAt;
    private double bestDistance;
    private final Set<BlockPos> surfaceProgress=new HashSet<>();
    private final Set<BlockPos> failedWaypoints = new java.util.LinkedHashSet<>();
    private net.donila.friend.move.Thinker exitSearch;
    private long nextSearchRemark;
    private final Set<BlockPos> failedExits = new java.util.LinkedHashSet<>();
    private final java.util.ArrayDeque<BlockPos> exitWaypoints = new java.util.ArrayDeque<>();
    private BlockPos connectedExit;
    private boolean partialAscent;
    public boolean ownsCaveRoute() { return guiding; }

    static boolean needsCaveExit(BoryaEntity who, ServerWorld world, HomeMemory.Дом home) {
        BlockPos at=who.getBlockPos();
        return !world.getDimension().hasCeiling() && !reachedHome(who,home)
                && (WalkerEntity.подЗемлёй(world,at) || home.низ()-at.getY()>6
                && world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,at.getX(),at.getZ())-at.getY()>6);
    }

    private void failExit(BlockPos pos) {
        if (pos==null) return;
        failedExits.add(pos);
        if (failedExits.size()>32) failedExits.remove(failedExits.iterator().next());
    }

    private void clearExitSearch() {
        if (exitSearch!=null && !exitSearch.ready()) exitSearch.drop();
        exitSearch=null;
    }

    private void clearWaypoints() { exitWaypoints.clear(); connectedExit=null; partialAscent=false; }

    private boolean atWaypoint(BoryaEntity who, BlockPos pos) {
        return who.getBlockPos().equals(pos) || who.getPos().squaredDistanceTo(net.minecraft.util.math.Vec3d.ofBottomCenter(pos))<1.0;
    }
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

    public boolean returningHome() { return !this.живёт; }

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
        this.делает = "идёт домой";
        this.сперваДомой = true;
        this.неВышло = 0;
        this.живёт = false;
        this.guiding = false;
        who.guideDigging(false);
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
        // The solo home order must use the same cave exit planning as escort.
        if (who.ведётДомойИзШахты() || who.caveSurfaceReached() || guiding || needsCaveExit(who,мир,дом)) { guide(who,мир,дом); return; }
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
        отДома = Math.hypot(who.getX() - дом.x(), who.getZ() - дом.z());
        if (reachedHome(who, дом) || !идёт && отДома <= 32.0 && this.неВышло > 1
                && who.getY() >= дом.низ()-2 && who.getY() <= дом.верх()+2) {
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
            this.делает = "дома";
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

    private void stopGuide(BoryaEntity who) {
        if (trip>=0 && who.trip()==trip) who.stop();
        trip=-1;
        who.guideDigging(false);
    }

    private boolean walkGuide(BoryaEntity who, BlockPos goal, boolean dig) {
        who.hurry(false); who.вплавь(false); who.строить(false); who.копатьЗаБлоками(false);
        who.guideDigging(dig);
        // The connected search selected an actual traversable cell, not a vague approach point.
        trip=(connectedExit!=null && !dig ? who.sendToExact(goal) : who.WalkTo(goal))?who.trip():-1;
        progressAt=who.getWorld().getTime();
        bestDistance=distanceTo(who,goal);
        surfaceProgress.clear(); surfaceProgress.add(who.getBlockPos());
        if (trip<0) who.guideDigging(false);
        return trip>=0;
    }

    private static double distanceTo(BoryaEntity who, BlockPos goal) {
        return who.getPos().distanceTo(net.minecraft.util.math.Vec3d.ofBottomCenter(goal));
    }

    private void failedNaturalRoute(BlockPos waypoint) {
        if (waypoint!=null) {
            failedWaypoints.add(waypoint);
            if (failedWaypoints.size()>32) failedWaypoints.remove(failedWaypoints.iterator().next());
        }
        failExit(connectedExit);
        clearWaypoints(); guideGoal=null; clearExitSearch();
        if (++naturalFailures>=4) naturalExhausted=true;
    }

    private void guide(BoryaEntity who, ServerWorld world, HomeMemory.Дом home) {
        if (!guiding) {
            броситьЖизнь(who); stopGuide(who);
            guiding=true; entranceDone=who.caveSurfaceReached() && net.donila.friend.move.Router.surfacePassage(world,who.getBlockPos());
            who.caveSurfaceReached(entranceDone); guideExcavating=false; naturalExhausted=false;
            guideGoal=null; guideFailures=0; naturalFailures=0; excavationFailures=0;
            clearExitSearch(); failedExits.clear(); failedWaypoints.clear(); clearWaypoints(); идтиНеРаньше=0;
            McFriend.LOGGER.info("Боря: путь домой — фаза {}",entranceDone?"поверхность":"поиск выхода");
        }
        if (reachedHome(who,home)) {
            stopGuide(who); who.домДошёл(true); who.завершитьПутьИзШахты();
            сперваДомой=false; неВышло=0; guiding=false; делает="дома";
            return;
        }
        if (!entranceDone && net.donila.friend.move.CaveExitSearch.openAir(world,who.getBlockPos(),who.getHeight())) {
            stopGuide(who); entranceDone=true; who.caveSurfaceReached(true); guideGoal=null; clearExitSearch(); clearWaypoints(); guideExcavating=false; идтиНеРаньше=0;
            McFriend.LOGGER.info("Боря: вышел на поверхность — теперь иду к дому");
        }
        // A genuine fall or emergency retreat may put us deep underground again.
        // Recover using the existing exit search instead of planning a deep shortcut.
        if (entranceDone && !net.donila.friend.move.Router.surfacePassage(world,who.getBlockPos())) {
            stopGuide(who); entranceDone=false; who.caveSurfaceReached(false);
            guideGoal=null; clearExitSearch(); clearWaypoints(); failedExits.clear(); failedWaypoints.clear();
            naturalExhausted=false; naturalFailures=0; excavationFailures=0; guideFailures=0; идтиНеРаньше=0;
        }
        // A home order is autonomous, including the underground variant.
        // Track physical progress even when the walker keeps returning partial routes.
        if (trip>=0 && who.trip()==trip && who.цельХода()!=null) {
            double remaining=guideGoal==null?0:distanceTo(who,guideGoal);
            if (remaining+0.75<bestDistance) { bestDistance=remaining; progressAt=world.getTime(); }
            // A legitimate surface detour may initially go away from home. New physical
            // cells count as progress, but revisiting the same loop does not.
            if (entranceDone && surfaceProgress.add(who.getBlockPos())) progressAt=world.getTime();
            if (world.getTime()-progressAt<240) return;
            McFriend.LOGGER.info("Боря: путь домой зациклился у {}, меняю маршрут к {}",who.getBlockPos(),guideGoal);
        }
        if (trip>=0) {
            stopGuide(who);
            if (!entranceDone && guideGoal!=null) {
                if (connectedExit!=null && atWaypoint(who,guideGoal)) {
                    guideGoal=null;
                } else if (guideExcavating) {
                    failExit(guideGoal); guideGoal=null; excavationFailures++;
                    идтиНеРаньше=world.getTime()+20;
                } else {
                    failedNaturalRoute(guideGoal);
                    идтиНеРаньше=world.getTime()+20;
                }
            } else if (entranceDone) {
                guideFailures++;
                идтиНеРаньше=world.getTime()+Math.min(200,40L*guideFailures);
            }
        }
        if (world.getTime()<идтиНеРаньше) return;
        if (entranceDone) {
            guideGoal=BlockPos.ofFloored(home.x(),home.низ(),home.z());
            делает="идёт домой";
            walkGuide(who,guideGoal,false);
            идтиНеРаньше=world.getTime()+40;
            return;
        }
        // Do not chase an old mine entrance blindly: it is only an exit
        // if the connected, non-destructive graph actually reaches open air.
        // Follow the connected search's checkpoints, rather than repeatedly
        // asking the greedy planner for the distant surface coordinate.
        if (connectedExit!=null) {
            while (!exitWaypoints.isEmpty() && atWaypoint(who,exitWaypoints.peekFirst())) exitWaypoints.removeFirst();
            if (!exitWaypoints.isEmpty()) {
                guideGoal=exitWaypoints.removeFirst(); guideExcavating=false;
                делает="идёт к выходу из шахты";
                if (walkGuide(who,guideGoal,false)) return;
            }
            if (partialAscent && atWaypoint(who,connectedExit)) {
                McFriend.LOGGER.info("Боря: поднялся по естественному проходу в {}, теперь прокладываю выход",connectedExit.toShortString());
                clearWaypoints(); guideGoal=null; clearExitSearch(); naturalExhausted=true;
            } else {
                failedNaturalRoute(guideGoal);
                идтиНеРаньше=world.getTime()+20; return;
            }
        }
        if (!naturalExhausted) {
        if (exitSearch==null) {
            exitSearch=net.donila.friend.move.Thinker.startCave(world,who.getBlockPos(),who.body(),failedExits,who.navigationBans(),failedWaypoints);
            nextSearchRemark=world.getTime()+60;
            McFriend.LOGGER.info("Боря: начинаю связный поиск выхода из {}",who.getBlockPos().toShortString());
        }
        if (!exitSearch.ready()) {
            делает="ищет естественный выход";
            if (world.getTime()>=nextSearchRemark && Threat.companionPlayer(who,12.0)!=null && !who.bubble().говорит()) {
                nextSearchRemark=world.getTime()+160;
                net.donila.friend.talk.Remark.сказать(who,McFriend.id("cave_exit_think"),this);
            }
            return;
        }
        var result=exitSearch.caveResult();
        if (exitSearch.deferred() || result==null || !exitSearch.freshCave(world,who.getBlockPos())) {
            clearExitSearch(); идтиНеРаньше=world.getTime()+20; return;
        }
        BlockPos open=result.exit();
        BlockPos higher=result.ascent();
        McFriend.LOGGER.info("Боря: поиск выхода завершён — {} клеток, {} мс фонового поиска, чанков={}, лимит={}, выход={}, подъём={}",
                result.expanded(),Math.round(exitSearch.spent()),exitSearch.chunks(),result.limited(),open,higher);
        if (open!=null || higher!=null) {
            var path=result.path();
            partialAscent=open==null;
            if (open==null) open=higher;
            connectedExit=open;
            // Small chunks retain the bend of a corridor and allow real detours.
            for (int i=3;i<path.size();i+=4) exitWaypoints.add(path.get(i));
            if (exitWaypoints.isEmpty() || !open.equals(exitWaypoints.peekLast())) exitWaypoints.add(open);
            clearExitSearch();
            McFriend.LOGGER.info("Боря: нашёл {}, {}, {} шагов, {} контрольных точек",partialAscent?"проход выше":"естественный выход",open.toShortString(),path.size(),exitWaypoints.size());
            guideGoal=exitWaypoints.removeFirst(); guideExcavating=false; делает="идёт к выходу из шахты";
            if (walkGuide(who,guideGoal,false)) return;
            failedNaturalRoute(guideGoal);
            идтиНеРаньше=world.getTime()+20; return;
        }
        naturalExhausted=true; clearExitSearch();
        }
        // No connected exit found within the bounded loaded search. Only now
        // try an upward staircase to an open surface away from the house.
        guideGoal=net.donila.friend.move.CaveExitSearch.digTarget(world,who.getBlockPos(),
                home.x(),home.z(),who.getHeight(),failedExits);
        guideExcavating=true;
        who.guideDigging(true);
        if (guideGoal!=null && excavationFailures<4 && (who.естьКирка() || who.body().laying().allowed())) {
            McFriend.LOGGER.info("Боря: связный поиск не дал выхода, пробую безопасный подъём к {}",guideGoal.toShortString());
            делает="прокладывает лестницу наверх";
            if (walkGuide(who,guideGoal,true)) return;
            failExit(guideGoal); guideGoal=null; excavationFailures++;
            идтиНеРаньше=world.getTime()+20; return;
        }
        who.guideDigging(false);
        делает="не может дойти домой";
        McFriend.LOGGER.info("Боря: пока нет доступного выхода или инструмента, повторю поиск позже");
        clearExitSearch(); guideGoal=null; guideExcavating=false;
        naturalExhausted=false; naturalFailures=0; excavationFailures=0;
        failedExits.clear(); failedWaypoints.clear();
        идтиНеРаньше=world.getTime()+300;
    }

    @Override
    public void end(BoryaEntity who) {
        who.guideDigging(false);
        clearExitSearch();
        clearWaypoints(); guiding=false;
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

