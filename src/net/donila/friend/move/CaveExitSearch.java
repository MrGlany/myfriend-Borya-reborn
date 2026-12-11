package net.donila.friend.move;

import java.util.ArrayDeque;
import java.util.ArrayList;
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
    private static final int RADIUS=128, MAX_CELLS=24000, PER_TICK=96;
    private static final long SLICE_NS=1_500_000L;
    private final ServerWorld world;
    private final BlockView view;
    private final BlockPos origin;
    private final Moves.Body body;
    private final Set<BlockPos> excluded, seen=new HashSet<>();
    private final ArrayDeque<BlockPos> pending=new ArrayDeque<>();
    private final ArrayList<Move> moves=new ArrayList<>(32);
    private final Map<BlockPos, BlockPos> previous = new HashMap<>();
    private BlockPos exit;
    private boolean finished;

    public CaveExitSearch(ServerWorld world,BlockPos origin,Moves.Body body,Set<BlockPos> excluded) {
        this.world=world; this.view=LoadedView.wrap(world); this.origin=origin.toImmutable();
        this.body=body.digging(Moves.Digging.NO).laying(Moves.Laying.NO).afraidOfWater();
        this.excluded=Set.copyOf(excluded);
        if (LoadedView.known(view,origin)) { pending.add(this.origin); seen.add(this.origin); }
    }

    public boolean finished() { return finished; }
    public BlockPos exit() { return exit; }

    /** Keep the connected route, including detours away from the destination. */
    public List<BlockPos> path() {
        if (exit == null) return List.of();
        var path = new ArrayDeque<BlockPos>();
        for (BlockPos at=exit; at!=null && !at.equals(origin); at=previous.get(at)) path.addFirst(at);
        return List.copyOf(path);
    }

    public void advance() {
        if (finished) return;
        long start=System.nanoTime();
        for(int i=0;i<PER_TICK && !pending.isEmpty() && seen.size()<MAX_CELLS;i++) {
            BlockPos at=pending.removeFirst();
            if (!excluded.contains(at) && openAir(world,at,body.height())) {
                exit=at; finished=true; pending.clear(); return;
            }
            moves.clear(); Moves.from(view,at,body,moves);
            for(Move move:moves) {
                BlockPos to=move.to();
                if (move.kind()==Move.Kind.DIG || move.kind()==Move.Kind.DRY_SHAFT
                        || Moves.placed(move)!=null || !move.breaks().isEmpty()
                        || Math.abs(to.getX()-origin.getX())>RADIUS || Math.abs(to.getZ()-origin.getZ())>RADIUS
                        || !world.getWorldBorder().contains(to) || !LoadedView.known(view,to)
                        || !LoadedView.known(view,to.up()) || seen.size()>=MAX_CELLS) continue;
                if (seen.add(to.toImmutable())) {
                    BlockPos cell=to.toImmutable();
                    previous.put(cell,at);
                    pending.addLast(cell);
                }
            }
            if (System.nanoTime()-start>=SLICE_NS) break;
        }
        finished=pending.isEmpty() || seen.size()>=MAX_CELLS;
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
