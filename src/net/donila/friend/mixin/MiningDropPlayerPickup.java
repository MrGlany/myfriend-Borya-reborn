package net.donila.friend.mixin;

import java.util.UUID;
import net.donila.friend.drop.Drops;
import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.entity.player.PlayerEntity;

/** Only the player's vanilla pickup check treats natural mining loot as public.
 * Retain the actual owner field for companion isolation, merging and credit.
 * Ordinary reserved returns still use the unmodified vanilla recipient check. */
@Mixin(ItemEntity.class)
abstract class MiningDropPlayerPickup {
    @Inject(method = "tryMerge(Lnet/minecraft/entity/ItemEntity;)V",at=@At("HEAD"),cancellable=true)
    private void mcfriend$keepWorkSource(ItemEntity other,CallbackInfo ci) {
        if(!Drops.sameWorkSource((ItemEntity)(Object)this,other))ci.cancel();
    }

    @Inject(method = "onPlayerCollision", at = @At("HEAD"), cancellable = true)
    private void mcfriend$preventStaleMiningPickup(PlayerEntity player, CallbackInfo ci) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (Drops.publicWorkDrop(item) && !item.isAlive()) ci.cancel();
    }

    @Redirect(method = "onPlayerCollision", at = @At(value = "FIELD",
            target = "Lnet/minecraft/entity/ItemEntity;owner:Ljava/util/UUID;",
            opcode = org.objectweb.asm.Opcodes.GETFIELD))
    private UUID mcfriend$playerPickupRecipient(ItemEntity item) {
        return Drops.publicWorkDrop(item) ? null : ((ItemAgeAccess) item).mcfriend$pickupRecipient();
    }
}
