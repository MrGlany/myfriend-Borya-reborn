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

/** Bounded surface-basin detection. Solid house walls are boundaries, not soil to replace.
 * Survey local air layers instead of assuming every column's top is visible from the sky. */
final class PitSurvey {
    private static final int RADIUS=6, DEPTH=6;

    private PitSurvey() {}

    static List<CraterSite.Cell> plan(BoryaEntity who,ServerWorld world,BlockPos seed) {
        if (!natural(world,seed) || !WorldAccess.available(world,seed.up())
                || !world.getBlockState(seed.up()).isAir()) return List.of();
        List<CraterSite.Cell> best=List.of();
        // Keep the last enclosed layer before spilling into open ground.
        for(int rise=1;rise<=DEPTH+1;rise++) {
            List<CraterSite.Cell> candidate=atLevel(who,world,seed,seed.getY()+rise);
            if(candidate.isEmpty()) return best;
            if(rise>DEPTH) return List.of();
            best=candidate;
        }
        return List.of();
    }

    private static boolean natural(ServerWorld world,BlockPos pos) {
        return WorldAccess.available(world,pos) && CraterSite.terrain(world.getBlockState(pos))
                && !Placed.of(world).есть(pos);
    }

    private static boolean solidBoundary(ServerWorld world,BlockPos pos) {
        if (!WorldAccess.available(world,pos)) return false;
        var state=world.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.isSolidBlock(world,pos);
    }

    private static List<CraterSite.Cell> atLevel(BoryaEntity who,ServerWorld world,BlockPos seed,int level) {
        BlockPos start=new BlockPos(seed.getX(),level,seed.getZ());
        if (!WorldAccess.available(world,start) || !world.getBlockState(start).isAir()) return List.of();
        Set<BlockPos> seen=new HashSet<>(), fill=new HashSet<>();
        ArrayDeque<BlockPos> queue=new ArrayDeque<>();
        List<CraterSite.Cell> cells=new ArrayList<>();
        boolean naturalRim=false, exposed=false;
        queue.add(start);seen.add(start);
        while(!queue.isEmpty()) {
            BlockPos column=queue.removeFirst();
            if(!WorldAccess.available(world,column)) return List.of();
            if(solidBoundary(world,column)) {
                if(natural(world,column)) naturalRim=true;
                continue;
            }
            if(Math.abs(column.getX()-seed.getX())>=RADIUS || Math.abs(column.getZ()-seed.getZ())>=RADIUS
                    || !world.getBlockState(column).isAir()) return List.of();
            // The local floor may sit under a wall/bed/roof. Stop at its first
            // supporting block; do not infer soil through a solid obstruction.
            BlockPos floor=column;
            int depth=0;
            while(depth<=DEPTH && WorldAccess.available(world,floor) && world.getBlockState(floor).isAir()) {
                floor=floor.down();depth++;
            }
            if(depth>DEPTH || !natural(world,floor)) return List.of();
            // At least part of the footprint must be open to the surface.
            // Fully roofed rooms and caves remain ineligible for manual filling.
            if(world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,column.getX(),column.getZ())<=level)
                exposed=true;
            for(int y=floor.getY()+1;y<=level;y++) {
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
        if(!naturalRim || !exposed) return List.of();
        // Open tunnels at any depth still invalidate the candidate. A solid
        // wooden or modded wall is just as valid a side boundary as stone.
        for(BlockPos pos:fill) for(Direction dir:Direction.Type.HORIZONTAL) {
            BlockPos neighbor=pos.offset(dir);
            if(!fill.contains(neighbor)&&!solidBoundary(world,neighbor)) return List.of();
        }
        return List.copyOf(cells);
    }
}
