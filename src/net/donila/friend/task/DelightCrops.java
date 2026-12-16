package net.donila.friend.task;

import java.util.function.Consumer;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.МешокБори;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;

/** Explicit native Farmer's Delight crops. Unknown multi-block crops never enter this adapter. */
final class DelightCrops {
    private static final boolean INSTALLED=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("farmersdelight");
    private DelightCrops(){}
    static boolean installed(){return INSTALLED;}
    static String id(BlockState state){
        if(!INSTALLED)return "";
        var id=Registries.BLOCK.getId(state.getBlock());
        return id.getNamespace().equals("farmersdelight")?id.getPath():"";
    }
    static boolean tomato(BlockState state){
        return switch(id(state)){case "tomatoes","tomatoes_on_rope","tomato_crop","tomato_crop_on_rope" -> true;default -> false;};
    }
    static boolean riceTop(BlockState state){return id(state).equals("rice_panicles")||id(state).equals("rice_crop_panicles");}
    static boolean special(BlockState state){return tomato(state)||riceTop(state);}
    static boolean mature(BlockState state){
        return state.getBlock() instanceof CropBlock crop&&crop.isMature(state);
    }
    static Block seed(ItemStack stack){
        if(!INSTALLED||stack.isEmpty())return null;
        var id=Registries.ITEM.getId(stack.getItem());
        if(!id.getNamespace().equals("farmersdelight"))return null;
        // Seed item may be an AliasedBlockItem; use its actual registered crop rather than guessing an age.
        if(!java.util.Set.of("cabbage_seeds","tomato_seeds","onion").contains(id.getPath()))return null;
        if(stack.getItem() instanceof net.minecraft.item.BlockItem item){
            if(item.getBlock() instanceof CropBlock||id(item.getBlock().getDefaultState()).equals("budding_tomatoes"))return item.getBlock();
        }
        return null;
    }
    static boolean seedMatches(Block seed,Block crop){
        return seed==crop || id(seed.getDefaultState()).equals("budding_tomatoes")&&tomato(crop.getDefaultState());
    }

    static boolean riceSeed(ItemStack stack){
        return INSTALLED&&!stack.isEmpty()&&Registries.ITEM.getId(stack.getItem()).equals(Identifier.of("farmersdelight","rice"));
    }
    static int riceSlot(BoryaEntity who){
        if(!INSTALLED)return -1;
        for(int i=0;i<who.bag().size();i++)if(riceSeed(who.bag().getStack(i)))return i;
        return -1;
    }
    static boolean riceRoot(BlockState state){return id(state).equals("rice")||id(state).equals("rice_crop");}

    /** Extend an existing rice paddy, never seed random lakes or flowing water. */
    static boolean riceBed(ServerWorld world,BlockPos bed){
        if(!INSTALLED||!WorldAccess.available(world,bed)||!WorldAccess.available(world,bed.up()))return false;
        BlockState soil=world.getBlockState(bed);
        if(!soil.isIn(net.minecraft.registry.tag.BlockTags.DIRT)&&!(soil.getBlock() instanceof net.minecraft.block.FarmlandBlock))return false;
        BlockPos water=bed.up();
        if(!world.getBlockState(water).isOf(Blocks.WATER)||!world.getFluidState(water).isStill())return false;
        for(Direction side:Direction.Type.HORIZONTAL){
            BlockPos neighbor=water.offset(side);
            if(WorldAccess.available(world,neighbor)&&riceRoot(world.getBlockState(neighbor)))return true;
        }
        return false;
    }

    static boolean plantRice(BoryaEntity who,ServerWorld world,BlockPos bed,int slot,boolean consume){
        if(slot<0||slot>=who.bag().size()||!riceSeed(who.bag().getStack(slot))||!riceBed(world,bed))return false;
        BlockPos pos=bed.up();
        if(!FarmApproach.reachable(who,world,Vec3d.ofCenter(pos),pos))return false;
        if(!(who.bag().getStack(slot).getItem() instanceof net.minecraft.item.BlockItem rice))return false;
        BlockState expected=world.getBlockState(pos),plant=rice.getBlock().getDefaultState();
        if(!riceRoot(plant)||!plant.canPlaceAt(world,pos))return false;
        if(!Placed.duringPlacement(world,who.хозяин(),()->WorldAccess.placeExpected(who,world,pos,expected,plant,3)))return false;
        if(consume)who.bag().removeStack(slot,1);
        return true;
    }

    static boolean harvest(BoryaEntity who,ServerWorld world,BlockPos pos,BlockState expected,Consumer<ItemStack> loot){
        if(!special(expected)||!mature(expected)||!WorldAccess.available(world,pos)
                ||!world.getBlockState(pos).equals(expected)||!FarmApproach.reachable(who,world,Vec3d.ofCenter(pos),pos)
                ||!world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS))return false;
        var owner=Placed.of(world).containerOwner(pos);
        if(owner!=null&&!owner.equals(who.хозяин()))return false;
        // Also protect the stem/support, not just the fruit block.
        BlockPos support=pos.down();
        for(int i=0;i<3;i++){
            if(!WorldAccess.available(world,support))return false;
            var supportOwner=Placed.of(world).containerOwner(support);
            if(supportOwner!=null&&!supportOwner.equals(who.хозяин()))return false;
            if(!WorldAccess.autonomous(who,world,support,WorldAccess.Action.INTERACT))return false;
            if(!tomato(world.getBlockState(support)))break;
            support=support.down();
        }
        if(riceTop(expected)){
            if(!riceRoot(world.getBlockState(pos.down())))return false;
            return BehaviorMining.harvestCrop(who,world,pos,expected,loot);
        }
        if(!WorldAccess.autonomous(who,world,pos,WorldAccess.Action.INTERACT))return false;
        var tomato=Registries.ITEM.get(Identifier.of("farmersdelight","tomato"));
        var rotten=Registries.ITEM.get(Identifier.of("farmersdelight","rotten_tomato"));
        if(tomato==net.minecraft.item.Items.AIR||!(who.bag() instanceof МешокБори bag)
                ||!bag.canFitAll(rotten==net.minecraft.item.Items.AIR?java.util.List.of(new ItemStack(tomato,2)):java.util.List.of(new ItemStack(tomato,2),new ItemStack(rotten))))return false;
        // The native ripe-tomato interaction does not require a player or alter their inventory.
        // Never call it on an immature or unknown block, and never impersonate the owner.
        var before=world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,new net.minecraft.util.math.Box(pos).expand(1.5),e->true)
                .stream().map(net.minecraft.entity.ItemEntity::getUuid).collect(java.util.stream.Collectors.toSet());
        if(!expected.onUse(world,null,new BlockHitResult(Vec3d.ofCenter(pos),Direction.UP,pos,false)).isAccepted())return false;
        BlockState after=world.getBlockState(pos);
        if(after.getBlock()!=expected.getBlock()||mature(after))return false;
        for(var entity:world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,new net.minecraft.util.math.Box(pos).expand(1.5),e->!before.contains(e.getUuid())))
            loot.accept(entity.getStack().copy());
        return true;
    }
}
