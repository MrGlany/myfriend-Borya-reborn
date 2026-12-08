package net.donila.friend.mixin;

import net.donila.friend.task.CraterSite;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
abstract class CreeperCrater {
    @Unique private CraterSite.Snapshot mcfriend$before;

    @Inject(method = "affectWorld", at = @At("HEAD"))
    private void mcfriend$rememberTerrain(boolean particles, CallbackInfo ci) {
        Explosion self = (Explosion)(Object)this;
        if (self.getEntity() instanceof CreeperEntity creeper && creeper.getWorld() instanceof ServerWorld world)
            mcfriend$before = CraterSite.capture(world, BlockPos.ofFloored(self.getPosition()), self.getAffectedBlocks());
    }

    @Inject(method = "affectWorld", at = @At("RETURN"))
    private void mcfriend$noticeCrater(boolean particles, CallbackInfo ci) {
        Explosion self = (Explosion)(Object)this;
        if (mcfriend$before != null && self.getEntity() instanceof CreeperEntity creeper
                && creeper.getWorld() instanceof ServerWorld world) CraterSite.publish(world, mcfriend$before);
        mcfriend$before = null;
    }
}
