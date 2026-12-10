package net.donila.friend.net;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import java.util.UUID;

/** Server-side ownership checks for inventory, commands and remote observation. */
public final class BoryaAccess {
    private BoryaAccess() {}

    public static boolean owns(PlayerEntity player, BoryaEntity borya) {
        return player != null && borya != null && authorized(player.getUuid(), borya.хозяин(),
                player.isAlive() && !player.isRemoved() && !player.isSpectator(), borya.isAlive() && !borya.isRemoved());
    }

    static boolean authorized(UUID player, UUID owner, boolean playerValid, boolean boryaValid) {
        return playerValid && boryaValid && player != null && player.equals(owner);
    }

    public static boolean near(PlayerEntity player, BoryaEntity borya) {
        return owns(player, borya) && player.getWorld() == borya.getWorld()
                && player.squaredDistanceTo(borya) <= 64.0;
    }
    /** Existing callers use this for ordinary explicit block work. */
    public static boolean canModify(ServerWorld world, UUID owner, BlockPos pos) {
        return WorldAccess.explicit(world, owner, pos, WorldAccess.Action.BREAK);
    }

    public static boolean canPlace(ServerWorld world, UUID owner, BlockPos pos) {
        return WorldAccess.explicit(world, owner, pos, WorldAccess.Action.PLACE);
    }

    public static boolean canAccessContainer(ServerWorld world, UUID owner, BlockPos pos) {
        return WorldAccess.explicit(world, owner, pos, WorldAccess.Action.CONTAINER);
    }
}
