package net.donila.friend.net;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;

/** Server-side permission gateway. Protection plugins can veto operations without
 * impersonating a player or changing their held item. A veto never grants access. */
public final class WorldAccess {
    public enum Action { BREAK, PLACE, CONTAINER, INTERACT }
    @FunctionalInterface
    public interface Permission {
        boolean allow(ServerWorld world, UUID owner, LivingEntity actor, BlockPos pos, Action action);
    }

    public static final Event<Permission> CHECK = EventFactory.createArrayBacked(Permission.class,
            listeners -> (world, owner, actor, pos, action) -> {
                for (Permission listener : listeners) {
                    try {
                        if (!listener.allow(world, owner, actor, pos, action)) return false;
                    } catch (RuntimeException failure) {
                        net.donila.friend.McFriend.LOGGER.warn("World permission callback failed; denying {}", action, failure);
                        return false;
                    }
                }
                return true;
            });

    public static final net.minecraft.registry.tag.TagKey<net.minecraft.block.Block> PROTECTED_WORK_BLOCKS =
            net.minecraft.registry.tag.TagKey.of(net.minecraft.registry.RegistryKeys.BLOCK,
                    net.minecraft.util.Identifier.of("mcfriend", "protected_work_blocks"));

    private WorldAccess() {}

    public static boolean available(ServerWorld world, BlockPos pos) {
        return pos != null && world.canSetBlock(pos) && world.getWorldBorder().contains(pos)
                && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static boolean explicit(ServerWorld world, UUID owner, BlockPos pos, Action action) {
        if (owner == null || !available(world, pos) || world.getBlockState(pos).isIn(PROTECTED_WORK_BLOCKS)) return false;
        var player = world.getServer().getPlayerManager().getPlayer(owner);
        return player != null && player.isAlive() && !player.isSpectator() && player.getWorld() == world
                && player.canModifyBlocks() && world.canPlayerModifyAt(player, pos)
                && ClaimCompatibility.allow(world, owner, player, pos, action)
                && CHECK.invoker().allow(world, owner, player, pos.toImmutable(), action);
    }

    /** Cheap global permission for route planning; coordinate-specific checks remain at execution. */
    public static boolean navigationWorkAllowed(LivingEntity actor, ServerWorld world) {
        if (actor == null || actor.getWorld() != world || !actor.isAlive()
                || !world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return false;
        UUID owner = actor instanceof BoryaEntity borya ? borya.хозяин() : null;
        var player = owner == null ? null : world.getServer().getPlayerManager().getPlayer(owner);
        return player == null || (player.isAlive() && !player.isSpectator() && player.canModifyBlocks());
    }

    public static boolean autonomous(LivingEntity actor, ServerWorld world, BlockPos pos, Action action) {
        if (actor == null || actor.getWorld() != world || !actor.isAlive() || !available(world, pos)
                || world.getBlockState(pos).isIn(PROTECTED_WORK_BLOCKS)
                || (action != Action.INTERACT && !navigationWorkAllowed(actor, world))) return false;
        UUID owner = actor instanceof BoryaEntity borya ? borya.хозяин() : null;
        var server = world.getServer();
        var player = owner == null ? null : server.getPlayerManager().getPlayer(owner);
        if (player != null && (!player.isAlive() || player.isSpectator() || !player.canModifyBlocks()
                || !world.canPlayerModifyAt(player, pos))) return false;
        // Offline/unowned companions do not inherit an operator exemption.
        if (player == null && server.isDedicated() && world == server.getOverworld()) {
            int radius = server.getSpawnProtectionRadius();
            BlockPos spawn = world.getSpawnPos();
            if (radius > 0 && Math.max(Math.abs((long)pos.getX() - spawn.getX()),
                    Math.abs((long)pos.getZ() - spawn.getZ())) <= radius) return false;
        }
        return ClaimCompatibility.allow(world, owner, actor, pos, action)
                && CHECK.invoker().allow(world, owner, actor, pos.toImmutable(), action);
    }

    /** Container access checks real placement attribution and vanilla locks.
     * Unknown legacy ownership stays unknown; no proximity-based ownership claim. */
    public static boolean containerAllowed(ServerWorld world, BlockPos pos, UUID owner) {
        if (!available(world, pos)) return false;
        UUID placedBy = net.donila.friend.home.Placed.of(world).containerOwner(pos);
        if (placedBy != null && !placedBy.equals(owner)) return false;
        if (!(world.getBlockEntity(pos) instanceof net.minecraft.block.entity.LockableContainerBlockEntity container)
                || container.isRemoved()) return false;
        var player = owner == null ? null : world.getServer().getPlayerManager().getPlayer(owner);
        if (player != null && player.getWorld() == world) return container.checkUnlocked(player);
        // No real key is available while the owner is offline. Empty locks remain usable.
        return container.createNbt(world.getRegistryManager()).getString("Lock").isEmpty();
    }

    public static boolean ordinaryBlock(BlockState state) {
        return !state.isIn(PROTECTED_WORK_BLOCKS) && !state.hasBlockEntity() && !state.contains(net.minecraft.state.property.Properties.DOUBLE_BLOCK_HALF)
                && !(state.getBlock() instanceof net.minecraft.block.PistonHeadBlock)
                && !(state.getBlock() instanceof net.minecraft.block.PistonBlock && state.get(net.minecraft.block.PistonBlock.EXTENDED));
    }

    private static boolean breakAllowed(LivingEntity actor, ServerWorld world, BlockPos pos, BlockState expected) {
        return autonomous(actor, world, pos, Action.BREAK) && !expected.isAir()
                && world.getBlockState(pos).equals(expected) && expected.getHardness(world, pos) >= 0;
    }

    public static boolean breakExpected(LivingEntity actor, ServerWorld world, BlockPos pos,
                                        BlockState expected, boolean drop) {
        if (!ordinaryBlock(expected) || !breakAllowed(actor, world, pos, expected)) return false;
        var tool = actor.getMainHandStack();
        boolean loot = drop && world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS)
                && net.donila.friend.move.Breaking.сДобычей(expected, tool);
        var stacks = loot ? net.minecraft.block.Block.getDroppedStacks(expected, world, pos, null, actor, tool) : java.util.List.<net.minecraft.item.ItemStack>of();
        if (!world.breakBlock(pos, false, actor)) return false;
        for (var stack : stacks) {
            if (!net.donila.friend.drop.DeathReturns.spawn(world, pos, stack, null))
                net.donila.friend.drop.DeathReturns.of(world).retain(pos, stack, null);
        }
        if (loot) expected.onStacksDropped(world, pos, tool, true);
        return true;
    }

    /** The sole block-entity recovery exception: the companion's confirmed empty furnace. */
    public static boolean recoverFurnace(BoryaEntity actor, ServerWorld world, BlockPos pos, BlockState expected) {
        if (!breakAllowed(actor, world, pos, expected) || !actor.workshopBlocks().matches(world, pos)
                || !expected.isOf(net.minecraft.block.Blocks.FURNACE)
                || !(world.getBlockEntity(pos) instanceof net.minecraft.block.entity.AbstractFurnaceBlockEntity furnace)
                || !furnace.isEmpty()) return false;
        return world.breakBlock(pos, false, actor);
    }

    public static boolean placeExpected(LivingEntity actor, ServerWorld world, BlockPos pos,
                                        BlockState before, BlockState after, int flags) {
        return changeExpected(actor, world, pos, before, after, flags, Action.PLACE);
    }

    /** State-only changes (harvesting, lighting) still require the appropriate permission. */
    public static boolean changeExpected(LivingEntity actor, ServerWorld world, BlockPos pos,
                                         BlockState before, BlockState after, int flags, Action action) {
        return autonomous(actor, world, pos, action) && world.getBlockState(pos).equals(before)
                && world.setBlockState(pos, after, flags) && world.getBlockState(pos).equals(after);
    }
}
