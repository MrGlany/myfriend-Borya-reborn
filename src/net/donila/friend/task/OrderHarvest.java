package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.SwordItem;
import net.minecraft.world.GameRules;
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
        boolean drops = world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS);
        List<ItemStack> loot = drops ? Block.getDroppedStacks(expected, world, pos,
                world.getBlockEntity(pos), who, tool).stream().filter(stack -> !stack.isEmpty()).toList() : List.of();
        PendingReturns pending = who.снаряжение().returns();
        if (!pending.hasRoom(loot.size())) return false;
        // Reserve exact queue capacity before invoking world callbacks. No delivery
        // or bag insertion is possible until the synchronous break has succeeded.
        List<PendingReturns.Entry> reserved = new ArrayList<>(loot.size());
        for (ItemStack stack : loot) {
            PendingReturns.Entry entry = pending.acceptOrderLoot(stack, recipient, who.age);
            if (entry == null) {
                reserved.forEach(pending::discard);
                return false;
            }
            reserved.add(entry);
        }
        boolean broken = false;
        try {
            broken = BehaviorMining.breakExpected(who, world, pos, expected, false);
        } finally {
            if (!broken) reserved.forEach(pending::discard);
        }
        if (!broken) return false;
        if (recipient == null) reserved.forEach(entry -> pending.stowReserved(who, entry));
        if (drops) expected.onStacksDropped(world, pos, tool, true);
        if (tool.isDamageable() && expected.getHardness(world, pos) > 0) {
            tool.damage(tool.getItem() instanceof SwordItem ? 2 : 1, who, EquipmentSlot.MAINHAND);
        }
        return true;
    }
}
