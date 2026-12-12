package net.donila.friend.task;

import java.util.LinkedHashMap;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Recognize small holes in an existing planting grid, not new farmland.
 * All evidence is from loaded cells at the same height. */
final class GardenLayout {
    private static boolean bed(ServerWorld world, BlockPos pos) {
        return WorldAccess.available(world,pos)
                && world.getBlockState(pos).getBlock() instanceof FarmlandBlock;
    }

    private static boolean emptySoil(ServerWorld world, BlockPos pos) {
        return WorldAccess.available(world,pos) && WorldAccess.available(world,pos.up())
                && (world.getBlockState(pos).isOf(Blocks.DIRT) || world.getBlockState(pos).isOf(Blocks.GRASS_BLOCK))
                && world.getBlockState(pos.up()).isAir();
    }

    private static boolean bracketed(ServerWorld world, BlockPos pos, Direction axis) {
        return bed(world,pos.offset(axis)) && bed(world,pos.offset(axis.getOpposite()));
    }

    private static boolean rowGap(ServerWorld world, BlockPos pos, Direction axis, Direction across) {
        if (!bracketed(world,pos,axis)) return false;
        // A whole parallel strip between rows is usually a walking path.
        for (Direction side : new Direction[]{across,across.getOpposite()}) {
            BlockPos neighbor=pos.offset(side);
            if (emptySoil(world,neighbor) && bracketed(world,neighbor,axis)) return false;
        }
        // A one-cell hole at the edge of a long narrow row needs additional
        // evidence of row continuation; two unrelated beds are not enough.
        return bed(world,pos.offset(axis,2)) || bed(world,pos.offset(axis.getOpposite(),2));
    }

    static boolean gap(ServerWorld world, BlockPos pos) {
        if (!emptySoil(world,pos)) return false;
        int neighbors=0;
        for (Direction dir : Direction.Type.HORIZONTAL)
            if (bed(world,pos.offset(dir))) neighbors++;
        return neighbors>=3 || rowGap(world,pos,Direction.EAST,Direction.NORTH)
                || rowGap(world,pos,Direction.NORTH,Direction.EAST);
    }

    static Block crop(ServerWorld world, BoryaEntity who, BlockPos pos, Block remembered) {
        if (remembered != null) return remembered;
        var votes=new LinkedHashMap<Block,Integer>();
        for (Direction dir : Direction.Type.HORIZONTAL) {
            BlockPos neighbor=pos.offset(dir);
            if (!bed(world,neighbor)) continue;
            Block crop=world.getBlockState(neighbor.up()).getBlock();
            if (crop instanceof CropBlock) votes.merge(crop,1,Integer::sum);
        }
        Block best=null;
        int score=0;
        for (var entry:votes.entrySet())
            if (entry.getValue()>score) { best=entry.getKey();score=entry.getValue(); }
        if (best!=null) return best;
        // A recognizable empty row can be restored using real available seed.
        for (int i=0;i<who.bag().size();i++) {
            Block candidate=Земледелие.культура(who.bag().getStack(i));
            if (candidate!=null) return candidate;
        }
        return null;
    }
}
