package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.MineProgress;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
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
        return world.canSetBlock(pos) && world.getWorldBorder().contains(pos)
                && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    static boolean breakExpected(BoryaEntity who, ServerWorld world, BlockPos pos,
                                 BlockState expected, boolean drop) {
        return who.getWorld() == world && canChange(world, pos) && !expected.isAir()
                && world.getBlockState(pos).equals(expected)
                && expected.getHardness(world, pos) >= 0
                && world.breakBlock(pos, drop, who);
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
