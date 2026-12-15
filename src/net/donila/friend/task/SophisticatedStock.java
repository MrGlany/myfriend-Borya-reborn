package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.build.WoodPalette;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.Placed;
import net.donila.friend.net.WorldAccess;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Opt-in block storage bridge. Never exposes mod storage as a mutable vanilla Inventory. */
final class SophisticatedStock {
    private static final int MAX_TARGETS = 64;
    private static boolean loggedFailure;
    private final FarmApproach approach = new FarmApproach(1200);
    private BlockPos pos;
    private BlockEntity expected;
    private BlockState state;
    private UUID owner;
    private long revision;
    private ServerWorld dimension;

    private static boolean supported(BlockEntity be, BlockState state) {
        if (be == null || be.isRemoved()) return false;
        String id = Registries.BLOCK_ENTITY_TYPE.getId(be.getType()).toString();
        return switch (id) {
            case "sophisticatedstorage:chest" -> state.contains(Properties.CHEST_TYPE)
                    && state.get(Properties.CHEST_TYPE) == ChestType.SINGLE && standalone(be);
            case "sophisticatedstorage:barrel", "sophisticatedbackpacks:backpack" -> true;
            default -> false;
        };
    }

    private static boolean standalone(BlockEntity be) {
        try {
            return Boolean.TRUE.equals(be.getClass().getMethod("isMainChest").invoke(be));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            return false;
        }
    }

    private static boolean allowed(BoryaEntity who, ServerWorld world, BlockPos pos) {
        return who.хозяин() != null
                && WorldAccess.explicit(world, who.хозяин(), pos, WorldAccess.Action.CONTAINER)
                && WorldAccess.autonomous(who, world, pos, WorldAccess.Action.CONTAINER)
                && who.хозяин().equals(Placed.of(world).containerOwner(pos));
    }

    static List<BlockPos> nearHome(BoryaEntity who, ServerWorld world) {
        var loader = FabricLoader.getInstance();
        var home = who.дом().дом();
        if (home == null || who.хозяин() == null || (!loader.isModLoaded("sophisticatedstorage")
                && !loader.isModLoaded("sophisticatedbackpacks"))) return List.of();
        int cx = (int)Math.floor(home.x()), cz = (int)Math.floor(home.z());
        var result = new ArrayList<BlockPos>();
        for (int x = (cx-24)>>4; x <= (cx+24)>>4; x++) {
            for (int z = (cz-24)>>4; z <= (cz+24)>>4; z++) {
                var chunk = world.getChunkManager().getWorldChunk(x,z,false);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos p = be.getPos();
                    if (Math.abs(p.getX()-cx)>24 || Math.abs(p.getZ()-cz)>24
                            || p.getY()<home.низ()-1 || p.getY()>home.верх()+1
                            || !BoryaBed.вДоме(home,p) || !supported(be,world.getBlockState(p))
                            || !allowed(who,world,p)) continue;
                    result.add(p.toImmutable());
                }
            }
        }
        result.sort(Comparator.comparingDouble(p -> Vec3d.ofCenter(p).squaredDistanceTo(who.getPos())));
        return result.stream().limit(MAX_TARGETS).toList();
    }

    boolean begin(BoryaEntity who, ServerWorld world, BlockPos target) {
        if (!allowed(who,world,target)) return false;
        BlockState candidate = world.getBlockState(target);
        BlockEntity be = world.getBlockEntity(target);
        if (!supported(be,candidate)) return false;
        pos = target.toImmutable();
        state = candidate;
        expected = be;
        owner = who.хозяин();
        revision = who.interactionRevision();
        dimension = world;
        approach.begin(who);
        return true;
    }

    private boolean valid(BoryaEntity who, ServerWorld world) {
        return pos != null && dimension == world && who.getWorld() == world
                && who.interactionRevision() == revision && owner.equals(who.хозяин())
                && allowed(who,world,pos) && world.getBlockState(pos).equals(state)
                && world.getBlockEntity(pos) == expected && supported(expected,state);
    }

    /** True means the visit has finished, including safe refusal. */
    boolean tick(BoryaEntity who, ServerWorld world, Predicate<ItemStack> wanted, int limit, boolean wood) {
        if (!valid(who,world) || approach.expired(who)) return true;
        Vec3d target = Vec3d.ofCenter(pos);
        if (!approach.ready(who,world,target,pos,null,null)) return false;
        if (!valid(who,world)) return true;
        var hit = world.raycast(new RaycastContext(who.getEyePos(),target,
                RaycastContext.ShapeType.OUTLINE,RaycastContext.FluidHandling.NONE,who));
        if (hit.getType()!=HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos)) return true;
        Direction side = hit.getSide();
        try {
            Storage<ItemVariant> source = ItemStorage.SIDED.find(world,pos,side);
            if (source == null) return true;
            Predicate<ItemStack> filter = wanted;
            if (wood) {
                WoodPalette family = null;
                for (var view : source) {
                    if (view.isResourceBlank() || view.getAmount() <= 0) continue;
                    ItemStack stack = view.getResource().toStack();
                    if (wanted.test(stack)) { family = WoodPalette.forItem(stack.getItem()); break; }
                }
                if (family == null) return true;
                WoodPalette selected = family;
                filter = stack -> wanted.test(stack) && WoodPalette.forItem(stack.getItem()) == selected;
            }
            long moved = transfer(source,InventoryStorage.of(who.bag(),null),filter,limit,
                    () -> valid(who,world) && FarmApproach.reachable(who,world,target,pos));
            if (moved > 0) who.swingHand(Hand.MAIN_HAND);
        } catch (RuntimeException | LinkageError failure) {
            if (!loggedFailure) {
                loggedFailure = true;
                McFriend.LOGGER.warn("Sophisticated stock transfer refused",failure);
            }
        }
        return true;
    }

    static long transfer(Storage<ItemVariant> from, Storage<ItemVariant> to, Predicate<ItemStack> wanted,
                         int limit, BooleanSupplier permitted) {
        if (from == null || to == null || from == to || limit <= 0 || !permitted.getAsBoolean()) return 0;
        try (Transaction tx = Transaction.openOuter()) {
            long moved = StorageUtil.move(from,to,v -> wanted.test(v.toStack()),limit,tx);
            if (moved <= 0 || !permitted.getAsBoolean()) return 0;
            tx.commit();
            return moved;
        }
    }

    void stop(BoryaEntity who) {
        if (pos != null) approach.stop(who);
        pos = null; expected = null; state = null; owner = null; dimension = null;
    }
}
