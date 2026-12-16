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

    /** A manual fill may reach the floor, never the room above it. */
    static int manualFloor(BoryaEntity who,ServerWorld world,BlockPos seed) {
        BlockPos bed=who.кровать().где();
        if(bed!=null && Sleep.hasKnownBed(who) && seed.getSquaredDistance(bed)<=12*12)
            return bed.getY()-1;
        var home=who.дом().дом();
        if(home!=null && nearHome(who,world,seed)) return home.низ()-1;
        return Integer.MAX_VALUE;
    }

    static boolean restorable(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && WorldAccess.ordinaryBlock(state)
                && state.getBlock().asItem() instanceof BlockItem
                && !(state.getBlock() instanceof net.minecraft.block.FallingBlock)
                && !(state.getBlock() instanceof net.minecraft.block.TntBlock);
    }

    static boolean fullBuildingBlock(BlockState state,ServerWorld world,BlockPos pos) {
        return restorable(state) && (state.isSolidBlock(world,pos)
                || net.minecraft.block.Block.isShapeFullCube(state.getCollisionShape(world,pos)));
    }

    /** Old decorative blocks may have lost their placement mark after chiseling. */
    static boolean houseMaterial(BoryaEntity who,ServerWorld world,BlockPos pos,BlockState state) {
        if(Placed.of(world).есть(pos)||state.isIn(BlockTags.PLANKS))return true;
        var home=who.дом().дом();
        if(home==null||!BoryaBed.вДоме(home,pos)||pos.getY()<home.низ()-1)return false;
        var id=net.minecraft.registry.Registries.BLOCK.getId(state.getBlock());
        String path=id.getPath(),ns=id.getNamespace();
        return path.contains("plank")||path.contains("wood")||path.contains("brick")
                ||path.contains("terracotta")||path.contains("concrete")||path.contains("chiseled")
                ||ns.equals("rechiseled")||ns.equals("chipped");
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
            boolean marked=Placed.of(world).есть(pos);
            boolean soil=state.isOf(net.minecraft.block.Blocks.DIRT) || state.isOf(net.minecraft.block.Blocks.GRASS_BLOCK)
                    || state.isOf(net.minecraft.block.Blocks.COARSE_DIRT) || state.isOf(net.minecraft.block.Blocks.PODZOL);
            if(CraterSite.terrain(state) && (!marked || soil)) {
                ground.put(pos.toImmutable(),state);
                tops.merge(BlockPos.asLong(pos.getX(),0,pos.getZ()),pos.getY(),Math::max);
            } else if(fullBuildingBlock(state,world,pos) && houseMaterial(who,world,pos,state)) {
                cells.add(new CraterSite.Cell(pos.toImmutable(),false,state));
            }
            if(ground.size()+cells.size()>CraterSite.LIMIT) return List.of();
        }
        ground.forEach((pos,state)->cells.add(new CraterSite.Cell(pos,
                pos.getY()==tops.get(BlockPos.asLong(pos.getX(),0,pos.getZ())))));
        return List.copyOf(cells);
    }
}
