package net.donila.friend.drop;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

/** Durable retry queue for items whose final-death spawn was rejected.
 * Only actual stacks enter the queue; unload/reload never grants another copy. */
public final class DeathReturns extends PersistentState {
    private static final Type<DeathReturns> TYPE = new Type<>(DeathReturns::new, DeathReturns::load, null);
    private record Entry(BlockPos pos, ItemStack stack, UUID recipient, String miningTag) {}
    private final List<Entry> entries = new ArrayList<>();
    private int cursor;

    public static DeathReturns of(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE, "mcfriend_death_returns");
    }

    public void retain(BlockPos pos, ItemStack stack, UUID recipient) {
        if (stack.isEmpty()) return;
        retain(pos, stack, recipient, null);
    }

    private void retain(BlockPos pos, ItemStack stack, UUID recipient, String miningTag) {
        if (stack.isEmpty()) return;
        entries.add(new Entry(pos.toImmutable(), stack.copy(), recipient, miningTag));
        markDirty();
    }

    public int size() { return entries.size(); }

    public static boolean spawn(ServerWorld world, BlockPos pos, ItemStack stack, UUID recipient) {
        return spawn(world, pos, stack, recipient, null);
    }

    public static void mining(ServerWorld world, BlockPos pos, ItemStack stack, UUID companion, boolean ore) {
        String tag = ore ? Drops.MINED_ORE : Drops.MINING_FIND;
        if (!spawn(world, pos, stack, companion, tag)) of(world).retain(pos, stack, companion, tag);
    }

    public static void construction(ServerWorld world,BlockPos pos,ItemStack stack,UUID companion) {
        if(!spawn(world,pos,stack,companion,Drops.CONSTRUCTION_LOOT))
            of(world).retain(pos,stack,companion,Drops.CONSTRUCTION_LOOT);
    }

    private static boolean spawn(ServerWorld world, BlockPos pos, ItemStack stack, UUID recipient, String miningTag) {
        if (stack.isEmpty()) return true;
        if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) return false;
        ItemEntity item = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 0.5,
                pos.getZ() + 0.5, stack.copy());
        if (recipient != null) item.setOwner(recipient);
        if (miningTag != null) item.addCommandTag(miningTag);
        item.setPickupDelay(10);
        return world.spawnEntity(item);
    }

    public static void tick(ServerWorld world) {
        if (world.getTime() % 20 != 0) return;
        of(world).retryEntries(entry -> spawn(world, entry.pos, entry.stack, entry.recipient, entry.miningTag));
    }

    @FunctionalInterface
    public interface Sender { boolean send(BlockPos pos, ItemStack stack, UUID recipient); }

    public void retry(Sender sender) {
        retryEntries(entry -> sender.send(entry.pos, entry.stack.copy(), entry.recipient));
    }

    private void retryEntries(java.util.function.Predicate<Entry> sender) {
        int limit = Math.min(16, entries.size());
        for (int i = 0; i < limit && !entries.isEmpty(); i++) {
            cursor %= entries.size();
            Entry entry = entries.get(cursor);
            if (sender.test(entry)) {
                entries.remove(cursor);
                markDirty();
            } else cursor++;
        }
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtList list = new NbtList();
        for (Entry entry : entries) {
            NbtCompound data = new NbtCompound();
            data.putLong("pos", entry.pos.asLong());
            data.put("stack", entry.stack.encode(registries));
            if (entry.recipient != null) data.putUuid("recipient", entry.recipient);
            if (entry.miningTag != null) data.putString("miningTag", entry.miningTag);
            list.add(data);
        }
        nbt.put("items", list);
        return nbt;
    }

    public static DeathReturns load(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        DeathReturns result = new DeathReturns();
        NbtList list = nbt.getList("items", 10);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = list.getCompound(i);
            if (!entry.contains("pos", 4) || !entry.contains("stack", 10)) continue;
            ItemStack.fromNbt(registries, entry.getCompound("stack")).ifPresent(stack ->
                    result.retain(BlockPos.fromLong(entry.getLong("pos")), stack,
                            entry.containsUuid("recipient") ? entry.getUuid("recipient") : null,
                            Drops.MINED_ORE.equals(entry.getString("miningTag")) ? Drops.MINED_ORE :
                            Drops.MINING_FIND.equals(entry.getString("miningTag")) ? Drops.MINING_FIND :
                            Drops.CONSTRUCTION_LOOT.equals(entry.getString("miningTag")) ? Drops.CONSTRUCTION_LOOT : null));
        }
        return result;
    }
}
