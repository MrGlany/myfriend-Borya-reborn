package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Bounded, conservative basin detection. Never flood-fill underground air. */
final class PitSurvey {
    private static final int RADIUS=6, DEPTH=6;
    private static final int UNKNOWN=Integer.MIN_VALUE;

    private PitSurvey() {}

    static List<CraterSite.Cell> plan(BoryaEntity who,ServerWorld world,BlockPos seed) {
        if (!WorldAccess.available(world,seed) || !natural(world,seed)
                || CraterSite.terrainSurface(world,seed.getX(),seed.getZ())!=seed.getY()) return List.of();
        Map<Long,Integer> heights=new HashMap<>();
        List<CraterSite.Cell> best=List.of();
        // Increase the repair level until reaching the first open spill edge.
        // Reject basins still enclosed at the maximum allowed depth.
        for(int rise=1;rise<=DEPTH+1;rise++) {
            List<CraterSite.Cell> candidate=atLevel(who,world,seed,seed.getY()+rise,heights);
            if(candidate.isEmpty()) return best;
            if(rise>DEPTH) return List.of();
            best=candidate;
        }
        return List.of();
    }

    private static int height(ServerWorld world,BlockPos pos,Map<Long,Integer> heights) {
        if(!WorldAccess.available(world,pos)) return UNKNOWN;
        long key=BlockPos.asLong(pos.getX(),0,pos.getZ());
        return heights.computeIfAbsent(key,k->CraterSite.terrainSurface(world,pos.getX(),pos.getZ()));
    }

    private static boolean natural(ServerWorld world,BlockPos pos) {
        return WorldAccess.available(world,pos) && CraterSite.terrain(world.getBlockState(pos))
                && !Placed.of(world).есть(pos);
    }

    private static List<CraterSite.Cell> atLevel(BoryaEntity who,ServerWorld world,BlockPos seed,int level,Map<Long,Integer> heights) {
        BlockPos start=new BlockPos(seed.getX(),level,seed.getZ());
        Set<BlockPos> seen=new HashSet<>(), fill=new HashSet<>();
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        List<CraterSite.Cell> cells=new ArrayList<>();
        queue.add(start);seen.add(start);
        while(!queue.isEmpty()) {
            BlockPos column=queue.removeFirst();
            int h=height(world,column,heights);
            if(h==UNKNOWN) return List.of();
            if(h>=level) {
                if(!natural(world,column)) return List.of();
                continue;
            }
            if(Math.abs(column.getX()-seed.getX())>=RADIUS || Math.abs(column.getZ()-seed.getZ())>=RADIUS
                    || level-h>DEPTH || !natural(world,new BlockPos(column.getX(),h,column.getZ()))) return List.of();
            for(int y=h+1;y<=level;y++) {
                BlockPos pos=new BlockPos(column.getX(),y,column.getZ());
                if(!WorldAccess.available(world,pos)||!world.getBlockState(pos).isAir()
                        || Placed.of(world).есть(pos)||!WorldAccess.autonomous(who,world,pos,WorldAccess.Action.PLACE)
                        || pos.getSquaredDistance(seed)>CraterSite.RADIUS*CraterSite.RADIUS) return List.of();
                fill.add(pos);cells.add(new CraterSite.Cell(pos,y==level));
                if(cells.size()>CraterSite.LIMIT) return List.of();
            }
            for(Direction dir:Direction.Type.HORIZONTAL) {
                BlockPos neighbor=column.offset(dir);
                if(seen.add(neighbor)) queue.addLast(neighbor);
            }
        }
        // A tunnel or open side at any depth invalidates this entire level.
        for(BlockPos pos:fill) for(Direction dir:Direction.Type.HORIZONTAL) {
            BlockPos neighbor=pos.offset(dir);
            if(!fill.contains(neighbor)&&!natural(world,neighbor)) return List.of();
        }
        return List.copyOf(cells);
    }
}
