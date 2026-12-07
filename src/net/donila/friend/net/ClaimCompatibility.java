package net.donila.friend.net;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import net.donila.friend.McFriend;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Optional claim integrations using only published API entry points. Minecraft
 * classes are referenced by type (Loom remaps them); API names are not obfuscated.
 * No fake player, dependency download, global bypass or mutation of owner inventory.
 */
final class ClaimCompatibility {
    @FunctionalInterface
    private interface Check {
        boolean allow(ServerWorld world, UUID owner, LivingEntity actor, BlockPos pos,
                      WorldAccess.Action action) throws ReflectiveOperationException;
    }
    private record Integration(String id, Check check, AtomicBoolean warned) {
        boolean allow(ServerWorld world, UUID owner, LivingEntity actor, BlockPos pos, WorldAccess.Action action) {
            try {
                return check.allow(world, owner, actor, pos, action);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                if (warned.compareAndSet(false, true))
                    McFriend.LOGGER.warn("Claim API {} unavailable; denying companion world work", id, e);
                return false;
            }
        }
    }

    private static Integration integration(String id, Check check) {
        return FabricLoader.getInstance().isModLoaded(id) ? new Integration(id, check, new AtomicBoolean()) : null;
    }
    private static final Integration FTB = integration("ftbchunks", (w,o,a,p,k) -> Ftb.API.allow(w,o,a,p,k));
    private static final Integration OPAC = integration("openpartiesandclaims", (w,o,a,p,k) -> Opac.API.allow(w,o,a,p,k));

    private ClaimCompatibility() {}

    static boolean allow(ServerWorld world, UUID owner, LivingEntity actor, BlockPos pos, WorldAccess.Action action) {
        return (FTB == null || FTB.allow(world, owner, actor, pos, action))
                && (OPAC == null || OPAC.allow(world, owner, actor, pos, action));
    }

    private static Entity ownerInWorld(ServerWorld world, UUID owner) {
        if (owner == null) return null;
        var player = world.getServer().getPlayerManager().getPlayer(owner);
        return player != null && player.getWorld() == world && player.isAlive() && !player.isSpectator() ? player : null;
    }

    // Lazy holders cache API metadata; never cache world/manager/player objects.
    private static final class Ftb {
        static final Ftb API = create();
        private final Method api, loaded, manager, getChunk, prevent;
        private final Constructor<?> chunk;
        private final Object policy;

        private static Ftb create() {
            try { return new Ftb(); }
            catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        private Ftb() throws ReflectiveOperationException {
            Class<?> entry = Class.forName("dev.ftb.mods.ftbchunks.api.FTBChunksAPI");
            Class<?> access = Class.forName("dev.ftb.mods.ftbchunks.api.FTBChunksAPI$API");
            Class<?> mgr = Class.forName("dev.ftb.mods.ftbchunks.api.ClaimedChunkManager");
            Class<?> protection = Class.forName("dev.ftb.mods.ftbchunks.api.Protection");
            Class<?> chunkType = Class.forName("dev.ftb.mods.ftblibrary.math.ChunkDimPos");
            api = entry.getMethod("api");
            loaded = access.getMethod("isManagerLoaded");
            manager = access.getMethod("getManager");
            getChunk = mgr.getMethod("getChunk", chunkType);
            chunk = chunkType.getConstructor(RegistryKey.class, int.class, int.class);
            prevent = mgr.getMethod("shouldPreventInteraction", Entity.class, Hand.class, BlockPos.class, protection, Entity.class);
            // Fabric's combined interaction/edit permission, not the NeoForge-only split policy.
            policy = protection.getField("EDIT_AND_INTERACT_BLOCK").get(null);
        }
        boolean allow(ServerWorld world, UUID owner, LivingEntity actor, BlockPos pos, WorldAccess.Action action)
                throws ReflectiveOperationException {
            Object access = api.invoke(null);
            if (!Boolean.TRUE.equals(loaded.invoke(access))) return false;
            Object mgr = manager.invoke(access);
            Entity player = ownerInWorld(world, owner);
            if (player == null) {
                // FTB explicitly allows non-player actors in this API. Never use
                // that bypass: without a live owner, only wilderness is allowed.
                return getChunk.invoke(mgr, chunk.newInstance(world.getRegistryKey(), pos.getX() >> 4, pos.getZ() >> 4)) == null;
            }
            return Boolean.FALSE.equals(prevent.invoke(mgr, player, Hand.MAIN_HAND, pos, policy, null));
        }
    }

    private static final class Opac {
        static final Opac API = create();
        private final Method get, protection, interact, place, claims, claimAt;
        private final boolean extendedInteraction;

        private static Opac create() {
            try { return new Opac(); }
            catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        private Opac() throws ReflectiveOperationException {
            Class<?> entry = Class.forName("xaero.pac.common.server.api.OpenPACServerAPI");
            Class<?> prot = Class.forName("xaero.pac.common.server.claims.protection.api.IChunkProtectionAPI");
            get = entry.getMethod("get", MinecraftServer.class);
            protection = entry.getMethod("getChunkProtection");
            claims = entry.getMethod("getServerClaimsManager");
            claimAt = claims.getReturnType().getMethod("get", net.minecraft.util.Identifier.class, int.class, int.class);
            Method interaction;
            boolean extended;
            try {
                interaction = prot.getMethod("onBlockInteraction", Entity.class, Hand.class, ItemStack.class,
                        ServerWorld.class, BlockPos.class, Direction.class, boolean.class, boolean.class, boolean.class);
                extended = true;
            } catch (NoSuchMethodException olderApi) {
                interaction = prot.getMethod("onBlockInteraction", Entity.class, Hand.class, ItemStack.class,
                        ServerWorld.class, BlockPos.class, Direction.class, boolean.class, boolean.class);
                extended = false;
            }
            interact = interaction;
            extendedInteraction = extended;
            place = prot.getMethod("onEntityPlaceBlock", Entity.class, ServerWorld.class, BlockPos.class);
        }
        boolean allow(ServerWorld world, UUID owner, LivingEntity actor, BlockPos pos, WorldAccess.Action action)
                throws ReflectiveOperationException {
            Object api = get.invoke(null, world.getServer());
            Object prot = protection.invoke(api);
            Entity player = ownerInWorld(world, owner);
            if (player == null && claimAt.invoke(claims.invoke(api), world.getRegistryKey().getValue(),
                    pos.getX() >> 4, pos.getZ() >> 4) != null) return false;
            Entity subject = player != null ? player : actor;
            if (action == WorldAccess.Action.PLACE)
                return Boolean.FALSE.equals(place.invoke(prot, subject, world, pos));
            boolean breaking = action == WorldAccess.Action.BREAK;
            if (extendedInteraction)
                return Boolean.FALSE.equals(interact.invoke(prot, subject, Hand.MAIN_HAND, ItemStack.EMPTY,
                        world, pos, Direction.UP, breaking, false, action == WorldAccess.Action.INTERACT));
            return Boolean.FALSE.equals(interact.invoke(prot, subject, Hand.MAIN_HAND, ItemStack.EMPTY,
                    world, pos, Direction.UP, breaking, false));
        }
    }
}
