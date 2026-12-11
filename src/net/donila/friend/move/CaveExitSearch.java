package net.donila.friend.move;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.BlockView;

/** Loaded-only connected cave search using the actual non-destructive movement graph.
 * Bounded per tick and in total; not a claim that every possible exit is known. */
public final class CaveExitSearch {
    private static final int RADIUS=128, MAX_CELLS=48000, PER_TICK=96;
    private static final long SLICE_NS=3_000_000L;
    public static final int MAX_SLICES=1200;
    private record Frontier(BlockPos pos,double cost,int order) {}
    private final BlockView view;
    private final java.util.function.IntBinaryOperator topAt;
    private final java.util.function.Predicate<BlockPos> border;
    private final boolean ceiling;
    private final BlockPos origin;
    private final Moves.Body body;
    private final Set<BlockPos> excluded, blocked, settled=new HashSet<>();
    private final Set<Router.Leap> banned;
    private final Map<BlockPos,Double> best=new HashMap<>();
    private final PriorityQueue<Frontier> pending=new PriorityQueue<>(Comparator.comparingDouble(Frontier::cost).thenComparingInt(Frontier::order));
    private final Map<Long,Integer> surface=new HashMap<>();
    private int slices, expanded, order;
    private boolean limited;
    private BlockPos ascent;
    private int ascentDepth=Integer.MAX_VALUE;
    private final ArrayList<Move> moves=new ArrayList<>(32);
    private final Map<BlockPos, Move> previous = new HashMap<>();
    private BlockPos exit;
    private boolean finished;

    public CaveExitSearch(ServerWorld world,BlockPos origin,Moves.Body body,Set<BlockPos> excluded) {
        this(world,origin,body,excluded,Set.of(),Set.of());
    }

