package net.donila.friend.box;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.net.WorldAccess;
import net.minecraft.util.math.Vec3d;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Optional Lootr 1.21.1 API bridge. No fake player, raw loot tables, or new UUID.
 * The actual player's saved inventory is the only permitted loot source. */
public final class LootrCompatibility {
    private static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("lootr");
    private static final AtomicBoolean WARNED = new AtomicBoolean();
    private LootrCompatibility() {}

    public static boolean personal(BlockState state) {
        return "lootr".equals(Registries.BLOCK.getId(state.getBlock()).getNamespace());
    }

    /** Only the explicitly supported native chest/barrel types; never use the shared Inventory. */
    public static boolean supported(BlockState state) {
        if (!INSTALLED || !personal(state)) return false;
        String id = Registries.BLOCK.getId(state.getBlock()).getPath();
        return !id.contains("trapped") && (state.getBlock() instanceof net.minecraft.block.ChestBlock
                || state.getBlock() instanceof net.minecraft.block.BarrelBlock);
    }

    public static Inventory openForOwner(BoryaEntity who, ServerWorld world, BlockPos pos, BlockEntity expected,
                                         ServerPlayerEntity owner) {
        if (!INSTALLED || who == null || expected == null || owner == null || !owner.getUuid().equals(who.хозяин())
                || who.getWorld()!=world || !who.isAlive() || owner.getWorld() != world || !owner.isAlive()
                || owner.isSpectator() || world.getServer().getPlayerManager().getPlayer(owner.getUuid()) != owner
                || !net.donila.friend.net.WorldAccess.available(world,pos)
                || world.getBlockEntity(pos) != expected || expected.isRemoved()
                || !supported(world.getBlockState(pos))
                || !WorldAccess.explicit(world,owner.getUuid(),pos,WorldAccess.Action.CONTAINER)
                || !WorldAccess.autonomous(who,world,pos,WorldAccess.Action.CONTAINER)
                || who.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos))>9
                || !Box.visible(world,who.getEyePos(),pos)) return null;
        try {
            return Api.INSTANCE.open(world,pos,expected,owner);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            if (WARNED.compareAndSet(false,true))
                McFriend.LOGGER.warn("Lootr API unavailable; skipping personal container without vanilla fallback",error);
            return null;
        }
    }

    private static final class Api {
        private static final Api INSTANCE = create();
        private final Method ready, disabled, resolve, canOpen, canDecay, decayed, open, inventory, opened;
        private final java.lang.reflect.Field implementation;
        private final Class<?> provider, personalInventory;

        private static Api create() {
            try { return new Api(); }
            catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }

        private Api() throws ReflectiveOperationException {
            String prefix = "noobanidus.mods.lootr.common.api.";
            Class<?> api = Class.forName(prefix+"LootrAPI");
            Class<?> contract = Class.forName(prefix+"ILootrAPI");
            provider = Class.forName(prefix+"data.ILootrInfoProvider");
            personalInventory = Class.forName(prefix+"data.inventory.ILootrInventory");
            Class<?> builder = Class.forName(prefix+"MenuBuilder");
            ready = api.getMethod("isReady");
            disabled = api.getMethod("isDisabled");
            resolve = api.getMethod("resolveBlockEntity",BlockEntity.class);
            canOpen = provider.getMethod("canPlayerOpen",ServerPlayerEntity.class);
            canDecay = provider.getMethod("canDecay");
            decayed = api.getMethod("isDecayed",provider);
            implementation = api.getField("INSTANCE");
            open = contract.getMethod("handleProviderOpen",provider,ServerPlayerEntity.class,builder,boolean.class);
            inventory = api.getMethod("getInventory",provider,ServerPlayerEntity.class);
            opened = provider.getMethod("hasServerOpened",net.minecraft.entity.player.PlayerEntity.class);
        }

        private Inventory open(ServerWorld world,BlockPos pos,BlockEntity expected,ServerPlayerEntity owner)
                throws ReflectiveOperationException {
            if (!Boolean.TRUE.equals(ready.invoke(null)) || Boolean.TRUE.equals(disabled.invoke(null))) return null;
            Object target = resolve.invoke(null,expected);
            if (!provider.isInstance(target) || !Boolean.TRUE.equals(canOpen.invoke(target,owner))) return null;
            // Do not trigger destruction of an expired container on behalf of a companion.
            if (Boolean.TRUE.equals(canDecay.invoke(target)) && Boolean.TRUE.equals(decayed.invoke(null,target))) return null;
            // Native open lifecycle (owner/team identity, refresh, advancement, visual opener);
            // hideMenu=true prevents hijacking the owner's current screen.
            open.invoke(implementation.get(null),target,owner,null,true);
            if (world.getBlockEntity(pos)!=expected || expected.isRemoved()
                    || !Boolean.TRUE.equals(opened.invoke(target,owner))) return null;
            Object result=inventory.invoke(null,target,owner);
            return personalInventory.isInstance(result) && result instanceof Inventory inv ? inv : null;
        }
    }
}
