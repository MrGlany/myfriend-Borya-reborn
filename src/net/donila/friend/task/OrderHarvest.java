package net.donila.friend.task;

import java.util.List;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Breaking;
import net.donila.friend.net.BoryaAccess;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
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
                && !Placed.of(world).есть(pos) && !expected.hasBlockEntity()
                && Breaking.breakable(world, pos, expected);
    }

    static boolean harvest(BoryaEntity who, ServerWorld world, UUID owner, BlockPos pos,
                           BlockState expected, UUID recipient) {
        if (!eligible(who, world, owner, pos, expected) || who.squaredDistanceTo(
                net.minecraft.util.math.Vec3d.ofCenter(pos)) > 20.25) return false;
        return harvestNatural(who, world, pos, expected, recipient);
    }

    // Package-private server transaction for already authorized callers and GameTest.
    static boolean harvestNatural(BoryaEntity who, ServerWorld world, BlockPos pos,
                                  BlockState expected, UUID recipient) {
        if (who.getWorld() != world || !natural(world, pos, expected)) return false;
        ItemStack tool = who.getMainHandStack();
        if (!Breaking.сДобычей(expected, tool)) return false;
        List<ItemStack> loot = Block.getDroppedStacks(expected, world, pos,
                world.getBlockEntity(pos), who, tool).stream().filter(stack -> !stack.isEmpty()).toList();
        PendingReturns pending = who.снаряжение().returns();
        if (!pending.hasRoom(loot.size())) return false;
        if (!BehaviorMining.breakExpected(who, world, pos, expected, false)) return false;
        for (ItemStack stack : loot) {
            // Queue entries own exact stacks, never claims on a mixed inventory.
            boolean accepted = recipient == null ? pending.storeProduced(who, stack)
                    : pending.accept(stack, recipient, who.age) != null;
            // Defensive fallback if a mod callback filled the queue during the break.
            if (!accepted) Block.dropStack(world, pos, stack);
        }
        return true;
    }
}
