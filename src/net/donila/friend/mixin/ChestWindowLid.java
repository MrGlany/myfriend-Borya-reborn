package net.donila.friend.mixin;

import net.donila.friend.okno.WindowBlockVisuals;
import net.minecraft.block.entity.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestBlockEntity.class)
public abstract class ChestWindowLid {
    @Inject(method="onSyncedBlockEvent", at=@At("HEAD"))
    private void mcfriend$lid(int type, int data, CallbackInfoReturnable<Boolean> ci) {
        if (type == 1) WindowBlockVisuals.lid((ChestBlockEntity)(Object)this,data > 0);
    }
}
