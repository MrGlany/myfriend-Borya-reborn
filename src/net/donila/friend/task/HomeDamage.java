package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.BlockState;
import net.minecraft.item.BlockItem;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Local, conservative reconstruction from the pre-explosion block states. */
final class HomeDamage {
    private HomeDamage() {}

    static boolean nearHome(BoryaEntity who, ServerWorld world, BlockPos pos) {
        var home=who.дом().дом();
        if (home!=null && who.хозяин()!=null && who.хозяин().equals(home.чей())
                && pos.getY()>=home.низ()-8 && pos.getY()<=home.верх()+3) {
            // Use the recognized footprint plus a small yard, not a global sphere.
            for(int x=-4;x<=4;x++) for(int z=-4;z<=4;z++) {
                if(BoryaBed.вДоме(home,new BlockPos(pos.getX()+x,home.низ(),pos.getZ()+z))) return true;
            }
        }
        BlockPos bed=who.кровать().где();
        return bed!=null && Sleep.hasKnownBed(who) && pos.getSquaredDistance(bed)<=12*12
                && pos.getY()>=bed.getY()-8 && pos.getY()<=bed.getY()+5;
    }

    static boolean restorable(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && WorldAccess.ordinaryBlock(state)
                && state.getBlock().asItem() instanceof BlockItem
                && !(state.getBlock() instanceof net.minecraft.block.FallingBlock)
                && !(state.getBlock() instanceof net.minecraft.block.TntBlock);
    }

    static List<CraterSite.Cell> capture(BoryaEntity who, ServerWorld world, BlockPos center, List<BlockPos> affected) {
        if(!nearHome(who,world,center)) return List.of();
        Map<BlockPos,BlockState> ground=new LinkedHashMap<>();
        Map<Long,Integer> tops=new HashMap<>();
        List<CraterSite.Cell> cells=new ArrayList<>();
        for(BlockPos pos:affected) {
            if(pos.getSquaredDistance(center)>CraterSite.RADIUS*CraterSite.RADIUS || !WorldAccess.available(world,pos)
                    || !nearHome(who,world,pos)) continue;
            BlockState state=world.getBlockState(pos);
            if(!WorldAccess.autonomous(who,world,pos,WorldAccess.Action.PLACE)) continue;
            if(CraterSite.terrain(state)) {
                ground.put(pos.toImmutable(),state);
                tops.merge(BlockPos.asLong(pos.getX(),0,pos.getZ()),pos.getY(),Math::max);
            } else if(restorable(state) && state.isSolidBlock(world,pos)
                    && (Placed.of(world).есть(pos) || state.isIn(BlockTags.PLANKS))) {
                cells.add(new CraterSite.Cell(pos.toImmutable(),false,state));
            }
            if(ground.size()+cells.size()>CraterSite.LIMIT) return List.of();
        }
        ground.forEach((pos,state)->cells.add(new CraterSite.Cell(pos,
                pos.getY()==tops.get(BlockPos.asLong(pos.getX(),0,pos.getZ())))));
        return List.copyOf(cells);
    }
}
