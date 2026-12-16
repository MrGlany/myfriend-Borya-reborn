package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.net.BoryaAccess;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Server-thread harvest: calculate loot, check capacity, confirm the break, then transfer real stacks. */
final class OrderHarvest {
    private OrderHarvest() {}

    static boolean eligible(BoryaEntity who, ServerWorld world, UUID owner, BlockPos pos, BlockState expected) {
        return who.getWorld() == world && owner != null && owner.equals(who.хозяин())
                && BoryaAccess.canModify(world, owner, pos)
                && natural(world, pos, expected);
    }

    static boolean natural(ServerWorld world, BlockPos pos, BlockState expected) {
        return BehaviorMining.canChange(world, pos) && world.getBlockState(pos).equals(expected)
                && !Placed.of(world).есть(pos) && HarvestTransaction.singleBlock(expected)
                && Breaking.breakable(world, pos, expected);
    }

    static boolean harvest(BoryaEntity who, ServerWorld world, UUID owner, BlockPos pos,
                           BlockState expected, UUID recipient) {
        if (!eligible(who, world, owner, pos, expected) || who.squaredDistanceTo(
                net.minecraft.util.math.Vec3d.ofCenter(pos)) > 20.25) return false;
        return harvestNatural(who, world, pos, expected, recipient);
    }

    /** A requested expedition advances only after the actual source loot is committed. */
    static boolean harvestRequested(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState state) {
        var order=who.заказДобычи();
        if (!order.requested(who.свояШахта().поход(),state.getBlock())
                || !harvest(who,world,order.хозяин(),pos,state,order.хозяин())) return false;
        order.добыл(1);
        return true;
    }

    /** Tree work uses the actual eye-to-log reach, including logs above the head. */
    static boolean harvestTree(BoryaEntity who,ServerWorld world,UUID owner,BlockPos pos,BlockState expected) {
        if(!eligible(who,world,owner,pos,expected)||!net.donila.friend.wood.Trees.бревно(expected)
                ||who.getEyePos().squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(pos))>20.25
                ||ConstructionMaterialSearch.treeObstruction(who,world,pos)!=null)return false;
        return HarvestTransaction.collectConstruction(who,world,pos,expected,true);
    }

    static boolean harvestConstruction(BoryaEntity who,ServerWorld world,UUID owner,BlockPos pos,BlockState expected) {
        return eligible(who,world,owner,pos,expected)
                &&who.getEyePos().squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(pos))<=20.25
                &&HarvestTransaction.collectConstruction(who,world,pos,expected,true);
    }

    // Package-private server transaction for already authorized callers and GameTest.
    static boolean harvestNatural(BoryaEntity who, ServerWorld world, BlockPos pos,
                                  BlockState expected, UUID recipient) {
        if (who.getWorld() != world || !natural(world, pos, expected)) return false;
        return HarvestTransaction.collect(who, world, pos, expected, recipient, false, 1, true);
    }
}
