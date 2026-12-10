package net.donila.friend.entity;

import java.util.UUID;
import net.donila.friend.drop.DeathReturns;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Resource-backed navigation changes, separate from the path search. */
public final class NavigationWork {
    private NavigationWork() {}

    public record DoorMemory(ServerWorld world, UUID lower, UUID upper) {
        public boolean matches(ServerWorld current, BlockPos pos) {
            if (world != current || !WorldAccess.available(current, pos) || !WorldAccess.available(current, pos.up())) return false;
            var placed = Placed.of(current);
            return placed.matchesIdentity(pos, lower) && placed.matchesIdentity(pos.up(), upper)
                    && pair(current, pos);
        }
    }

    private static boolean pair(ServerWorld world, BlockPos pos) {
        var low = world.getBlockState(pos);
        var high = world.getBlockState(pos.up());
        return low.isOf(Blocks.OAK_DOOR) && high.isOf(Blocks.OAK_DOOR)
                && low.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER
                && high.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
    }

    private static boolean safeCell(WalkerEntity actor, ServerWorld world, BlockPos pos) {
        return WorldAccess.autonomous(actor, world, pos, WorldAccess.Action.PLACE)
                && !net.donila.friend.move.Terrain.penWorkProtected(world, pos)
                && !Placed.of(world).есть(pos) && !world.getBlockState(pos).hasBlockEntity()
                && world.getBlockState(pos).isReplaceable();
    }

    private static boolean plain(ItemStack stack, Item item) {
        return !stack.isEmpty() && ItemStack.areItemsAndComponentsEqual(stack, new ItemStack(item));
    }

    private static ItemStack take(WalkerEntity actor, Item item) {
        if (plain(actor.getMainHandStack(), item)) return actor.getMainHandStack().split(1);
        for (int i = 0; i < actor.bag().size(); i++) {
            if (plain(actor.bag().getStack(i), item)) return actor.bag().removeStack(i, 1);
        }
        return ItemStack.EMPTY;
    }

    private static void restore(WalkerEntity actor, ServerWorld world, ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack left = actor.stow(stack);
        if (!left.isEmpty()) DeathReturns.of(world).retain(actor.getBlockPos(), left,
                actor instanceof BoryaEntity borya ? borya.хозяин() : null);
    }

    public static boolean canDoor(WalkerEntity actor, ServerWorld world, BlockPos pos) {
        return actor.howMany(Items.OAK_DOOR) > 0 && safeCell(actor, world, pos)
                && safeCell(actor, world, pos.up()) && WorldAccess.available(world, pos.down())
                && world.getBlockState(pos.down()).isSideSolidFullSquare(world, pos.down(), Direction.UP);
    }

    public static DoorMemory placeDoor(WalkerEntity actor, ServerWorld world, BlockPos pos, BlockState lower) {
        if (!canDoor(actor, world, pos) || !lower.isOf(Blocks.OAK_DOOR)
                || lower.get(DoorBlock.HALF) != DoubleBlockHalf.LOWER) return null;
        ItemStack paid = take(actor, Items.OAK_DOOR);
        if (paid.isEmpty()) return null;
        BlockState upper = lower.with(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        BlockState before = world.getBlockState(pos), beforeUpper = world.getBlockState(pos.up());
        boolean success = false;
        try {
            if (!world.setBlockState(pos, lower, 18) || !world.setBlockState(pos.up(), upper, 18)) return null;
            world.updateNeighbors(pos, lower.getBlock());
            world.updateNeighbors(pos.up(), upper.getBlock());
            if (!pair(world, pos)) return null;
            var placed = Placed.of(world);
            success = true;
            return new DoorMemory(world, placed.trackIdentity(pos), placed.trackIdentity(pos.up()));
        } finally {
            if (!success) {
                if (world.getBlockState(pos.up()).equals(upper)) world.setBlockState(pos.up(), beforeUpper, 18);
                if (world.getBlockState(pos).equals(lower)) world.setBlockState(pos, before, 18);
                restore(actor, world, paid);
            }
        }
    }

    public static boolean removeDoor(WalkerEntity actor, ServerWorld world, BlockPos pos, DoorMemory memory) {
        if (memory == null || !memory.matches(world, pos)
                || !WorldAccess.autonomous(actor, world, pos, WorldAccess.Action.BREAK)
                || !WorldAccess.autonomous(actor, world, pos.up(), WorldAccess.Action.BREAK)) return false;
        if (!world.breakBlock(pos, false, actor)) return false;
        if (world.getBlockState(pos.up()).isOf(Blocks.OAK_DOOR)) {
            if (!Placed.of(world).matchesIdentity(pos.up(), memory.upper()) || !world.breakBlock(pos.up(), false, actor)) return false;
        }
        if (world.getBlockState(pos).isOf(Blocks.OAK_DOOR) || world.getBlockState(pos.up()).isOf(Blocks.OAK_DOOR)) return false;
        restore(actor, world, new ItemStack(Items.OAK_DOOR));
        return true;
    }

    public static boolean placeDirt(WalkerEntity actor, ServerWorld world, BlockPos pos) {
        if (!safeCell(actor, world, pos)) return false;
        ItemStack paid = take(actor, Items.DIRT);
        if (paid.isEmpty()) return false;
        boolean success = false;
        try {
            success = WorldAccess.placeExpected(actor, world, pos, world.getBlockState(pos), Blocks.DIRT.getDefaultState(), 3);
            return success;
        } finally {
            if (!success) restore(actor, world, paid);
        }
    }

    public static boolean interact(WalkerEntity actor, ServerWorld world, BlockPos pos) {
        if (!WorldAccess.autonomous(actor, world, pos, WorldAccess.Action.INTERACT)) return false;
        var state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock)) return true;
        BlockPos other = state.get(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.up() : pos.down();
        return WorldAccess.autonomous(actor, world, other, WorldAccess.Action.INTERACT);
    }
}
