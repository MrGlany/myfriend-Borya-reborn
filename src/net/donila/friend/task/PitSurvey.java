package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

/** Flood the actual bounded cavity below each candidate rim, including air under beds/floors. */
final class PitSurvey {
    private static final int RADIUS=6, DEPTH=6;
    private PitSurvey() {}

    static List<CraterSite.Cell> plan(BoryaEntity who,ServerWorld world,BlockPos seed) {
        if (!ground(world,seed) || !WorldAccess.available(world,seed.up())
                || !world.getBlockState(seed.up()).isAir()) return List.of();
        boolean home=HomeDamage.nearHome(who,world,seed);
        int ceiling=home?HomeDamage.manualFloor(who,world,seed):Integer.MAX_VALUE;
        List<CraterSite.Cell> best=List.of();
        for(int rise=1;rise<=DEPTH+1 && seed.getY()+rise<=ceiling;rise++) {
            var candidate=atLevel(who,world,seed,seed.getY()+rise,home);
            // Lower layers can be entirely covered; check the higher rim too.
            // A lateral/deep escape still rejects each higher flood because it
            // traverses the same lower cells.
            if(candidate.isEmpty()) continue;
            if(rise>DEPTH) return List.of();
            best=candidate;
        }
        return best;
    }

    private static boolean ground(ServerWorld world,BlockPos pos) {
        // Previously repaired dirt is just as valid a floor as generated dirt.
        return WorldAccess.available(world,pos) && CraterSite.terrain(world.getBlockState(pos));
    }

    private static boolean boundary(ServerWorld world,BlockPos pos) {
        if(!WorldAccess.available(world,pos)) return false;
        var state=world.getBlockState(pos);
        return state.getFluidState().isEmpty() && !state.getCollisionShape(world,pos).isEmpty();
    }

    private static List<CraterSite.Cell> atLevel(BoryaEntity who,ServerWorld world,BlockPos seed,int level,boolean home) {
        Set<BlockPos> seen=new HashSet<>(), fill=new HashSet<>();
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        queue.add(seed.up());seen.add(seed.up());
        boolean rim=false, exposed=false;
        while(!queue.isEmpty()) {
            BlockPos pos=queue.removeFirst();
            if(!WorldAccess.available(world,pos)) return List.of();
            if(boundary(world,pos)) {
                if(pos.getY()==level && (ground(world,pos) || home && world.getBlockState(pos).isSolidBlock(world,pos))) rim=true;
                continue;
            }
            if(!world.getBlockState(pos).isAir() || Math.abs(pos.getX()-seed.getX())>=RADIUS
                    || Math.abs(pos.getZ()-seed.getZ())>=RADIUS || level-pos.getY()>=DEPTH
                    || pos.getSquaredDistance(seed)>CraterSite.RADIUS*CraterSite.RADIUS
                    || Placed.of(world).есть(pos) || !WorldAccess.autonomous(who,world,pos,WorldAccess.Action.PLACE)) return List.of();
            fill.add(pos);
            if(fill.size()>CraterSite.LIMIT) return List.of();
            if(world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,pos.getX(),pos.getZ())<=level) exposed=true;
            for(Direction dir:Direction.values()) {
                BlockPos next=pos.offset(dir);
                if(next.getY()>level) continue;
                if(dir==Direction.DOWN && boundary(world,next) && !ground(world,next)) {
                    // A solid house foundation may support fill, but do not fill
                    // arbitrary wooden rooms or underground structures outside home.
                    if(!home || !world.getBlockState(next).isSolidBlock(world,next)) return List.of();
                }
                if(seen.add(next)) queue.addLast(next);
            }
        }
        if(!rim || !exposed && !home) return List.of();
        List<CraterSite.Cell> cells=new ArrayList<>();
        for(BlockPos pos:fill) cells.add(new CraterSite.Cell(pos,!fill.contains(pos.up())));
        return List.copyOf(cells);
    }
}
