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
    private BlockPos partner;
    private BlockEntity partnerEntity;
    private BlockState partnerState;

    static boolean nativeBlock(BlockState state) {
        String namespace=Registries.BLOCK.getId(state.getBlock()).getNamespace();
        return namespace.equals("sophisticatedstorage")||namespace.equals("sophisticatedbackpacks");
    }

    static boolean supported(BlockEntity be, BlockState state) {
        if (be == null || be.isRemoved() || !nativeBlock(state)) return false;
        String id = Registries.BLOCK_ENTITY_TYPE.getId(be.getType()).toString();
        return switch (id) {
            case "sophisticatedstorage:chest" -> state.contains(Properties.CHEST_TYPE)
                    && (state.get(Properties.CHEST_TYPE) != ChestType.SINGLE || standalone(be));
            case "sophisticatedstorage:barrel", "sophisticatedbackpacks:backpack" -> true;
            default -> false;
        };
    }

    private static Boolean mainChest(BlockEntity be) {
        if(be==null)return null;
        try {
            Object value=be.getClass().getMethod("isMainChest").invoke(be);
            return value instanceof Boolean b?b:null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            return null;
        }
    }

    private static boolean standalone(BlockEntity be) { return Boolean.TRUE.equals(mainChest(be)); }

    /** Verify the actual mod link without asking it to resolve an arbitrary unloaded position. */
    private static boolean linked(BlockEntity secondary,BlockEntity main) {
        try {
            var field=secondary.getClass().getDeclaredField("doubleMainPos");
            return field.trySetAccessible() && main.getPos().equals(field.get(secondary));
        } catch(ReflectiveOperationException | RuntimeException | LinkageError failure){return false;}
    }

    private static boolean allowed(BoryaEntity who, ServerWorld world, BlockPos pos) {
        return who.хозяин() != null
                && WorldAccess.explicit(world, who.хозяин(), pos, WorldAccess.Action.CONTAINER)
                && WorldAccess.autonomous(who, world, pos, WorldAccess.Action.CONTAINER)
                && who.хозяин().equals(Placed.of(world).containerOwner(pos))
                && net.donila.friend.home.StockAccess.permitted(world,pos,who.хозяин());
    }

    static boolean candidate(BoryaEntity who, ServerWorld world, BlockPos pos) {
        return WorldAccess.available(world,pos) && supported(world.getBlockEntity(pos),world.getBlockState(pos))
                && allowed(who,world,pos)
                && validPair(who,world,pos);
    }

    private static BlockPos other(BlockState state,BlockPos pos) {
        if (!state.contains(Properties.CHEST_TYPE) || state.get(Properties.CHEST_TYPE)==ChestType.SINGLE) return null;
        return pos.offset(net.minecraft.block.ChestBlock.getFacing(state));
    }

    private static boolean validPair(BoryaEntity who,ServerWorld world,BlockPos pos) {
        var state=world.getBlockState(pos);
        if (!state.contains(Properties.CHEST_TYPE)) return true;
        if (net.minecraft.block.ChestBlock.isChestBlocked(world,pos)) return false;
        BlockPos second=other(state,pos);
        if(second==null)return standalone(world.getBlockEntity(pos));
        if(!allowed(who,world,second))return false;
        var pair=world.getBlockState(second);
        var be=world.getBlockEntity(second);
        Boolean main=mainChest(world.getBlockEntity(pos)), otherMain=mainChest(be);
        return main!=null && otherMain!=null && !main.equals(otherMain)
                && pair.getBlock()==state.getBlock() && supported(be,pair)
                && (main?linked(be,world.getBlockEntity(pos)):linked(world.getBlockEntity(pos),be))
                && pair.contains(Properties.CHEST_TYPE) && pair.get(Properties.CHEST_TYPE)!=ChestType.SINGLE
                && pair.get(Properties.CHEST_TYPE)!=state.get(Properties.CHEST_TYPE)
                && pair.get(Properties.HORIZONTAL_FACING)==state.get(Properties.HORIZONTAL_FACING)
                && pos.equals(other(pair,second))
                && !net.minecraft.block.ChestBlock.isChestBlocked(world,second);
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
                            || !candidate(who,world,p) || !who.tasks().chestKnowledge().mayRetry(who,world,p)) continue;
                    if (other(world.getBlockState(p),p)!=null && !standalone(be)) continue;
                    result.add(p.toImmutable());
                }
            }
        }
        result.sort(Comparator.comparingDouble(p -> Vec3d.ofCenter(p).squaredDistanceTo(who.getPos())));
        return result.stream().limit(MAX_TARGETS).toList();
    }

    boolean begin(BoryaEntity who, ServerWorld world, BlockPos target) {
        if (!capture(who,world,target)) return false;
        approach.begin(who);
        return true;
    }

    boolean capture(BoryaEntity who,ServerWorld world,BlockPos target) {
        if (!candidate(who,world,target)) return false;
        BlockState candidate = world.getBlockState(target);
        BlockEntity be = world.getBlockEntity(target);
        if (!supported(be,candidate)) return false;
        pos = target.toImmutable();
        state = candidate;
        expected = be;
        owner = who.хозяин();
        revision = who.interactionRevision();
        dimension = world;
        partner=other(state,pos);
        partnerEntity=partner==null?null:world.getBlockEntity(partner);
        partnerState=partner==null?null:world.getBlockState(partner);
        return true;
    }

    private boolean valid(BoryaEntity who, ServerWorld world) {
        return pos != null && dimension == world && who.getWorld() == world
                && who.interactionRevision() == revision && owner.equals(who.хозяин())
                && allowed(who,world,pos) && world.getBlockState(pos).equals(state)
                && world.getBlockEntity(pos) == expected && supported(expected,state) && validPair(who,world,pos)
                && (partner==null || world.getBlockEntity(partner)==partnerEntity && !partnerEntity.isRemoved()
                    && world.getBlockState(partner).equals(partnerState));
    }

    boolean reachable(BoryaEntity who,ServerWorld world) {
        return valid(who,world) && FarmApproach.reachable(who,world,Vec3d.ofCenter(pos),pos);
    }

    void visualize(BoryaEntity who,ServerWorld world) {
        try {
            if (!reachable(who,world)) return;
            net.donila.friend.net.SophisticatedLidVisual.pulse(world,expected,true);
            net.donila.friend.net.SophisticatedLidVisual.pulse(world,partnerEntity,false);
        } catch (RuntimeException | LinkageError failure) { warn(failure); }
    }

    private Storage<ItemVariant> storage(BoryaEntity who,ServerWorld world) {
        if (!reachable(who,world)) return null;
        var hit=world.raycast(new RaycastContext(who.getEyePos(),Vec3d.ofCenter(pos),
                RaycastContext.ShapeType.OUTLINE,RaycastContext.FluidHandling.NONE,who));
        if(hit.getType()!=HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos))return null;
        return ItemStorage.SIDED.find(world,pos,hit.getSide());
    }

    private static void warn(Throwable failure) {
        if (!loggedFailure) { loggedFailure=true; McFriend.LOGGER.warn("Sophisticated stock transfer refused",failure); }
    }

    /** Advisory snapshot only. Never hand a mutable mod inventory to legacy callers. */
    net.minecraft.inventory.Inventory snapshot(BoryaEntity who,ServerWorld world) {
        try {
            var storage=storage(who,world);
            if(storage==null)return null;
            var stacks=new ArrayList<ItemStack>();
            for(var view:storage) {
                if(stacks.size()>=512)break;
                if(view.isResourceBlank() || view.getAmount()<=0)stacks.add(ItemStack.EMPTY);
                else {
                    ItemStack stack=view.getResource().toStack();
                    stacks.add(stack.copyWithCount((int)Math.min(stack.getMaxCount(),view.getAmount())));
                }
            }
            var result=new net.minecraft.inventory.SimpleInventory(stacks.size());
            for(int i=0;i<stacks.size();i++)result.setStack(i,stacks.get(i));
            return result;
        } catch(RuntimeException | LinkageError failure){warn(failure);return null;}
    }

    long take(BoryaEntity who,ServerWorld world,Predicate<ItemStack> wanted,int limit) {
        try {
            long moved=transfer(storage(who,world),InventoryStorage.of(who.bag(),null),wanted,limit,()->reachable(who,world));
            if (moved>0) visualize(who,world);
            return moved;
        } catch(RuntimeException | LinkageError failure){warn(failure);return 0;}
    }

    /** One exact bag slot; never take reserved gear/food from another matching slot. */
    long deposit(BoryaEntity who,ServerWorld world,int slot,int limit) {
        if(slot<0||slot>=who.bag().size()||limit<=0)return 0;
        try {
            var dest=storage(who,world);
            var from=InventoryStorage.of(who.bag(),null).getSlot(slot);
            long moved=transfer(from,dest,st->true,limit,()->reachable(who,world));
            if (moved>0) visualize(who,world);
            return moved;
        } catch(RuntimeException | LinkageError failure){warn(failure);return 0;}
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
            if (moved > 0) { who.swingHand(Hand.MAIN_HAND); visualize(who,world); }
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
        partner=null;partnerEntity=null;partnerState=null;
    }
}
