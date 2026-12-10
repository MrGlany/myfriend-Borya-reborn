package net.donila.friend.mixin;

import net.donila.friend.task.NetherJourney;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.TeleportTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Capture the vanilla portal's actual exit before the player changes world. */
@Mixin(NetherPortalBlock.class)
public abstract class NetherPortalJourney {
    @Inject(method = "createTeleportTarget", at = @At("RETURN"))
    private void mcfriend$captureJourney(ServerWorld world, Entity entity, BlockPos portal,
            CallbackInfoReturnable<TeleportTarget> cir) {
        if (entity instanceof ServerPlayerEntity player && cir.getReturnValue() != null)
            NetherJourney.capture(world, player, portal, cir.getReturnValue());
    }
}
