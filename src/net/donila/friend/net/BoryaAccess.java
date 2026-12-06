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
        return player != null && player.isAlive() && !player.isSpectator()
                && borya != null && borya.isAlive() && !borya.isRemoved()
                && player.getUuid().equals(borya.хозяин());
    }

    public static boolean near(PlayerEntity player, BoryaEntity borya) {
        return owns(player, borya) && player.getWorld() == borya.getWorld()
                && player.squaredDistanceTo(borya) <= 64.0;
    }
    /** Vanilla spawn protection, world border and loaded chunk; explicit orders only. */
    public static boolean canModify(ServerWorld world, UUID owner, BlockPos pos) {
        if (owner == null || pos == null || !world.canSetBlock(pos)
                || !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) return false;
        var player = world.getServer().getPlayerManager().getPlayer(owner);
        return player != null && !player.isSpectator() && world.canPlayerModifyAt(player, pos);
    }
}
