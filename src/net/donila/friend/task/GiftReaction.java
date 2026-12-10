package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.drop.Drops;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;

/** A social reaction belongs to its actual donor, not an arbitrary nearby player. */
final class GiftReaction {
    private GiftReaction() {}
    static boolean donor(BoryaEntity who, PlayerEntity player) {
        return Threat.present(who, player) && !player.isSpectator();
    }
    static boolean ownerDonor(BoryaEntity who, PlayerEntity player) {
        return donor(who, player) && who.мой(player);
    }
    static boolean ownerDrop(BoryaEntity who, ItemEntity item) {
        return Drops.availableTo(who, item) && item.getOwner() instanceof PlayerEntity player
                && ownerDonor(who, player);
    }
    static boolean active(BoryaEntity who, long revision, PlayerEntity player, boolean ownerOnly) {
        return who.giftReactionRevision() == revision
                && (ownerOnly ? ownerDonor(who, player) : donor(who, player));
    }
}
