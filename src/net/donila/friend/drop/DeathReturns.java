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
    private record Entry(BlockPos pos, ItemStack stack, UUID recipient) {}
    private final List<Entry> entries = new ArrayList<>();
    private int cursor;

    public static DeathReturns of(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE, "mcfriend_death_returns");
    }

    public void retain(BlockPos pos, ItemStack stack, UUID recipient) {
        if (stack.isEmpty()) return;
        entries.add(new Entry(pos.toImmutable(), stack.copy(), recipient));
        markDirty();
    }

    public int size() { return entries.size(); }

    public static boolean spawn(ServerWorld world, BlockPos pos, ItemStack stack, UUID recipient) {
        if (stack.isEmpty()) return true;
        if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) return false;
        ItemEntity item = new ItemEntity(world, pos.getX() + 0.5, pos.getY() + 0.5,
                pos.getZ() + 0.5, stack.copy());
        if (recipient != null) item.setOwner(recipient);
        item.setPickupDelay(10);
        return world.spawnEntity(item);
    }

    public static void tick(ServerWorld world) {
        if (world.getTime() % 20 != 0) return;
        of(world).retry((pos, stack, recipient) -> spawn(world, pos, stack, recipient));
    }

    @FunctionalInterface
    public interface Sender { boolean send(BlockPos pos, ItemStack stack, UUID recipient); }

    public void retry(Sender sender) {
        int limit = Math.min(16, entries.size());
        for (int i = 0; i < limit && !entries.isEmpty(); i++) {
            cursor %= entries.size();
            Entry entry = entries.get(cursor);
            if (sender.send(entry.pos, entry.stack.copy(), entry.recipient)) {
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
                            entry.containsUuid("recipient") ? entry.getUuid("recipient") : null));
        }
        return result;
    }
}
