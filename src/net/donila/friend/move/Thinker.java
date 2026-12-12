package net.donila.friend.move;

import java.util.ArrayDeque;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;
import net.donila.friend.McFriend;
import net.donila.friend.mind.Settings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Bounded server-thread capture pipeline and cancellable background route search. */
public final class Thinker {
    private static final int CAPTURE_QUEUE = 4, SEARCH_QUEUE = 2, CAPTURE_TIMEOUT_TICKS = 240;
    private static final ArrayDeque<Thinker> CAPTURES = new ArrayDeque<>();
    private static ThreadPoolExecutor pool;
    private static MinecraftServer server;
    private static long lastTickNanos;
    private static NavigationProfile profile = NavigationProfile.BALANCED;
    private static final LongAdder REJECTED = new LongAdder(), COMPLETED = new LongAdder(), CANCELLED = new LongAdder();
    private static final LongAdder VISITED = new LongAdder(), WORK_NANOS = new LongAdder();
    public record Diagnostics(int captures, int queued, int running, long completed, long deferred, long cancelled, long visited, long workNanos) {}

    /** Read on the server thread; worker counters are monotonic within a server session. */
    public static Diagnostics diagnostics() {
        return new Diagnostics(CAPTURES.size(), pool == null ? 0 : pool.getQueue().size(),
                pool == null ? 0 : pool.getActiveCount(), COMPLETED.sum(), REJECTED.sum(), CANCELLED.sum(), VISITED.sum(), WORK_NANOS.sum());
    }

    public static volatile boolean ПО_РАБОТЕ = false;

    private final BlockPos from, goal;
    private final Moves.Body body;
    private final double cap;
    private final boolean aiming, byWork;
    private final NavigationProfile limits;
    private final Set<BlockPos> sticky, gone, put, dry;
    private final Set<Router.Leap> banned;
    private final int submitted;
    private final long submittedNanos = System.nanoTime();
    private Snapshot.Builder builder;
    private volatile Snapshot snapshot;
    private volatile Route answer = Route.NONE;
    private volatile boolean ready, dropped, deferred, edged;
    private volatile double spent;
    private volatile long workerStarted;
    private volatile String chose = "";
    private volatile int chunks;
    private final Runnable job = this::chew;
    private boolean cave;
    private BlockPos caveDestination;
    private boolean surfaceOnly;
    private Set<BlockPos> caveExcluded=Set.of(), caveBlocked=Set.of();
    private double west,east,north,south;
    private boolean ceiling;
    private volatile CaveResult caveResult;

    public record CaveResult(BlockPos exit,BlockPos ascent,Route route,int expanded,boolean limited,int probedExits,boolean surfaceVerified) {
        public java.util.List<BlockPos> path(){return route.moves().stream().map(Move::to).toList();}
    }

    private Thinker(BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming,
                    Set<BlockPos> sticky, Set<Router.Leap> banned, Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
        this.from = from.toImmutable();
        this.goal = goal.toImmutable();
        var dig = body.digging();
        var lay = body.laying();
        this.body = body.digging(new Moves.Digging(dig.allowed(), dig.tool().copy(), dig.mining(), dig.haste(),
                dig.kit(), dig.only(), dig.underfoot(), dig.shaft(), Set.copyOf(dig.own()), Set.copyOf(dig.чужое())))
                .laying(new Moves.Laying(lay.allowed(), lay.brick().copy(), lay.state(), lay.stock(), lay.careful(), lay.allowedCells()))
                .danger(new Danger(java.util.List.copyOf(body.danger().где())));
        this.cap = cap;
        this.aiming = aiming;
        this.byWork = ПО_РАБОТЕ;
        this.limits = profile;
        this.sticky = Set.copyOf(sticky);
        this.banned = Set.copyOf(banned);
        this.gone = Set.copyOf(gone);
        this.put = Set.copyOf(put);
        this.dry = Set.copyOf(dry);
        this.submitted = server == null ? 0 : server.getTicks();
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(Thinker::startServer);
        ServerTickEvents.END_SERVER_TICK.register(Thinker::captureTick);
        ServerLifecycleEvents.SERVER_STOPPING.register(Thinker::stopServer);
    }

