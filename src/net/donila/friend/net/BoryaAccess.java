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
                player.isAlive() && !player.isSpectator(), borya.isAlive() && !borya.isRemoved());
    }

    static boolean authorized(UUID player, UUID owner, boolean playerValid, boolean boryaValid) {
        return playerValid && boryaValid && player != null && player.equals(owner);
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
        return player != null && player.isAlive() && !player.isSpectator()
                && player.getWorld() == world && world.getWorldBorder().contains(pos)
                && world.canPlayerModifyAt(player, pos) && player.canModifyBlocks();
    }
}
