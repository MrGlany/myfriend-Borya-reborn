package net.donila.friend.move;

import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;

/** Shared policy for route snapshots, live navigation and discretionary combat hops.
 * Farmland is still walkable, so harvesting and crossing a field don't require a detour. */
public final class FarmFooting {
    private FarmFooting() {}

    private static boolean bed(BlockView world, BlockPos pos) {
        if (world instanceof ServerWorld live && !live.isChunkLoaded(pos.getX() >> 4,pos.getZ() >> 4)) return false;
        return world.getBlockState(pos).getBlock() instanceof FarmlandBlock;
    }

    /** The router represents a 15/16-height floor either in its own cell or below the feet. */
    public static boolean bedAt(BlockView world, BlockPos feet) {
        return bed(world,feet) || bed(world,feet.down());
    }

    public static boolean onBed(MobEntity who) {
        if (!who.isOnGround() || who.isTouchingWater() || who.isInLava() || who.isClimbing()) return false;
        Box box=who.getBoundingBox();
        int y=MathHelper.floor(box.minY-0.01);
        for(int x=MathHelper.floor(box.minX+0.001);x<=MathHelper.floor(box.maxX-0.001);x++)
            for(int z=MathHelper.floor(box.minZ+0.001);z<=MathHelper.floor(box.maxZ-0.001);z++)
                if(bed(who.getWorld(),new BlockPos(x,y,z)))return true;
        return false;
    }

    /** Critical hits, dodge hops and wind burst are optional; near beds fight on foot.
     * Two blocks of clearance also cover the short retreat after an airborne strike. */
    public static boolean combatJumpAllowed(MobEntity who) {
        int x=MathHelper.floor(who.getX()),z=MathHelper.floor(who.getZ());
        int y=MathHelper.floor(who.getY()-0.01);
        for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)
            if(bed(who.getWorld(),new BlockPos(x+dx,y,z+dz))
                    ||bed(who.getWorld(),new BlockPos(x+dx,y+1,z+dz)))return false;
        return true;
    }

    public static boolean forbiddenMove(BlockView world, Move move, double stepHeight) {
        boolean from=bedAt(world,move.from()),to=bedAt(world,move.to());
        if(!from&&!to)return false;
        return switch(move.kind()){
            case JUMP, DROP, ASCEND, DESCEND, PILLAR -> true;
            // Do not turn a door/ordinary step into an implicit jump on a bed.
            case DOOR, WALK, DIAGONAL -> !Terrain.wet(world,move.from()) &&
                    Math.abs(Terrain.footHeight(world,move.to())-Terrain.footHeight(world,move.from()))>stepHeight;
            default -> false;
        };
    }
}