    private static void startServer(MinecraftServer instance) {
        server = instance;
        lastTickNanos = 0;
        COMPLETED.reset(); REJECTED.reset(); CANCELLED.reset(); VISITED.reset(); WORK_NANOS.reset();
        profile = NavigationProfile.parse(Settings.get().navigationProfile);
        int threads = profile.workers(Runtime.getRuntime().availableProcessors());
        pool = new ThreadPoolExecutor(threads, threads, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(SEARCH_QUEUE), job -> {
                    Thread t = new Thread(job, "McFriend route search");
                    t.setDaemon(true);
                    t.setPriority(Thread.NORM_PRIORITY - 1);
                    return t;
                });
        McFriend.LOGGER.info("Navigation profile {}: {} workers, radius {}, sections {}", profile, threads, profile.radius, profile.sections);
    }

    private static void stopServer(MinecraftServer instance) {
        if (server != instance) return;
        for (Thinker t : CAPTURES) { t.dropped = true; t.builder = null; }
        CAPTURES.clear();
        if (pool != null) {
            pool.shutdownNow(); // search checks interruption between bounded slices
            pool = null;
        }
        server = null;
    }

    private static void captureTick(MinecraftServer instance) {
        if (server != instance || pool == null) return;
        long now = System.nanoTime();
        boolean lagging = lastTickNanos != 0 && now - lastTickNanos > 65_000_000L;
        lastTickNanos = now;
        long deadline = now + profile.captureBudgetNanos(lagging);
        int count = 0;
        while (!CAPTURES.isEmpty() && count < profile.captureColumns(lagging) && System.nanoTime() < deadline) {
            Thinker t = CAPTURES.removeFirst();
            if (t.dropped) { t.builder = null; continue; }
            boolean timedOut = instance.getTicks() - t.submitted > CAPTURE_TIMEOUT_TICKS;
            try {
                if (!timedOut) t.builder.captureOne();
                count++;
                if (!timedOut && !t.builder.done()) {
                    CAPTURES.addLast(t); // round-robin: one column per request
                    continue;
                }
                t.snapshot = t.builder.finish();
                t.builder = null;
                t.chunks = t.snapshot.size();
                if (t.chunks == 0) { t.defer(); continue; }
                pool.execute(t.job);
            } catch (RejectedExecutionException full) {
                t.defer();
            } catch (RuntimeException failure) {
                McFriend.LOGGER.warn("Navigation capture failed", failure);
                t.defer();
            }
        }
        if (instance.getTicks() % 1200 == 0 && (COMPLETED.sum() + REJECTED.sum()) > 0) {
            McFriend.LOGGER.debug("Navigation: capture={}, queued={}, running={}, completed={}, deferred={}, cancelled={}",
                    CAPTURES.size(), pool.getQueue().size(), pool.getActiveCount(), COMPLETED.sum(), REJECTED.sum(), CANCELLED.sum());
        }
    }

    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming) {
        return start(level, from, goal, body, cap, aiming, Set.of());
    }
    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky) {
        return start(level, from, goal, body, cap, aiming, sticky, Set.of());
    }
    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky, Set<Router.Leap> banned) {
        return start(level, from, goal, body, cap, aiming, sticky, banned, Set.of(), Set.of());
    }
    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky, Set<Router.Leap> banned, Set<BlockPos> gone, Set<BlockPos> put) {
        return start(level, from, goal, body, cap, aiming, sticky, banned, gone, put, Set.of());
    }
    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky, Set<Router.Leap> banned, Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
        return start(level,from,goal,body,cap,aiming,sticky,banned,gone,put,dry,false);
    }

    public static Thinker start(World level, BlockPos from, BlockPos goal, Moves.Body body, double cap, boolean aiming, Set<BlockPos> sticky, Set<Router.Leap> banned, Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry, boolean surfaceOnly) {
        Thinker t = new Thinker(from, goal, body, cap, aiming, sticky, banned, gone, put, dry);
        t.surfaceOnly=surfaceOnly;
        if (!(level instanceof ServerWorld world) || server == null || world.getServer() != server || !server.isOnThread()
                || pool == null || CAPTURES.size() >= CAPTURE_QUEUE) {
            t.defer();
            return t;
        }
        t.builder = new Snapshot.Builder(level, from, t.limits.radius, t.limits.sections);
        CAPTURES.addLast(t);
        return t;
    }

    /** Use the same bounded capture queue and worker pool as ordinary routes. */
    public static Thinker startCave(ServerWorld world,BlockPos from,Moves.Body body,Set<BlockPos> excluded,
                                   Set<Router.Leap> banned,Set<BlockPos> blocked) {
        return startCave(world,from,null,body,excluded,banned,blocked);
    }

    public static Thinker startCave(ServerWorld world,BlockPos from,BlockPos destination,Moves.Body body,
                                   Set<BlockPos> excluded,Set<Router.Leap> banned,Set<BlockPos> blocked) {
        Thinker t=new Thinker(from,from,body,0,false,Set.of(),banned,Set.of(),Set.of(),Set.of());
        t.cave=true;t.caveDestination=destination==null?null:destination.toImmutable();
        t.caveExcluded=Set.copyOf(excluded);t.caveBlocked=Set.copyOf(blocked);
        if (server==null || world.getServer()!=server || !server.isOnThread() || pool==null || CAPTURES.size()>=CAPTURE_QUEUE) {
            t.defer(); return t;
        }
        var border=world.getWorldBorder();
        t.west=border.getBoundWest(); t.east=border.getBoundEast();
        t.north=border.getBoundNorth(); t.south=border.getBoundSouth();
        t.ceiling=world.getDimension().hasCeiling();
        t.builder=new Snapshot.Builder(world,from,Math.min(128,t.limits.radius),t.limits.sections);
        CAPTURES.addLast(t);
        return t;
    }

    private void defer() {
        builder = null;
        snapshot = null;
        deferred = true;
        REJECTED.increment();
        ready = true;
    }

    private void chew() {
        if (dropped || Thread.currentThread().isInterrupted()) return;
        workerStarted = System.nanoTime();
        try {
            Snapshot view = snapshot;
            if (cave) { chewCave(view); return; }
            Router.Search search = Router.begin(view, from, goal, body).surfaceOnly(surfaceOnly);
            search.pending(gone, put, dry);
            if (!sticky.isEmpty()) search.sticky(sticky, 0.5);
            if (!banned.isEmpty()) search.avoid(banned);
            if (aiming) search.cap(limits.longNodes);
            long began = System.nanoTime();
            boolean cut = false;
            while (!dropped && !Thread.currentThread().isInterrupted()) {
                boolean over = byWork ? search.thinkUpTo(search.visited() + 250) : search.think(12.0);
                spent = (System.nanoTime() - began) / 1_000_000.0;
                if (over) break;
                if (aiming && view.unknown() >= 20000) { edged = true; break; }
                if (spent >= (aiming ? limits.longMillis : limits.normalMillis)) { cut = true; break; }
                double soft = aiming && cap > 0 ? Math.max(cap, 300) : cap;
                if (soft > 0 && spent >= soft && !search.aiming().isEmpty()) break;
            }
            if (dropped || Thread.currentThread().isInterrupted()) return;
            Route aimed = (aiming || cut) && !search.reached() ? search.aiming() : Route.NONE;
            answer = !aimed.isEmpty() ? aimed : search.route();
            chose = search.candidates();
            if (!answer.reached() && !aiming && from.getSquaredDistance(goal) <= 16*16)
                logNearbyDoors(view);
            VISITED.add(search.visited());
            WORK_NANOS.add((long)(spent * 1_000_000.0));
            COMPLETED.increment();
            ready = true;
        } catch (RuntimeException failure) {
            McFriend.LOGGER.error("Navigation worker failed", failure);
            deferred = true;
            ready = true;
        }
    }

    /** Bounded diagnostics on the same detached snapshot, not another pathfinder.
     * Only for a failed nearby target, no world mutation or chunk loading. */
    private void logNearbyDoors(Snapshot view) {
        int count=0;
        for (BlockPos p : BlockPos.iterate(goal.add(-6,-3,-6),goal.add(6,2,6))) {
            if (dropped || Thread.currentThread().isInterrupted()) return;
            var state=view.getBlockState(p);
            if (!(state.getBlock() instanceof net.minecraft.block.DoorBlock)
                    || state.get(net.minecraft.block.DoorBlock.HALF)!=net.minecraft.block.enums.DoubleBlockHalf.LOWER) continue;
            BlockPos door=p.toImmutable();
            StringBuilder details=new StringBuilder();
            for (var side:net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                for (int dy=-2;dy<=1;dy++) {
                    BlockPos cell=door.offset(side).up(dy);
                    if (!Terrain.standable(view,cell,body.height())) continue;
                    var moves=new java.util.ArrayList<Move>();
                    Moves.from(view,cell,body,moves);
                    boolean in=moves.stream().anyMatch(m -> m.to().equals(door));
                    details.append(side).append(':').append(dy).append('=').append(in)
                            .append('(').append(view.getBlockState(cell).getBlock().toString()).append(") ");
                }
            }
            McFriend.LOGGER.info("Ходок: близкая цель {} не достигнута; дверь {} {}, входы из опорных клеток: {}",
                    goal.toShortString(),door.toShortString(),state,details);
            if (++count>=4) break;
        }
    }

    private void chewCave(Snapshot view) {
        var search=new CaveExitSearch(view,west,east,north,south,ceiling,from,caveDestination,body,caveExcluded,banned,caveBlocked);
        long began=System.nanoTime();
        while (!dropped && !Thread.currentThread().isInterrupted() && !search.finished()) {
            search.advance();
            spent=(System.nanoTime()-began)/1_000_000.0;
            if (spent>=Math.max(3000,limits.longMillis*2)) search.finishLimited();
        }
        if (dropped || Thread.currentThread().isInterrupted()) return;
        caveResult=new CaveResult(search.exit(),search.ascent(),search.route(),search.expanded(),search.limited(),search.probedExits(),search.surfaceVerified());
        VISITED.add(search.expanded()); WORK_NANOS.add((long)(spent*1_000_000.0)); COMPLETED.increment();
        ready=true;
    }

    public CaveResult caveResult() { return caveResult; }

    /** Called only after ready: no concurrent reads of the snapshot's local cache. */
    public boolean freshCave(World live,BlockPos current) {
        Snapshot view=snapshot; CaveResult result=caveResult;
        if (!ready || view==null || result==null || !from.equals(current)) return false;
        if (!view.matches(live,from) || !view.matches(live,from.up()) || !view.matches(live,from.down())) return false;
        if (result.route().isEmpty()) return true;
        BlockPos first=result.route().move(0).to();
        return view.matches(live,first) && view.matches(live,first.up()) && view.matches(live,first.down());
    }

    /** Result freshness guard for a newly starting (not speculative) route. */
    public boolean fresh(World live, Route route) {
        Snapshot view = snapshot;
        if (view == null || route.isEmpty()) return true;
        Move first = route.move(0);
        for (BlockPos p : new BlockPos[]{first.from(), first.from().down(), first.from().up(),
                first.to(), first.to().down(), first.to().up()})
            if (!view.matches(live, p)) return false;
        return true;
    }

    public boolean ready() { return ready; }
    public boolean deferred() { return deferred; }
    public Route answer() { return answer; }
    public BlockPos from() { return from; }
    public double spent() { return spent; }
    public int chunks() { return chunks; }
    public boolean edged() { return edged; }
    public String chose() { return chose; }
    public double waitingMillis() { return Math.max(0, ((workerStarted == 0 ? System.nanoTime() : workerStarted) - submittedNanos) / 1_000_000.0); }

    public void drop() {
        if (dropped) return;
        dropped = true;
        CANCELLED.increment();
        if (server != null && server.isOnThread()) {
            CAPTURES.remove(this);
            builder = null;
            if (pool != null) pool.remove(job);
        }
    }
}
