package net.donila.friend.net;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;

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
}