    public CaveExitSearch(ServerWorld world,BlockPos origin,Moves.Body body,Set<BlockPos> excluded,Set<Router.Leap> banned,Set<BlockPos> blocked) {
        this(LoadedView.wrap(world),(x,z)->world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z),
                world.getWorldBorder()::contains,world.getDimension().hasCeiling(),origin,body,excluded,banned,blocked);
    }

    /** Detached worker entry: no live world, entity or chunk manager reference. */
    CaveExitSearch(Snapshot snapshot, double west,double east,double north,double south,boolean ceiling,
                   BlockPos origin,Moves.Body body,Set<BlockPos> excluded,Set<Router.Leap> banned,Set<BlockPos> blocked) {
        this(snapshot,snapshot::top,p->p.getX()+1>west && p.getX()<east && p.getZ()+1>north && p.getZ()<south,
                ceiling,origin,body,excluded,banned,blocked);
    }

    private CaveExitSearch(BlockView view,java.util.function.IntBinaryOperator topAt,
                           java.util.function.Predicate<BlockPos> border,boolean ceiling,
                           BlockPos origin,Moves.Body body,Set<BlockPos> excluded,Set<Router.Leap> banned,Set<BlockPos> blocked) {
        this.view=view; this.topAt=topAt; this.border=border; this.ceiling=ceiling; this.origin=origin.toImmutable();
        this.body=body.digging(Moves.Digging.NO).laying(Moves.Laying.NO).afraidOfWater();
        this.excluded=Set.copyOf(excluded); this.banned=Set.copyOf(banned); this.blocked=Set.copyOf(blocked);
        if (LoadedView.known(view,origin)) enqueue(this.origin,0.0);
    }

    public boolean finished() { return finished; }
    public BlockPos exit() { return exit; }
    public int expanded() { return expanded; }
    public int slices() { return slices; }
    public boolean limited() { return limited; }
    /** A real, connected ascent, not a purported exit. Only useful if the search was cut short. */
    public BlockPos ascent() { return finished && limited && exit==null ? ascent : null; }

    private int depth(BlockPos pos) {
        long key=((long)pos.getX()<<32) | (pos.getZ()&0xffffffffL);
        int top=surface.computeIfAbsent(key,k->topAt.applyAsInt(pos.getX(),pos.getZ()));
        return top==Integer.MIN_VALUE?Integer.MAX_VALUE:Math.max(0,top-pos.getY());
    }

    private void enqueue(BlockPos pos,double cost) {
        // Dijkstra on the movement graph: the first settled open-air cell has
        // the lowest accumulated movement and danger cost in the explored graph.
        best.put(pos,cost);
        pending.add(new Frontier(pos,cost,order++));
    }

    /** Keep the connected route, including detours away from the destination. */
    public List<BlockPos> path() {
        return pathTo(exit);
    }

    public List<BlockPos> ascentPath() { return pathTo(ascent()); }

    private List<BlockPos> pathTo(BlockPos target) {
        return routeTo(target).moves().stream().map(Move::to).toList();
    }

    /** Return the actual non-destructive moves, not a series of new route requests. */
    public Route route() { return routeTo(exit!=null?exit:ascent()); }

    private Route routeTo(BlockPos target) {
        if(target==null)return Route.NONE;
        var path=new ArrayDeque<Move>();
        for(BlockPos at=target;!at.equals(origin);){
            Move move=previous.get(at);
            if(move==null)return Route.NONE;
            path.addFirst(move);at=move.from();
        }
        return new Route(List.copyOf(path),true,expanded,!limited,0);
    }

    public void advance() {
        if (finished) return;
        slices++;
        long start=System.nanoTime();
        for(int i=0;i<PER_TICK && !pending.isEmpty() && best.size()<MAX_CELLS;i++) {
            Frontier node=pending.remove();
            BlockPos at=node.pos();
            if (node.cost()>best.getOrDefault(at,Double.POSITIVE_INFINITY) || !settled.add(at)) {
                if (System.nanoTime()-start>=SLICE_NS) break;
                continue;
            }
            expanded++;
            int depth=depth(at);
            if (!excluded.contains(at) && depth==0 && openAir(at)) {
                exit=at; finished=true; pending.clear(); return;
            }
            if (!excluded.contains(at) && depth!=Integer.MAX_VALUE && at.getY()>=origin.getY()+4 && depth<=depth(origin)-4
                    && depth<ascentDepth && Terrain.standable(view,at,body.height())
                    && view.getFluidState(at).isEmpty()) {
                ascent=at; ascentDepth=depth;
            }
            moves.clear(); Moves.from(view,at,body,moves);
            for(Move move:moves) {
                BlockPos to=move.to();
                if (move.kind()==Move.Kind.DIG || move.kind()==Move.Kind.DRY_SHAFT
                        || Moves.placed(move)!=null || !move.breaks().isEmpty()
                        || Math.abs(to.getX()-origin.getX())>RADIUS || Math.abs(to.getZ()-origin.getZ())>RADIUS
                        || !border.test(to) || !LoadedView.known(view,to)
                        || !LoadedView.known(view,to.up()) || best.size()>=MAX_CELLS
                        || settled.contains(to) || blocked.contains(to)
                        || banned.contains(new Router.Leap(at,to))) continue;
                double cost=node.cost()+move.cost()+body.danger().toll(to,body.walkCost());
                if (!Double.isFinite(cost) || cost>=best.getOrDefault(to,Double.POSITIVE_INFINITY)) continue;
                BlockPos cell=to.toImmutable();
                previous.put(cell,new Move(at.toImmutable(),cell,move.cost(),move.kind(),List.copyOf(move.breaks())));
                enqueue(cell,cost);
            }
            if (System.nanoTime()-start>=SLICE_NS) break;
        }
        limited=!pending.isEmpty() && (best.size()>=MAX_CELLS || slices>=MAX_SLICES);
        finished=pending.isEmpty() || limited;
    }

    void finishLimited() { if (!finished) { limited=true; finished=true; } }

    private boolean openAir(BlockPos feet) {
        return !ceiling && border.test(feet) && LoadedView.known(view,feet) && LoadedView.known(view,feet.up())
                && view.getFluidState(feet).isEmpty() && view.getFluidState(feet.down()).isEmpty()
                && Terrain.standable(view,feet,body.height());
    }

    public static boolean openAir(ServerWorld world,BlockPos feet,double height) {
        if (world.getDimension().hasCeiling() || !world.getWorldBorder().contains(feet)
                || !world.isChunkLoaded(feet.getX()>>4,feet.getZ()>>4)
                || feet.getY()<world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,feet.getX(),feet.getZ())) return false;
        BlockView view=LoadedView.wrap(world);
        return LoadedView.known(view,feet) && LoadedView.known(view,feet.up())
                && view.getFluidState(feet).isEmpty() && view.getFluidState(feet.down()).isEmpty()
                && Terrain.standable(view,feet,height);
    }

    /** Choose dry higher ground, never the column of the remembered house. */
    public static BlockPos digTarget(ServerWorld world,BlockPos from,double homeX,double homeZ,double height,Set<BlockPos> excluded) {
        if (world.getDimension().hasCeiling()) return null;
        BlockPos best=null; double score=Double.POSITIVE_INFINITY;
        for(int dx=-20;dx<=20;dx+=4) for(int dz=-20;dz<=20;dz+=4) {
            int x=from.getX()+dx,z=from.getZ()+dz;
            if (Math.hypot(x+0.5-homeX,z+0.5-homeZ)<12 || !world.isChunkLoaded(x>>4,z>>4)) continue;
            int y=world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z);
            if (y<=from.getY()+2) continue;
            BlockPos pos=new BlockPos(x,y,z);
            if (excluded.contains(pos) || !openAir(world,pos,height)) continue;
            double gap=Math.hypot(dx,dz),rise=y-from.getY();
            double cost=rise*2+Math.abs(gap-Math.min(20,rise)) + gap*0.25;
            if (cost<score) { score=cost;best=pos; }
        }
        return best;
    }
}
