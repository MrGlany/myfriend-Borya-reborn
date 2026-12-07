package net.donila.friend.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.donila.friend.home.Placed;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockItem.class)
public abstract class BlockItemPlacing {
    @WrapMethod(method = "place(Lnet/minecraft/item/ItemPlacementContext;)Lnet/minecraft/util/ActionResult;")
    private ActionResult mcfriend$placementScope(ItemPlacementContext context, Operation<ActionResult> original) {
        if (!(context.getWorld() instanceof ServerWorld world)) return original.call(context);
        var player = context.getPlayer();
        return Placed.duringPlacement(world, player == null ? null : player.getUuid(),
                () -> original.call(context));
    }
}
