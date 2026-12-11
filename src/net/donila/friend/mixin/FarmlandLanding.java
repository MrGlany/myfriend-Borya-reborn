package net.donila.friend.mixin;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.GardenRepair;
import net.minecraft.block.BlockState;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FarmlandBlock.class)
abstract class FarmlandLanding {
    @Inject(method = "onLandedUpon", at = @At("HEAD"))
    private void mcfriend$beforeLanding(World world, BlockState state, BlockPos pos, Entity entity, float distance, CallbackInfo ci) {
        if (world instanceof ServerWorld server && entity instanceof BoryaEntity who)
            who.tasks().find(GardenRepair.class).beforeLanding(server, pos,
                    who.tasks().find(net.donila.friend.task.Земледелие.class).recentlyHarvestedCrop(server, pos));
    }

    @Inject(method = "onLandedUpon", at = @At("RETURN"))
    private void mcfriend$afterLanding(World world, BlockState state, BlockPos pos, Entity entity, float distance, CallbackInfo ci) {
        if (world instanceof ServerWorld server && entity instanceof BoryaEntity who)
            who.tasks().find(GardenRepair.class).afterLanding(server, pos);
    }
}
