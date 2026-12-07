package net.donila.friend.task;

import net.donila.friend.net.WorldAccess;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.Inventory;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Shared result accounting for the original autonomous mining and wood tasks.
 * Uses the shared WorldAccess authorization contract.
 */
final class BehaviorMining {
    enum OreResult { FAILED, BROKEN, BONUS }
    private BehaviorMining() {}

    static boolean canChange(ServerWorld world, BlockPos pos) {
        return WorldAccess.available(world, pos);
    }

    static boolean breakExpected(BoryaEntity who, ServerWorld world, BlockPos pos,
                                 BlockState expected, boolean drop) {
        return WorldAccess.breakExpected(who, world, pos, expected, drop);
    }

    /** Consume one exact item only after a replaceable cell was successfully changed. */
    static boolean placeFromBag(BoryaEntity who, ServerWorld world, BlockPos pos,
                                BlockState state, ItemStack material) {
        if (who.getWorld() != world || material.isEmpty() || !canChange(world, pos)) return false;
        BlockState before = world.getBlockState(pos);
        if (!before.isReplaceable() || before.hasBlockEntity() || net.donila.friend.home.Placed.of(world).есть(pos)
                || before.equals(state) || !state.canPlaceAt(world, pos)) return false;
        Inventory bag = who.bag();
        for (int slot = 0; slot < bag.size(); slot++) {
            ItemStack stack = bag.getStack(slot);
            if (stack.isEmpty() || !ItemStack.areItemsAndComponentsEqual(stack, material)) continue;
            if (!WorldAccess.placeExpected(who, world, pos, before, state, 3)) return false;
            bag.removeStack(slot, 1);
            return true;
        }
        return false;
    }

    static boolean collectExpected(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState state) {
        return HarvestTransaction.collect(who, world, pos, state, null, false, 1, false);
    }

    static OreResult breakOre(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState state) {
        if (who.getWorld() != world || !canChange(world, pos) || state.isAir()
                || !world.getBlockState(pos).equals(state)) return OreResult.FAILED;
        int luck = Math.max(0, Math.min(MineProgress.удача(), Добывает.УДАЧА.length - 1));
        boolean bonus = world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS) && luck > 0 && who.getRandom().nextDouble() < Добывает.УДАЧА[luck];
        if (net.donila.friend.home.Placed.of(world).есть(pos) || ПодЗемлёй.руда(state) == null
                || !HarvestTransaction.collect(who, world, pos, state, null, true, bonus ? 2 : 1, false)) return OreResult.FAILED;
        if (!bonus) return OreResult.BROKEN;
        Vec3d center = Vec3d.ofCenter(pos);
        world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, center.x, center.y, center.z,
                14, 0.45, 0.45, 0.45, 0.0);
        return OreResult.BONUS;
    }
}
