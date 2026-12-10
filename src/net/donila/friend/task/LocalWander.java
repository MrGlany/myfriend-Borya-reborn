package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.net.WorldAccess;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Bounded, loaded, walkable destinations for short autonomous leisure routes. */
final class LocalWander {
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2};

    private LocalWander() {}

    static BlockPos feet(ServerWorld world, BoryaEntity who, BlockPos target) {
        if (world == null || who.getWorld() != world || target == null
                || target.getSquaredDistance(who.getBlockPos()) > 32.0 * 32.0) return null;
        for (int dy : HEIGHTS) {
            BlockPos feet = target.up(dy);
            if (!WorldAccess.available(world, feet) || !WorldAccess.available(world, feet.down())
                    || !WorldAccess.available(world, feet.up())
                    || !world.getFluidState(feet).isEmpty()
                    || !world.getFluidState(feet.down()).isEmpty()
                    || !Terrain.standable(world, feet, who.getHeight())) continue;
            return feet;
        }
        return null;
    }
}
