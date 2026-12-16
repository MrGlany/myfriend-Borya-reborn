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
    private DelightCrops(){}
    static String id(BlockState state){
        var id=Registries.BLOCK.getId(state.getBlock());
        return id.getNamespace().equals("farmersdelight")?id.getPath():"";
    }
    static boolean tomato(BlockState state){
        return switch(id(state)){case "tomatoes","tomatoes_on_rope","tomato_crop","tomato_crop_on_rope","budding_tomatoes" -> true;default -> false;};
    }
    static boolean riceTop(BlockState state){return id(state).equals("rice_panicles")||id(state).equals("rice_crop_panicles");}
    static boolean special(BlockState state){return tomato(state)||riceTop(state);}
    static boolean mature(BlockState state){
        return state.getBlock() instanceof CropBlock crop&&crop.isMature(state);
    }
    static Block seed(ItemStack stack){
        if(stack.isEmpty())return null;
        var id=Registries.ITEM.getId(stack.getItem());
        if(!id.getNamespace().equals("farmersdelight"))return null;
        // Seed item may be an AliasedBlockItem; use its actual registered crop rather than guessing an age.
        if(!java.util.Set.of("cabbage_seeds","tomato_seeds","onion").contains(id.getPath()))return null;
        if(stack.getItem() instanceof net.minecraft.item.BlockItem item && item.getBlock() instanceof CropBlock)return item.getBlock();
        return null;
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
            if(!id(world.getBlockState(pos.down())).equals("rice")&&!id(world.getBlockState(pos.down())).equals("rice_crop"))return false;
            return BehaviorMining.harvestCrop(who,world,pos,expected,loot);
        }
        if(!WorldAccess.autonomous(who,world,pos,WorldAccess.Action.INTERACT))return false;
        var tomato=Registries.ITEM.get(Identifier.of("farmersdelight","tomato"));
        var rotten=Registries.ITEM.get(Identifier.of("farmersdelight","rotten_tomato"));
        if(tomato==net.minecraft.item.Items.AIR||!(who.bag() instanceof МешокБори bag)
                ||!bag.canFitAll(java.util.List.of(new ItemStack(tomato,2),new ItemStack(rotten))))return false;
        // The native ripe-tomato interaction does not require a player or alter their inventory.
        // Never call it on an immature or unknown block, and never impersonate the owner.
        if(!expected.onUse(world,null,new BlockHitResult(Vec3d.ofCenter(pos),Direction.UP,pos,false)).isAccepted())return false;
        BlockState after=world.getBlockState(pos);
        if(after.getBlock()!=expected.getBlock()||mature(after))return false;
        loot.accept(new ItemStack(tomato));
        if(rotten!=net.minecraft.item.Items.AIR)loot.accept(new ItemStack(rotten));
        return true;
    }
}
