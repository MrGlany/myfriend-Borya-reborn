package net.donila.friend.place;

import java.util.UUID;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.inventory.Inventory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Container memory is updated by actual block changes, not by attempted clicks. */
public final class Watch {
    private Watch() {}

    public static void changed(ServerWorld world, BlockPos pos, BlockState before, BlockState after, UUID actor) {
        if (before.getBlock() == after.getBlock()) return;
        // A replaced container must not inherit the previous container's ownership or contents.
        if (before.getBlock() instanceof BlockEntityProvider) {
            Book.of(world).forget(pos);
        }
        if (actor != null && after.getBlock() instanceof BlockEntityProvider
                && world.getBlockEntity(pos) instanceof Inventory) {
            Book.of(world).own(pos, Book.Whose.OWN);
        }
    }
}
