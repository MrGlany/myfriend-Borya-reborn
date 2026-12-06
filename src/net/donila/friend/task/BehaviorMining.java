package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.Inventory;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Shared result accounting for the original autonomous mining and wood tasks.
 * Permission policies for autonomous work are a separate WORLD-01 concern.
 */
final class BehaviorMining {
    enum OreResult { FAILED, BROKEN, BONUS }
    private BehaviorMining() {}

    static boolean canChange(ServerWorld world, BlockPos pos) {
        return pos != null && world.canSetBlock(pos) && world.getWorldBorder().contains(pos)
                && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    static boolean breakExpected(BoryaEntity who, ServerWorld world, BlockPos pos,
                                 BlockState expected, boolean drop) {
        return who.getWorld() == world && canChange(world, pos) && !expected.isAir()
                && world.getBlockState(pos).equals(expected)
                && expected.getHardness(world, pos) >= 0
                && world.breakBlock(pos, drop, who);
    }

    /** Consume one exact item only after a replaceable cell was successfully changed. */
    static boolean placeFromBag(BoryaEntity who, ServerWorld world, BlockPos pos,
                                BlockState state, ItemStack material) {
        if (who.getWorld() != world || material.isEmpty() || !canChange(world, pos)) return false;
        BlockState before = world.getBlockState(pos);
        if (!before.isReplaceable() || before.equals(state) || !state.canPlaceAt(world, pos)) return false;
        Inventory bag = who.bag();
        for (int slot = 0; slot < bag.size(); slot++) {
            ItemStack stack = bag.getStack(slot);
            if (stack.isEmpty() || !ItemStack.areItemsAndComponentsEqual(stack, material)) continue;
            if (!world.setBlockState(pos, state, 3) || !world.getBlockState(pos).equals(state)) return false;
            bag.removeStack(slot, 1);
            return true;
        }
        return false;
    }

    static OreResult breakOre(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState state) {
        if (who.getWorld() != world || !canChange(world, pos) || state.isAir()
                || !world.getBlockState(pos).equals(state)) return OreResult.FAILED;
        int luck = Math.max(0, Math.min(MineProgress.удача(), Добывает.УДАЧА.length - 1));
        boolean bonus = luck > 0 && who.getRandom().nextDouble() < Добывает.УДАЧА[luck];
        List<ItemStack> extra = bonus
                ? Block.getDroppedStacks(state, world, pos, world.getBlockEntity(pos), who, ItemStack.EMPTY)
                : List.of();
        if (!breakExpected(who, world, pos, state, true)) return OreResult.FAILED;
        if (!bonus) return OreResult.BROKEN;
        for (ItemStack stack : extra) Block.dropStack(world, pos, stack);
        Vec3d center = Vec3d.ofCenter(pos);
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, center.x, center.y, center.z,
                14, 0.45, 0.45, 0.45, 0.0);
        return OreResult.BONUS;
    }
}
