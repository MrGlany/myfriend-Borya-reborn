package net.donila.friend.home;

import java.util.List;
import java.util.UUID;
import net.donila.friend.box.Box;
import net.donila.friend.box.LootrCompatibility;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.BoryaAccess;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.TrappedChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.inventory.LootableInventory;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;

/** Per-owner household storage policy; never grants rights denied by world protection. */
public final class StockAccess {
    private StockAccess() {}
    public static boolean supported(ServerWorld world,BlockPos pos) {
        if(!WorldAccess.available(world,pos))return false;
        var state=world.getBlockState(pos);
        var be=world.getBlockEntity(pos);
        if(be==null||be.isRemoved()||LootrCompatibility.personal(state)||state.getBlock() instanceof TrappedChestBlock)return false;
        if(be instanceof LootableInventory loot&&loot.getLootTable()!=null)return false;
        if(state.getBlock() instanceof ChestBlock||state.getBlock() instanceof BarrelBlock)return true;
        String id=Registries.BLOCK_ENTITY_TYPE.getId(be.getType()).toString();
        return id.equals("sophisticatedstorage:chest")||id.equals("sophisticatedstorage:barrel")||id.equals("sophisticatedbackpacks:backpack");
    }
    /** Both physical cells of a double chest must exist and agree. */
    public static List<BlockPos> cells(ServerWorld world,BlockPos pos) {
        if(!supported(world,pos))return List.of();
        var state=world.getBlockState(pos);
        if(!state.contains(Properties.CHEST_TYPE)||state.get(Properties.CHEST_TYPE)==ChestType.SINGLE)return List.of(pos.toImmutable());
        BlockPos second=state.getBlock() instanceof ChestBlock?Box.otherHalf(world,pos):pos.offset(ChestBlock.getFacing(state));
        if(second==null||!supported(world,second))return List.of();
        var pair=world.getBlockState(second);
        if(pair.getBlock()!=state.getBlock()||!pair.contains(Properties.CHEST_TYPE)
                ||pair.get(Properties.CHEST_TYPE)==ChestType.SINGLE||pair.get(Properties.CHEST_TYPE)==state.get(Properties.CHEST_TYPE)
                ||pair.get(Properties.HORIZONTAL_FACING)!=state.get(Properties.HORIZONTAL_FACING)
                ||!second.offset(ChestBlock.getFacing(pair)).equals(pos))return List.of();
        return List.of(pos.toImmutable(),second.toImmutable());
    }
    public static boolean permitted(ServerWorld world,BlockPos pos,UUID owner) {
        return Placed.of(world).stockPermitted(pos,owner);
    }
    /** Permission-only check for an in-flight visit, including either half. */
    public static boolean routePermitted(ServerWorld world,BlockPos pos,UUID owner) {
        if(!WorldAccess.available(world,pos)||!permitted(world,pos,owner))return false;
        var state=world.getBlockState(pos);
        if(state.contains(Properties.CHEST_TYPE)&&state.get(Properties.CHEST_TYPE)!=ChestType.SINGLE){
            BlockPos other=pos.offset(ChestBlock.getFacing(state));
            if(!WorldAccess.available(world,other)||!permitted(world,other,owner))return false;
        }
        return true;
    }
    private static boolean legacyHome(BoryaEntity who,ServerWorld world,BlockPos pos) {
        return who.дом().дом()!=null && BoryaBed.вДоме(who.дом().дом(),pos)
                && Structures.какая(world,pos)==null && !net.donila.friend.diary.Where.вШахте(world,pos);
    }
    private static boolean ownsOrLegacy(BoryaEntity who,ServerWorld world,BlockPos pos) {
        UUID owner=who.хозяин(), known=Placed.of(world).stockOwner(pos);
        return owner!=null && (owner.equals(known)||known==null&&legacyHome(who,world,pos));
    }
    public static boolean manageable(ServerPlayerEntity player,BoryaEntity who,BlockPos pos) {
        if(pos==null||!BoryaAccess.owns(player,who)||who.getWorld()!=player.getWorld()
                ||player.getEyePos().squaredDistanceTo(pos.toCenterPos())>36)return false;
        var hit=player.raycast(6,1,false);
        if(!(hit instanceof BlockHitResult block)||hit.getType()!=HitResult.Type.BLOCK||!block.getBlockPos().equals(pos))return false;
        var world=player.getServerWorld();
        var cells=cells(world,pos);
        return !cells.isEmpty()&&cells.stream().allMatch(p->ownsOrLegacy(who,world,p)
                && WorldAccess.explicit(world,player.getUuid(),p,WorldAccess.Action.CONTAINER));
    }
    public static boolean enabled(ServerWorld world,BlockPos pos,UUID owner) {
        var cells=cells(world,pos);
        return !cells.isEmpty()&&cells.stream().allMatch(p->permitted(world,p,owner));
    }
    public static boolean toggle(ServerPlayerEntity player,BoryaEntity who,BlockPos pos,boolean allow) {
        if(!manageable(player,who,pos))return false;
        var world=player.getServerWorld();
        if(enabled(world,pos,player.getUuid())==allow)return false;
        for(BlockPos p:cells(world,pos)){
            Placed.of(world).setStockAccess(p,player.getUuid(),allow);
            net.donila.friend.task.ChestKnowledge.invalidate(who,p);
        }
        StockPawSync.refresh(player);
        return true;
    }
    /** Called only after a successful physical opening, not during remote selection. */
    public static void observed(BoryaEntity who,ServerWorld world,BlockPos pos) {
        if(who.хозяин()==null||who.getWorld()!=world)return;
        var cells=cells(world,pos);
        if(cells.isEmpty()||!cells.stream().allMatch(p->ownsOrLegacy(who,world,p)&&permitted(world,p,who.хозяин())
                &&WorldAccess.autonomous(who,world,p,WorldAccess.Action.CONTAINER)))return;
        for(BlockPos p:cells)if(Placed.of(world).stockOwner(p)==null)
            Placed.of(world).setStockAccess(p,who.хозяин(),true);
    }
    public static boolean marked(ServerWorld world,BlockPos pos,UUID owner) {
        var cells=cells(world,pos);
        if(cells.isEmpty())return false;
        if(cells.size()==2&&world.getBlockState(pos).get(Properties.CHEST_TYPE)!=ChestType.LEFT)return false;
        return cells.stream().allMatch(p->owner.equals(Placed.of(world).stockOwner(p))&&permitted(world,p,owner)
                &&WorldAccess.explicit(world,owner,p,WorldAccess.Action.CONTAINER));
    }
}
