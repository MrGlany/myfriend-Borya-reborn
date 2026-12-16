package net.donila.friend.task;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import net.donila.friend.build.BuildSkills;
import net.donila.friend.build.Проект;
import net.donila.friend.build.WoodPalette;
import net.donila.friend.wood.Trees;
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
    private Trees.Поиск woodSurvey;
    private Проект woodOrder;
    private ServerWorld woodWorld;
    private Trees.Дерево targetTree;
    // Pin only after an actual successful harvest, not merely after selecting a tree.
    private Trees.Дерево unfinishedTree;
    private final Set<BlockPos> woodRejected=new HashSet<>();
    private final Set<BlockPos> startedTrees=new HashSet<>();
    private final NearbyDropPickup constructionPickup=new NearbyDropPickup(net.donila.friend.drop.Drops::ownConstructionDrop,false);
    private boolean pendingDrops;
    private int sweepSince=-1,landingSince=-1;
    private ServerWorld dropWorld;

    /** Ground pickup owns movement only after the current strike/column is done.
     * Low logs are collected first so real materials can fund a later pillar. */
    boolean finishPendingDrops(BoryaEntity who,ServerWorld world) {
        if(dropWorld!=world){constructionPickup.clear(who);pendingDrops=false;sweepSince=landingSince=-1;dropWorld=world;}
        if(approach.hasTreePillar()&&target!=null)return false;
        if(!pendingDrops&&!approach.hasTreePillar())return false;
        if(!finishWood(who,world))return true;
        if(!who.isOnGround()){
            if(landingSince<0)landingSince=who.age;
            if(who.age-landingSince<100)return true;
            constructionPickup.suspend(who);
            pendingDrops=false;sweepSince=landingSince=-1;
            return false;
        }
        landingSince=-1;
        if(sweepSince<0){sweepSince=who.age;constructionPickup.scanNow();}
        int elapsed=who.age-sweepSince;
        if(elapsed<12)return true;
        if(elapsed<160&&(constructionPickup.tick(who,world,()->approach.stop(who))
                ||elapsed<30||constructionPickup.hasNearby(who,world)))return true;
        constructionPickup.suspend(who);
        pendingDrops=false;sweepSince=-1;
        return false;
    }

    private void noteDrop(ServerWorld world) {
        dropWorld=world;pendingDrops=true;sweepSince=-1;
    }

    void prepareWood(BoryaEntity who,ServerWorld world,Проект order) {
        prepareWood(who,world,order,64);
    }
    void prepareWood(BoryaEntity who,ServerWorld world,Проект order,int radius) {
        if(woodOrder==order&&woodWorld==world&&woodSurvey!=null)return;
        woodOrder=order;woodWorld=world;woodRejected.clear();startedTrees.clear();targetTree=null;unfinishedTree=null;
        woodSurvey=new Trees.Поиск(who.getBlockPos(),radius);
    }
    boolean woodSearchDone(){return woodSurvey!=null&&woodSurvey.готов();}
    void resetWood(){woodOrder=null;woodWorld=null;woodSurvey=null;targetTree=null;unfinishedTree=null;woodRejected.clear();startedTrees.clear();}

    private record LogCandidate(Trees.Дерево tree,BlockPos pos) {}
    private LogCandidate candidate(BoryaEntity who,ServerWorld world,BlockPos center,Item desired) {
        if(unfinishedTree!=null)return remainingCandidate(who,world,center,desired);
        if(woodSurvey==null)woodSurvey=new Trees.Поиск(who.getBlockPos(),64);
        var best=knownCandidate(who,world,center,desired);
        if(best!=null||woodSurvey.готов())return best;
        woodSurvey.шаг(world);
        // The last search slice can discover the only matching tree.
        return knownCandidate(who,world,center,desired);
    }

    private LogCandidate remainingCandidate(BoryaEntity who,ServerWorld world,BlockPos center,Item desired) {
        var tree=unfinishedTree;
        if(tree==null||tree.порода().asItem()!=desired)return null;
        BlockPos best=null;double distance=Double.MAX_VALUE;
        for(var pos:tree.брёвна()){
            if(woodRejected.contains(pos)||!safe(who,world,center,pos,desired,false))continue;
            double d=pos.getSquaredDistance(who.getBlockPos());
            if(d<distance){distance=d;best=pos;}
        }
        return best==null?null:new LogCandidate(tree,best);
    }

    private void closeStartedTree(ServerWorld world,String reason) {
        if(unfinishedTree==null)return;
        int left=0;
        for(var pos:unfinishedTree.брёвна())
            if(!WorldAccess.available(world,pos)||world.getBlockState(pos).isOf(unfinishedTree.порода()))left++;
        if(left>0)net.donila.friend.McFriend.LOGGER.warn("Боря: стройка — не смог дорубить дерево у {}, осталось {}: {}",
                unfinishedTree.низ().toShortString(),left,reason);
        else net.donila.friend.McFriend.LOGGER.info("Боря: стройка — дорубил дерево у {} целиком",unfinishedTree.низ().toShortString());
        unfinishedTree=null;
    }

    /** Give an already started tree exclusive supply ticks even when the
     * requested quantity has been reached. Never start another tree here. */
    boolean finishStartedWood(BoryaEntity who,ServerWorld world,Проект order) {
        if(unfinishedTree==null||woodOrder!=order||woodWorld!=world)return false;
        Item item=unfinishedTree.порода().asItem();
        if(tick(who,world,order,item)==Result.MISSING) {
            closeStartedTree(world,"нет инструмента, места в мешке или доступа");
        }
        return true;
    }

    private LogCandidate knownCandidate(BoryaEntity who,ServerWorld world,BlockPos center,Item desired) {
        LogCandidate best=null;double distance=Double.MAX_VALUE;
        for(var tree:woodSurvey.найдено()){
            Item item=tree.порода().asItem();
            if(tree.твоё()||WoodPalette.forLog(item)==null||desired!=null&&item!=desired
                    ||tree.брёвна().stream().anyMatch(pos->nearProject(center,pos)))continue;
            for(var pos:tree.брёвна()){
                if(woodRejected.contains(pos)||!safe(who,world,center,pos,item,false))continue;
                double d=pos.getSquaredDistance(who.getBlockPos());
                if(d<distance){distance=d;best=new LogCandidate(tree,pos);}
            }
        }
        return best;
    }
    WoodPalette chooseWood(BoryaEntity who,ServerWorld world,Проект project) {
        prepareWood(who,world,project);
        var candidate=candidate(who,world,project.место(),null);
        return candidate==null?null:WoodPalette.forLog(candidate.tree().порода().asItem());
    }
    private net.minecraft.entity.passive.SheepEntity sheep;
    private final Set<java.util.UUID> sheepRejected=new HashSet<>();
    private final Set<java.util.UUID> woolDrops=new HashSet<>();
    private final NearbyDropPickup woolPickup=new NearbyDropPickup(e->woolDrops.contains(e.getUuid()));
    private int woolUntil;
    boolean hasTarget(){return target!=null||sheep!=null||pendingDrops;}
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
        constructionPickup.suspend(who);sweepSince=landingSince=-1;
        if(material==Items.WHITE_WOOL && who.tasks().current()!=null)who.clearOffhand(who.tasks().current());
        woolPickup.suspend(who); sheep=null; sheepRejected.clear(); woolDrops.clear(); woolUntil=0;
        material=null;target=null;targetTree=null;survey=null;banks=null;rejected.clear();
    }

    private void begin(BoryaEntity who, BlockPos center, Item item) {
        stop(who);
        material=item;
        if (item==Items.DIRT || item==Items.COBBLESTONE) banks=new CraterMaterialSearch(center,item);
        else if(WoodPalette.forLog(item)==null) {
            survey=BlockPos.iterateOutwards(who.getBlockPos(),24,item==Items.RAW_IRON?16:5,24).iterator();
        }
    }

    static boolean supported(Item item) {
        return item==Items.DIRT || item==Items.COBBLESTONE || WoodPalette.forLog(item)!=null
                || item==Items.WHEAT_SEEDS || item==Items.COAL || item==Items.WATER_BUCKET
                || item==Items.SAND || item==Items.RAW_IRON || item==Items.POPPY || item==Items.CORNFLOWER || item==Items.WHITE_WOOL;
    }

    private static boolean nearProject(BlockPos center,BlockPos pos) {
        // Entire 9x9 footprint plus a one-block margin, independent of height.
        return Math.abs(pos.getX()-center.getX())<=5&&Math.abs(pos.getZ()-center.getZ())<=5;
    }
    private static boolean safe(BoryaEntity who, ServerWorld world, BlockPos center, BlockPos pos, Item item, boolean inspectTree) {
        if (item==Items.DIRT || item==Items.COBBLESTONE)
            return CraterMaterialSearch.safe(who,world,center,pos,item);
        if (!WorldAccess.available(world,pos) || (WoodPalette.forLog(item)!=null?nearProject(center,pos):pos.getSquaredDistance(center)<10*10)
                || Placed.of(world).есть(pos) || !WorldAccess.autonomous(who,world,pos,WorldAccess.Action.BREAK)) return false;
        var home=who.дом().дом();
        // Natural trees may be near the house, but never inside its footprint.
        // Placed/player-grown logs and tree-adjacent structures remain protected.
        if (home!=null && (WoodPalette.forLog(item)!=null
                ?ЗапасБлоков.отКраяДома(home,pos.getX(),pos.getZ())<=4
                :Math.hypot(pos.getX()-home.x(),pos.getZ()-home.z())<24)) return false;
        var state=world.getBlockState(pos);
        if (item==Items.SAND) return (state.isOf(Blocks.SAND)||state.isOf(Blocks.RED_SAND)) && WorldAccess.available(world,pos.up()) && world.getBlockState(pos.up()).isAir();
        if (item==Items.RAW_IRON) return state.isOf(Blocks.IRON_ORE)||state.isOf(Blocks.DEEPSLATE_IRON_ORE);
        if (item==Items.POPPY) return state.isOf(Blocks.POPPY);
        if (item==Items.CORNFLOWER) return state.isOf(Blocks.CORNFLOWER);
        if (item==Items.WATER_BUCKET) return state.isOf(Blocks.WATER) && state.getFluidState().isStill();
        if (item==Items.WHEAT_SEEDS) return state.isOf(Blocks.SHORT_GRASS);
        if (item==Items.COAL) return state.isOf(Blocks.COAL_ORE)||state.isOf(Blocks.DEEPSLATE_COAL_ORE);
        if (WoodPalette.forLog(item)==null || state.getBlock().asItem()!=item) return false;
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

    static BlockPos treeObstruction(BoryaEntity who,ServerWorld world,BlockPos target) {
        var hit=world.raycast(new net.minecraft.world.RaycastContext(who.getEyePos(),Vec3d.ofCenter(target),
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE,net.minecraft.world.RaycastContext.FluidHandling.NONE,who));
        return hit.getType()==net.minecraft.util.hit.HitResult.Type.MISS||hit.getBlockPos().equals(target)?null:hit.getBlockPos();
    }

    static boolean treeVegetation(net.minecraft.block.BlockState state) {
        return state.isOf(Blocks.VINE)||state.isOf(Blocks.SHORT_GRASS)||state.isOf(Blocks.FERN)
                ||state.isIn(net.minecraft.registry.tag.BlockTags.LEAVES);
    }

    static boolean treeWorkCell(BoryaEntity who,ServerWorld world,BlockPos center,BlockPos pos) {
        if(center==null||!WorldAccess.available(world,pos)||nearProject(center,pos)
                ||Placed.of(world).есть(pos)||net.donila.friend.move.Terrain.penWorkProtected(world,pos)
                ||!WorldAccess.autonomous(who,world,pos,WorldAccess.Action.PLACE))return false;
        var home=who.дом().дом();
        if(home!=null&&ЗапасБлоков.отКраяДома(home,pos.getX(),pos.getZ())<=4)return false;
        var state=world.getBlockState(pos);
        return state.isAir()||treeVegetation(state)&&WorldAccess.autonomous(who,world,pos,WorldAccess.Action.BREAK);
    }

    static boolean clearTreeVegetation(BoryaEntity who,ServerWorld world,BlockPos center,BlockPos pos,net.minecraft.block.BlockState state) {
        if(!WorldAccess.available(world,pos)||nearProject(center,pos)||Placed.of(world).есть(pos)
                ||who.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos))>20.25
                ||!Wood.мягкое(world,pos,state)
                ||!treeVegetation(state))return false;
        var home=who.дом().дом();
        if(home!=null&&ЗапасБлоков.отКраяДома(home,pos.getX(),pos.getZ())<=4)return false;
        if(who.getBoundingBox().expand(0.1).intersects(new Box(pos))
                && (!who.isOnGround()||state.isIn(net.minecraft.registry.tag.BlockTags.LEAVES)))return false;
        if(net.donila.friend.move.Terrain.support(world,who.getBlockPos()).equals(pos))return false;
        return WorldAccess.breakExpected(who,world,pos,state,true);
    }

    boolean hasTreePillar(){return approach.hasTreePillar();}

    boolean finishWood(BoryaEntity who,ServerWorld world) {
        boolean had=approach.hasTreePillar();
        if(!approach.finishTree(who,world))return false;
        if(had)noteDrop(world);
        return true;
    }

    Result tick(BoryaEntity who, ServerWorld world, Проект project, Item item) {
        if(WoodPalette.forLog(item)!=null)prepareWood(who,world,project);
        return tick(who,world,project.место(),project.хозяин(),item);
    }

    Result tick(BoryaEntity who, ServerWorld world, BlockPos center, java.util.UUID owner, Item item) {
        return tick(who,world,center,owner,item,true);
    }
    Result tick(BoryaEntity who, ServerWorld world, BlockPos center, java.util.UUID owner, Item item,boolean requireSkill) {
        if(who.getWorld()!=world||!java.util.Objects.equals(owner,who.хозяин()))return Result.MISSING;
        if(finishPendingDrops(who,world))return Result.WORKING;
        if(target==null&&!finishWood(who,world))return Result.WORKING;
        if(pendingDrops&&target==null)return Result.WORKING;
        if ((requireSkill&&!BuildSkills.procurement(who)) || !supported(item)
                || ConstructionToolRules.missingForRaw(who,item)!=null
                || !world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS)
                || item==Items.WATER_BUCKET && ConstructionRecipes.count(who.bag(),Items.BUCKET)==0
                || item!=Items.WATER_BUCKET && !NearbyDropPickup.fits(who.bag(),new ItemStack(item))) {
            stop(who);return Result.MISSING;
        }
        if((target==null||material!=item)&&!finishWood(who,world))return Result.WORKING;
        if (material!=item) begin(who,center,item);
        if (item==Items.WHITE_WOOL) return wool(who,world,center);
        if (rejected.size()>=64) { stop(who);return Result.MISSING; }
        boolean logs=WoodPalette.forLog(item)!=null;
        if (target==null) {
            if(logs) {
                var candidate=candidate(who,world,center,item);
                if(candidate==null) {
                    if(unfinishedTree!=null) {
                        // This tick belongs exclusively to the committed tree.
                        // The caller can recheck the material budget next tick.
                        closeStartedTree(world,"доступных оставшихся брёвен нет");
                        approach.stop(who);
                        return Result.WORKING;
                    }
                    if(woodSearchDone()){
                        net.donila.friend.McFriend.LOGGER.info("Боря: стройка — нет доступных деревьев {}, проверено {} деревьев, отказы {}",
                            net.minecraft.registry.Registries.ITEM.getId(item),woodSurvey.найдено().size(),woodSurvey.негодные());
                        stop(who);resetWood();return Result.MISSING;
                    }
                    return Result.WORKING;
                }
                target=candidate.pos();targetTree=candidate.tree();
                net.donila.friend.McFriend.LOGGER.info("Боря: стройка — дерево {} у {}",net.minecraft.registry.Registries.ITEM.getId(item),target.toShortString());
            } else if (banks!=null) {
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
            if(logs)woodRejected.add(target);else rejected.add(target);
            target=null;targetTree=null;approach.stop(who);return Result.WORKING;
        }
        if (!(logs?approach.readyTree(who,world,target,center)
                :approach.readyOutside(who,world,Vec3d.ofCenter(target),target,new Box(target).stretch(0,1,0))))
            return Result.WORKING;
        boolean valid=safe(who,world,center,target,item,!logs);
        if(logs&&valid) {
            // A previously inspected, partially harvested tree can lose its
            // leaves; only its original known logs may use the started flag.
            var fresh=Trees.разглядеть(world,target,null,targetTree!=null&&startedTrees.contains(targetTree.низ()));
            valid=fresh!=null&&!fresh.твоё()&&targetTree!=null&&targetTree.брёвна().contains(target);
        }
        if (!valid) {
            if(logs)woodRejected.add(target);else rejected.add(target);
            target=null;targetTree=null;approach.stop(who);return Result.WORKING;
        }
        if(logs) {
            var obstruction=treeObstruction(who,world,target);
            if(obstruction!=null) {
                var vegetation=world.getBlockState(obstruction);
                // Only clear natural foliage in the work ray; never remove a
                // vine currently supporting the companion in mid-air.
                if(!clearTreeVegetation(who,world,center,obstruction,vegetation)) {
                    woodRejected.add(target);target=null;targetTree=null;approach.stop(who);
                } else who.swingHand(Hand.MAIN_HAND);
                return Result.WORKING;
            }
        }
        var state=world.getBlockState(target);
        boolean harvested=false;
        if (item==Items.WATER_BUCKET) {
            if (fillBucket(who,world,owner,target,state)) who.swingHand(Hand.MAIN_HAND);
        } else {
            who.инструментДля(state);
            if((item==Items.COBBLESTONE||item==Items.COAL||item==Items.RAW_IRON)
                    && (!who.getMainHandStack().isSuitableFor(state)||!ConstructionToolRules.allows(who,who.getMainHandStack()))
                    ||logs&&!ConstructionToolRules.satisfies(who,who.getMainHandStack(),Items.WOODEN_AXE)) {
                if(logs)woodRejected.add(target);else rejected.add(target);
                target=null;targetTree=null;approach.stop(who);return Result.WORKING;
            }
            if (harvested=(logs?OrderHarvest.harvestTree(who,world,owner,target,state):OrderHarvest.harvestConstruction(who,world,owner,target,state))) {
                noteDrop(world);
                if(logs&&targetTree!=null){
                    startedTrees.add(targetTree.низ());
                    if(unfinishedTree==null)unfinishedTree=targetTree;
                }
                who.swingHand(Hand.MAIN_HAND);
            }
        }
        if(logs)woodRejected.add(target);else rejected.add(target);
        if(logs&&harvested&&targetTree!=null&&approach.hasTreePillar()){
            BlockPos next=null;int height=Integer.MAX_VALUE;double distance=Double.MAX_VALUE;
            for(var pos:targetTree.брёвна()){
                if(woodRejected.contains(pos)||!safe(who,world,center,pos,item,false))continue;
                int h=approach.treePillarHeight(who,world,pos,center);
                if(h<0)continue;
                double d=who.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos));
                if(h<height||h==height&&d<distance){next=pos;height=h;distance=d;}
            }
            if(next!=null){
                target=next;
                approach.begin(who);
                net.donila.friend.McFriend.LOGGER.info("Боря: стройка — продолжаю рубить с того же столба, бревно {}",next.toShortString());
                return Result.WORKING;
            }
        }
        target=null;targetTree=null;approach.stop(who);
        return Result.WORKING;
    }
}

