package net.donila.friend.task;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import net.donila.friend.build.BuildSkills;
import net.donila.friend.build.Проект;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Incremental, physically approached construction supply. Never excavates the project or a house. */
final class ConstructionMaterialSearch {
    enum Result { WORKING, MISSING }
    private final FarmApproach approach=new FarmApproach(1200);
    private final Set<BlockPos> rejected=new HashSet<>();
    private Item material;
    private BlockPos target;
    private Iterator<BlockPos> survey;
    private CraterMaterialSearch banks;

    void stop(BoryaEntity who) {
        approach.stop(who);
        material=null;target=null;survey=null;banks=null;rejected.clear();
    }

    private void begin(BoryaEntity who, BlockPos center, Item item) {
        stop(who);
        material=item;
        if (item==Items.DIRT || item==Items.COBBLESTONE) banks=new CraterMaterialSearch(center,item);
        else survey=BlockPos.iterateOutwards(who.getBlockPos(),24,5,24).iterator();
    }

    private static boolean supported(Item item) {
        return item==Items.DIRT || item==Items.COBBLESTONE || item==Items.OAK_LOG
                || item==Items.WHEAT_SEEDS || item==Items.COAL || item==Items.WATER_BUCKET;
    }

    private static boolean safe(BoryaEntity who, ServerWorld world, BlockPos center, BlockPos pos, Item item, boolean inspectTree) {
        if (item==Items.DIRT || item==Items.COBBLESTONE)
            return CraterMaterialSearch.safe(who,world,center,pos,item);
        if (!WorldAccess.available(world,pos) || pos.getSquaredDistance(center)<10*10
                || Placed.of(world).есть(pos) || !WorldAccess.autonomous(who,world,pos,WorldAccess.Action.BREAK)) return false;
        var home=who.дом().дом();
        if (home!=null && Math.hypot(pos.getX()-home.x(),pos.getZ()-home.z())<24) return false;
        var state=world.getBlockState(pos);
        if (item==Items.WATER_BUCKET) return state.isOf(Blocks.WATER) && state.getFluidState().isStill();
        if (item==Items.WHEAT_SEEDS) return state.isOf(Blocks.SHORT_GRASS);
        if (item==Items.COAL) return state.isOf(Blocks.COAL_ORE)||state.isOf(Blocks.DEEPSLATE_COAL_ORE);
        if (item!=Items.OAK_LOG || !state.isOf(Blocks.OAK_LOG)) return false;
        if (!inspectTree) return true;
        var tree=net.donila.friend.wood.Trees.разглядеть(world,pos,new StringBuilder());
        return tree!=null && !tree.твоё();
    }

    /** Fill an actual empty bucket at a permitted natural water source.
     * Reserve the output first so an inventory-full failure cannot delete water. */
    static boolean fillBucket(BoryaEntity who,ServerWorld world,java.util.UUID owner,BlockPos pos,net.minecraft.block.BlockState state) {
        if (!BuildSkills.procurement(who) || !java.util.Objects.equals(owner,who.хозяин())
                || who.getWorld()!=world || !state.isOf(Blocks.WATER) || !state.getFluidState().isStill()
                || !WorldAccess.available(world,pos) || Placed.of(world).есть(pos)
                || !world.getBlockState(pos).equals(state)
                || !net.donila.friend.net.BoryaAccess.canModify(world,owner,pos)
                || !WorldAccess.autonomous(who,world,pos,WorldAccess.Action.BREAK)
                || !FarmApproach.reachable(who,world,Vec3d.ofCenter(pos),pos)) return false;
        var bag=who.bag();
        int slot=-1;
        for(int i=0;i<bag.size();i++) if(ConstructionRecipes.plain(bag.getStack(i),Items.BUCKET)){slot=i;break;}
        if(slot<0)return false;
        var pending=who.снаряжение().returns();
        var entry=pending.accept(new ItemStack(Items.WATER_BUCKET),null,who.age);
        if(entry==null)return false;
        if(!WorldAccess.changeExpected(who,world,pos,state,Blocks.AIR.getDefaultState(),3,WorldAccess.Action.BREAK)){
            pending.discard(entry);return false;
        }
        bag.removeStack(slot,1);bag.markDirty();
        pending.stowReserved(who,entry);
        world.playSound(null,pos,net.minecraft.sound.SoundEvents.ITEM_BUCKET_FILL,net.minecraft.sound.SoundCategory.NEUTRAL,1,1);
        return true;
    }

    Result tick(BoryaEntity who, ServerWorld world, Проект project, Item item) {
        return tick(who,world,project.место(),project.хозяин(),item);
    }

    Result tick(BoryaEntity who, ServerWorld world, BlockPos center, java.util.UUID owner, Item item) {
        if (!BuildSkills.procurement(who) || !supported(item)
                || (item==Items.COBBLESTONE || item==Items.COAL) && !who.естьКирка()
                || !world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS)
                || item==Items.WATER_BUCKET && ConstructionRecipes.count(who.bag(),Items.BUCKET)==0
                || item!=Items.WATER_BUCKET && !NearbyDropPickup.fits(who.bag(),new ItemStack(item))) {
            stop(who);return Result.MISSING;
        }
        if (material!=item) begin(who,center,item);
        if (rejected.size()>=64) { stop(who);return Result.MISSING; }
        if (target==null) {
            if (banks!=null) {
                target=banks.step(who,world,rejected);
                if (target==null && banks.done()) { stop(who);return Result.MISSING; }
            } else {
                for (int i=0;i<128 && survey.hasNext();i++) {
                    BlockPos candidate=survey.next();
                    if (!rejected.contains(candidate) && safe(who,world,center,candidate,item,true)) {
                        target=candidate.toImmutable();break;
                    }
                }
                if (target==null && !survey.hasNext()) { stop(who);return Result.MISSING; }
            }
            if (target!=null) approach.begin(who);
            return Result.WORKING;
        }
        if (!safe(who,world,center,target,item,false) || approach.expired(who)) {
            rejected.add(target);target=null;approach.stop(who);return Result.WORKING;
        }
        if (!approach.readyOutside(who,world,Vec3d.ofCenter(target),target,new Box(target).stretch(0,1,0)))
            return Result.WORKING;
        if (!safe(who,world,center,target,item,true)) {
            rejected.add(target);target=null;approach.stop(who);return Result.WORKING;
        }
        var state=world.getBlockState(target);
        if (item==Items.WATER_BUCKET) {
            if (fillBucket(who,world,owner,target,state)) who.swingHand(Hand.MAIN_HAND);
        } else {
            who.инструментДля(state);
            if (OrderHarvest.harvest(who,world,owner,target,state,null)) who.swingHand(Hand.MAIN_HAND);
        }
        rejected.add(target);target=null;approach.stop(who);
        return Result.WORKING;
    }
}
