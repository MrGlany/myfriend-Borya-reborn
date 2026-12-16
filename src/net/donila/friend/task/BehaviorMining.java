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
        if (!canChange(world, pos) || net.donila.friend.home.Placed.of(world).есть(pos)) return false;
        return WorldAccess.breakExpected(who, world, pos, expected, drop);
    }

    /** Crops are intentionally harvested, but a known foreign planter's crop is not. */
    static boolean harvestCrop(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState expected) {
        return harvestCrop(who, world, pos, expected, stack -> {});
    }

    static boolean harvestCrop(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState expected,
                               java.util.function.Consumer<ItemStack> onLoot) {
        if (!FarmApproach.reachable(who, world, Vec3d.ofCenter(pos), pos)
                || !canChange(world, pos) || !(expected.getBlock() instanceof net.minecraft.block.CropBlock crop)
                || !crop.isMature(expected)) return false;
        var owner = net.donila.friend.home.Placed.of(world).containerOwner(pos);
        if(owner!=null&&!owner.equals(who.хозяин()))return false;
        if(expected.getBlock() instanceof net.donila.friend.item.CatnipBush bush){
            if(!(who.bag() instanceof net.donila.friend.entity.МешокБори bag)
                    ||!WorldAccess.autonomous(who,world,pos,WorldAccess.Action.INTERACT))return false;
            return bush.harvest(world,pos,expected,bag::canFitAll,
                    ()->WorldAccess.changeExpected(who,world,pos,expected,bush.withAge(2),net.minecraft.block.Block.NOTIFY_ALL,WorldAccess.Action.INTERACT),
                    stack->{
                        if(!net.donila.friend.drop.DeathReturns.spawn(world,pos,stack,null))
                            net.donila.friend.drop.DeathReturns.of(world).retain(pos,stack,null);
                        onLoot.accept(stack);
                    });
        }
        return HarvestTransaction.collectCrop(who, world, pos, expected, onLoot);
    }

    /** Original trapped-companion reaction: only the owner's observed barricade
     * is eligible. Unknown old placements are never assumed to belong to them. */
    static boolean barricadeAllowed(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState expected) {
        if (!canChange(world, pos) || !WorldAccess.ordinaryBlock(expected) || who.хозяин() == null) return false;
        var marks = net.donila.friend.home.Placed.of(world);
        var owner = marks.placedBy(pos, world.getTime() - net.donila.friend.home.Placed.ПОМНИТ_СВЕЖЕЕ, world.getTime());
        return who.хозяин().equals(owner) && WorldAccess.autonomous(who, world, pos, WorldAccess.Action.BREAK);
    }

    static boolean breakBarricade(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState expected) {
        return barricadeAllowed(who, world, pos, expected) && WorldAccess.breakExpected(who, world, pos, expected, true);
    }

    /** Natural excavation can still clear an unsuitable-tool block, but cannot
     * create loot or credit neighboring drops as its own harvest. */
    static boolean digExpected(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState expected, boolean collect) {
        if (!canChange(world, pos) || net.donila.friend.home.Placed.of(world).есть(pos)) return false;
        if (collect && net.donila.friend.move.Breaking.сДобычей(expected, who.getMainHandStack()))
            return HarvestTransaction.collect(who, world, pos, expected, null, false, 1, false);
        return WorldAccess.breakExpected(who, world, pos, expected, false);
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
        if (!canChange(world, pos)) return false;
        var marks = net.donila.friend.home.Placed.of(world);
        if (marks.есть(pos) && !marks.выросло(pos)) return false;
        return HarvestTransaction.collect(who, world, pos, state, null, false, 1, false);
    }

    static OreResult breakOre(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState state) {
        if (who.getWorld() != world || !canChange(world, pos) || state.isAir()
                || !world.getBlockState(pos).equals(state)) return OreResult.FAILED;
        var order = who.заказДобычи();
        if (order.requested(who.свояШахта().поход(), state.getBlock())) {
            if (!OrderHarvest.eligible(who, world, order.хозяин(), pos, state)
                    || !HarvestTransaction.collect(who, world, pos, state, order.хозяин(), false, 1, false)) return OreResult.FAILED;
            order.добыл(1);
            return OreResult.BROKEN;
        }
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
