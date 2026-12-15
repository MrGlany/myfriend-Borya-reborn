/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.box;

import java.util.function.Predicate;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.TrappedChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

public final class Box {
    private Box() {
    }

    public static Inventory at(World level, BlockPos where) {
        if (!available(level, where)) return null;
        BlockState state = level.getBlockState(where);
        // Personal loot must never fall back to a block entity's shared/reference inventory.
        if (state.getBlock() instanceof TrappedChestBlock || LootrCompatibility.personal(state)) return null;
        String namespace=net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).getNamespace();
        if(namespace.equals("sophisticatedstorage")||namespace.equals("sophisticatedbackpacks"))return null;
        BlockEntity entity = level.getBlockEntity(where);
        if (!(entity instanceof Inventory inventory) || entity.isRemoved()) return null;
        if (state.getBlock() instanceof ChestBlock chest) {
            if (state.get(Properties.CHEST_TYPE) != ChestType.SINGLE && partner(level, where, state) == null) return null;
            return ChestBlock.getInventory(chest, state, level, where, true);
        }
        return inventory;
    }

    /** Explicit orders must have permission at every physical container cell. */
    public static Inventory authorizedAt(net.minecraft.server.world.ServerWorld world, BlockPos pos, java.util.UUID owner) {
        if (!net.donila.friend.net.BoryaAccess.canAccessContainer(world, owner, pos)) return null;
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock)
                || !net.donila.friend.net.WorldAccess.containerAllowed(world, pos, owner)) return null;
        if (state.getBlock() instanceof ChestBlock && state.get(Properties.CHEST_TYPE) != ChestType.SINGLE) {
            BlockPos other = partner(world, pos, state);
            if (other == null || !net.donila.friend.net.BoryaAccess.canAccessContainer(world, owner, other)
                    || !net.donila.friend.net.WorldAccess.containerAllowed(world, other, owner)) return null;
        }
        return at(world, pos);
    }

    public static Inventory autonomousAt(net.donila.friend.entity.BoryaEntity who, net.minecraft.server.world.ServerWorld world, BlockPos pos) {
        var action = net.donila.friend.net.WorldAccess.Action.CONTAINER;
        if (!net.donila.friend.net.WorldAccess.autonomous(who, world, pos, action)
                || !net.donila.friend.net.WorldAccess.containerAllowed(world, pos, who.хозяин())) return null;
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.get(Properties.CHEST_TYPE) != ChestType.SINGLE) {
            BlockPos other = partner(world, pos, state);
            if (other == null || !net.donila.friend.net.WorldAccess.autonomous(who, world, other, action)
                    || !net.donila.friend.net.WorldAccess.containerAllowed(world, other, who.хозяин())) return null;
        }
        return at(world, pos);
    }

    public static BlockPos otherHalf(World world, BlockPos pos) {
        if (!available(world, pos)) return null;
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof ChestBlock && state.get(Properties.CHEST_TYPE) != ChestType.SINGLE
                ? partner(world, pos, state) : null;
    }

    private static boolean available(World level, BlockPos where) {
        return where != null && !level.isOutOfHeightLimit(where) && level.isChunkLoaded(where.getX() >> 4, where.getZ() >> 4);
    }

    /** Reject a broken or unloaded double chest instead of treating half as a new container. */
    private static BlockPos partner(World level, BlockPos where, BlockState state) {
        BlockPos other = where.offset(ChestBlock.getFacing(state));
        if (!available(level, other)) return null;
        BlockState candidate = level.getBlockState(other);
        if (candidate.getBlock() != state.getBlock()
                || candidate.get(Properties.CHEST_TYPE) == ChestType.SINGLE
                || candidate.get(Properties.CHEST_TYPE) == state.get(Properties.CHEST_TYPE)
                || candidate.get(Properties.HORIZONTAL_FACING) != state.get(Properties.HORIZONTAL_FACING)
                || !other.offset(ChestBlock.getFacing(candidate)).equals(where)) return null;
        BlockEntity entity = level.getBlockEntity(other);
        return entity instanceof Inventory && !entity.isRemoved() ? other : null;
    }

    public static boolean trapped(World level, BlockPos where) {
        return available(level, where) && level.getBlockState(where).getBlock() instanceof TrappedChestBlock;
    }

    public static boolean visible(World level, Vec3d eyes, BlockPos where) {
        BlockHitResult hit = level.raycast(new RaycastContext(eyes, Vec3d.ofCenter((Vec3i)where), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, ShapeContext.absent()));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(where);
    }

    public static int moveOne(Inventory from, Inventory into, Predicate<ItemStack> fits) {
        if (from == null || into == null || from == into) {
            return 0;
        }
        for (int slot = 0; slot < from.size(); ++slot) {
            int left;
            int was;
            int went;
            ItemStack stack = from.getStack(slot);
            if (stack.isEmpty() || !fits.test(stack) || (went = (was = stack.getCount()) - (left = Box.fit(into, stack.copyWithCount(was)))) == 0) continue;
            stack.decrement(went);
            from.setStack(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
            from.markDirty();
            into.markDirty();
            return went;
        }
        return 0;
    }

    public static void open(World level, BlockPos where) {
        Box.lid(level, where, true);
    }

    public static void close(World level, BlockPos where) {
        Box.lid(level, where, false);
    }

    private static void lid(World level, BlockPos where, boolean open) {
        if (!available(level, where)) return;
        BlockState state = level.getBlockState(where);
        if (state.getBlock() instanceof TrappedChestBlock) return;
        if (state.getBlock() instanceof ChestBlock) {
            BlockPos half = null;
            if (state.get(Properties.CHEST_TYPE) != ChestType.SINGLE) {
                half = partner(level, where, state);
                if (half == null) return;
            }
            // Record Borya's own interaction before the deferred vanilla event.
            // The preview does not depend on a nearby real client receiving that event.
            if (level.getBlockEntity(where) instanceof net.minecraft.block.entity.ChestBlockEntity chest)
                net.donila.friend.okno.WindowBlockVisuals.lid(chest, open);
            level.addSyncedBlockEvent(where, state.getBlock(), 1, open ? 1 : 0);
            if (half != null) {
                if (level.getBlockEntity(half) instanceof net.minecraft.block.entity.ChestBlockEntity chest)
                    net.donila.friend.okno.WindowBlockVisuals.lid(chest, open);
                level.addSyncedBlockEvent(half, state.getBlock(), 1, open ? 1 : 0);
            }
            Box.sound(level, where, open ? SoundEvents.BLOCK_CHEST_OPEN : SoundEvents.BLOCK_CHEST_CLOSE);
            return;
        }
        if (state.getBlock() instanceof BarrelBlock) {
            Box.sound(level, where, open ? SoundEvents.BLOCK_BARREL_OPEN : SoundEvents.BLOCK_BARREL_CLOSE);
        }
    }

    private static void sound(World level, BlockPos where, SoundEvent what) {
        level.playSound(null, (double)where.getX() + 0.5, (double)where.getY() + 0.5, (double)where.getZ() + 0.5, what, SoundCategory.BLOCKS, 0.5f, level.getRandom().nextFloat() * 0.1f + 0.9f);
    }

    public static int count(Inventory box, Predicate<ItemStack> fits) {
        if (box == null) {
            return 0;
        }
        int total = 0;
        for (int slot = 0; slot < box.size(); ++slot) {
            ItemStack stack = box.getStack(slot);
            if (stack.isEmpty() || !fits.test(stack)) continue;
            total += stack.getCount();
        }
        return total;
    }

    public static boolean has(Inventory box, Predicate<ItemStack> fits) {
        if (box == null) {
            return false;
        }
        for (int slot = 0; slot < box.size(); ++slot) {
            ItemStack stack = box.getStack(slot);
            if (stack.isEmpty() || !fits.test(stack)) continue;
            return true;
        }
        return false;
    }

    public static int move(Inventory from, Inventory into, Predicate<ItemStack> fits, int howMany) {
        if (from == null || into == null || from == into || howMany <= 0) {
            return 0;
        }
        int moved = 0;
        for (int slot = 0; slot < from.size() && moved < howMany; ++slot) {
            ItemStack part;
            int left;
            ItemStack stack = from.getStack(slot);
            if (stack.isEmpty() || !fits.test(stack)) continue;
            int want = Math.min(stack.getCount(), howMany - moved);
            int went = want - (left = Box.fit(into, part = stack.copyWithCount(want)));
            if (went == 0) continue;
            stack.decrement(went);
            if (stack.isEmpty()) {
                from.setStack(slot, ItemStack.EMPTY);
            } else {
                from.setStack(slot, stack);
            }
            moved += went;
        }
        if (moved > 0) {
            from.markDirty();
            into.markDirty();
        }
        return moved;
    }

    /** Insert a copy, respecting slot validity and both stack limits; return the remainder. */
    public static ItemStack insert(Inventory into, ItemStack stack) {
        if (stack.isEmpty() || into == null) return stack.copy();
        int left = fit(into, stack);
        if (left != stack.getCount()) into.markDirty();
        return left == 0 ? ItemStack.EMPTY : stack.copyWithCount(left);
    }

    private static int fit(Inventory into, ItemStack stack) {
        int slot;
        int left = stack.getCount();
        for (slot = 0; slot < into.size() && left > 0; ++slot) {
            int room;
            ItemStack there = into.getStack(slot);
            if (there.isEmpty() || !into.isValid(slot, stack) || !ItemStack.areItemsAndComponentsEqual((ItemStack)there, (ItemStack)stack) || (room = Math.min(there.getMaxCount(), into.getMaxCountPerStack()) - there.getCount()) <= 0) continue;
            int put = Math.min(room, left);
            there.increment(put);
            into.setStack(slot, there);
            left -= put;
        }
        for (slot = 0; slot < into.size() && left > 0; ++slot) {
            ItemStack part;
            if (!into.getStack(slot).isEmpty() || !into.isValid(slot, part = stack.copyWithCount(1))) continue;
            int put = Math.min(Math.min(stack.getMaxCount(), into.getMaxCountPerStack()), left);
            into.setStack(slot, stack.copyWithCount(put));
            left -= put;
        }
        return left;
    }
}

