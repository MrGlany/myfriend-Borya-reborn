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
    private net.minecraft.entity.passive.SheepEntity sheep;
    private final Set<java.util.UUID> sheepRejected=new HashSet<>();
    private final Set<java.util.UUID> woolDrops=new HashSet<>();
    private final NearbyDropPickup woolPickup=new NearbyDropPickup(e->woolDrops.contains(e.getUuid()));
    private int woolUntil;
    boolean hasTarget(){return target!=null||sheep!=null;}
    static boolean hasShears(BoryaEntity who) {
        for(int i=0;i<who.bag().size();i++) if(who.bag().getStack(i).isOf(Items.SHEARS)) return true;
        return false;
    }
    static boolean hasMiningTool(BoryaEntity who,Item item) {
        var state=item==Items.RAW_IRON?Blocks.IRON_ORE.getDefaultState():Blocks.STONE.getDefaultState();
        if(who.getMainHandStack().isSuitableFor(state)&&ConstructionToolRules.allows(who,who.getMainHandStack()))return true;
        for(int i=0;i<who.bag().size();i++) {
            var s=who.bag().getStack(i);
            if(s.isSuitableFor(state)&&ConstructionToolRules.allows(who,s))return true;
        }
        return false;
    }

    void stop(BoryaEntity who) {
        approach.stop(who);
        if(material==Items.WHITE_WOOL && who.tasks().current()!=null)who.clearOffhand(who.tasks().current());
        woolPickup.suspend(who); sheep=null; sheepRejected.clear(); woolDrops.clear(); woolUntil=0;
        material=null;target=null;survey=null;banks=null;rejected.clear();
    }

    private void begin(BoryaEntity who, BlockPos center, Item item) {
        stop(who);
        material=item;
        if (item==Items.DIRT || item==Items.COBBLESTONE) banks=new CraterMaterialSearch(center,item);
        else {
            // The protected home radius is 24 blocks; a 24-block tree search
            // centered at home barely reached outside that exclusion.
            int radius=item==Items.OAK_LOG?40:24;
            survey=BlockPos.iterateOutwards(who.getBlockPos(),radius,item==Items.RAW_IRON?16:item==Items.OAK_LOG?12:5,radius).iterator();
        }
    }

    private static boolean supported(Item item) {
        return item==Items.DIRT || item==Items.COBBLESTONE || item==Items.OAK_LOG
                || item==Items.WHEAT_SEEDS || item==Items.COAL || item==Items.WATER_BUCKET
                || item==Items.SAND || item==Items.RAW_IRON || item==Items.POPPY || item==Items.CORNFLOWER || item==Items.WHITE_WOOL;
    }

    private static boolean safe(BoryaEntity who, ServerWorld world, BlockPos center, BlockPos pos, Item item, boolean inspectTree) {
        if (item==Items.DIRT || item==Items.COBBLESTONE)
            return CraterMaterialSearch.safe(who,world,center,pos,item);
        if (!WorldAccess.available(world,pos) || pos.getSquaredDistance(center)<10*10
                || Placed.of(world).есть(pos) || !WorldAccess.autonomous(who,world,pos,WorldAccess.Action.BREAK)) return false;
        var home=who.дом().дом();
        if (home!=null && Math.hypot(pos.getX()-home.x(),pos.getZ()-home.z())<24) return false;
        var state=world.getBlockState(pos);
        if (item==Items.SAND) return (state.isOf(Blocks.SAND)||state.isOf(Blocks.RED_SAND)) && WorldAccess.available(world,pos.up()) && world.getBlockState(pos.up()).isAir();
        if (item==Items.RAW_IRON) return state.isOf(Blocks.IRON_ORE)||state.isOf(Blocks.DEEPSLATE_IRON_ORE);
        if (item==Items.POPPY) return state.isOf(Blocks.POPPY);
        if (item==Items.CORNFLOWER) return state.isOf(Blocks.CORNFLOWER);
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

    private boolean sheepSafe(BoryaEntity who,ServerWorld world,BlockPos center,net.minecraft.entity.passive.SheepEntity e) {
        return e!=null && e.isAlive() && e.getWorld()==world && !e.isBaby() && !e.isSheared()
                && e.getColor()==net.minecraft.util.DyeColor.WHITE && !e.hasCustomName() && !e.isLeashed()
                && e.getBlockPos().getSquaredDistance(center)>=100
                && WorldAccess.autonomous(who,world,e.getBlockPos(),WorldAccess.Action.INTERACT);
    }
    private Result wool(BoryaEntity who,ServerWorld world,BlockPos center) {
        if(!woolDrops.isEmpty()) {
            if(who.age-woolUntil<0) { woolPickup.tick(who,world,()->approach.stop(who)); return Result.WORKING; }
            woolPickup.suspend(who); woolDrops.clear();
        }
        if(!hasShears(who)||sheepRejected.size()>=32){stop(who);return Result.MISSING;}
        if(sheep==null) {
            sheep=world.getNonSpectatingEntities(net.minecraft.entity.passive.SheepEntity.class,who.getBoundingBox().expand(24,8,24))
                .stream().filter(e->!sheepRejected.contains(e.getUuid())&&sheepSafe(who,world,center,e))
                .min(java.util.Comparator.comparingDouble(e->e.squaredDistanceTo(who))).orElse(null);
            if(sheep==null){stop(who);return Result.MISSING;}
            approach.begin(who);
        }
        if(!sheepSafe(who,world,center,sheep)||approach.expired(who)){
            sheepRejected.add(sheep.getUuid());sheep=null;approach.stop(who);return Result.WORKING;
        }
        var point=sheep.getBoundingBox().getCenter();
        if(!approach.ready(who,world,point,null,null,null))return Result.WORKING;
        if(!sheepSafe(who,world,center,sheep))return Result.WORKING;
        for(int i=0;i<who.bag().size();i++){
            var tool=who.bag().getStack(i);
            if(!tool.isOf(Items.SHEARS))continue;
            var area=sheep.getBoundingBox().expand(3);
            var prior=new HashSet<java.util.UUID>();
            for(var drop:world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,area))prior.add(drop.getUuid());
            if(who.tasks().current()!=null)who.showOffhand(who.tasks().current(),tool.copy());
            sheep.sheared(net.minecraft.sound.SoundCategory.NEUTRAL);
            for(var drop:world.getNonSpectatingEntities(net.minecraft.entity.ItemEntity.class,area))
                if(!prior.contains(drop.getUuid())&&drop.getStack().isOf(Items.WHITE_WOOL))woolDrops.add(drop.getUuid());
            tool.damage(1,who,net.minecraft.entity.EquipmentSlot.MAINHAND);
            who.bag().markDirty();who.swingHand(Hand.MAIN_HAND);
            woolUntil=who.age+160;break;
        }
        sheepRejected.add(sheep.getUuid());sheep=null;approach.stop(who);
        return Result.WORKING;
    }

    Result tick(BoryaEntity who, ServerWorld world, Проект project, Item item) {
        return tick(who,world,project.место(),project.хозяин(),item);
    }

    Result tick(BoryaEntity who, ServerWorld world, BlockPos center, java.util.UUID owner, Item item) {
        if (!BuildSkills.procurement(who) || !supported(item)
                || ConstructionToolRules.missingForRaw(who,item)!=null
                || !world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS)
                || item==Items.WATER_BUCKET && ConstructionRecipes.count(who.bag(),Items.BUCKET)==0
                || item!=Items.WATER_BUCKET && !NearbyDropPickup.fits(who.bag(),new ItemStack(item))) {
            stop(who);return Result.MISSING;
        }
        if (material!=item) begin(who,center,item);
        if (item==Items.WHITE_WOOL) return wool(who,world,center);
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
            if((item==Items.COBBLESTONE||item==Items.COAL||item==Items.RAW_IRON)
                    && (!who.getMainHandStack().isSuitableFor(state)||!ConstructionToolRules.allows(who,who.getMainHandStack()))
                    ||item==Items.OAK_LOG&&!ConstructionToolRules.satisfies(who,who.getMainHandStack(),Items.WOODEN_AXE)) {
                rejected.add(target);target=null;approach.stop(who);return Result.WORKING;
            }
            if (OrderHarvest.harvest(who,world,owner,target,state,null)) who.swingHand(Hand.MAIN_HAND);
        }
        rejected.add(target);target=null;approach.stop(who);
        return Result.WORKING;
    }
}
