package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.BlockState;
import net.minecraft.block.CaveVines;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.event.GameEvent;

/** Harvest a single berry while preserving its visible falling-item behavior.
 * The task tracks this exact drop, not unrelated berries within six blocks. */
final class BerryHarvest {
    private BerryHarvest() {}

    static ItemEntity pick(BoryaEntity who, ServerWorld world, BlockPos pos, BlockState before) {
        if (!WorldAccess.available(world, pos) || !CaveVines.hasBerries(before)
                || Placed.of(world).есть(pos) || !world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS)
                || who.squaredDistanceTo(net.minecraft.util.math.Vec3d.ofCenter(pos)) > 20.25) return null;
        BlockState after = before.with(CaveVines.BERRIES, false);
        if (!WorldAccess.changeExpected(who, world, pos, before, after, 3, WorldAccess.Action.BREAK)) return null;
        ItemEntity berry = new ItemEntity(world, pos.getX()+0.5, pos.getY()+0.5, pos.getZ()+0.5,
                new ItemStack(Items.GLOW_BERRIES));
        berry.setOwner(who.getUuid());
        berry.setPickupDelay(10);
        if (!world.spawnEntity(berry)) {
            if (world.getBlockState(pos).equals(after)) world.setBlockState(pos, before, 3);
            return null;
        }
        world.playSound(null, pos, SoundEvents.BLOCK_CAVE_VINES_PICK_BERRIES, SoundCategory.BLOCKS, 1, 1);
        world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(who, after));
        return berry;
    }
}
