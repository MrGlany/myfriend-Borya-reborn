package net.donila.friend.mixin;

import java.util.UUID;
import net.donila.friend.drop.Drops;
import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Only the player's vanilla pickup check treats natural mining loot as public.
 * Retain the actual owner field for companion isolation, merging and credit.
 * Ordinary reserved returns still use the unmodified vanilla recipient check. */
@Mixin(ItemEntity.class)
abstract class MiningDropPlayerPickup {
    @Redirect(method = "onPlayerCollision", at = @At(value = "FIELD",
            target = "Lnet/minecraft/entity/ItemEntity;owner:Ljava/util/UUID;",
            opcode = org.objectweb.asm.Opcodes.GETFIELD))
    private UUID mcfriend$playerPickupRecipient(ItemEntity item) {
        return Drops.miningDrop(item) ? null : ((ItemAgeAccess) item).mcfriend$pickupRecipient();
    }
}
