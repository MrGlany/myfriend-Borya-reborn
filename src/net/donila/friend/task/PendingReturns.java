package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.drop.Toss;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

/** Real items held for return, not a debt against future contents of the bag. */
final class PendingReturns {
    private static final String NBT_FIELD = "PendingReturnsV1";
    private static final int LIMIT = 128;
    private static final int RETRY_TICKS = 20;
    private final List<Entry> entries = new ArrayList<>();

    static final class Entry {
        private final ItemStack stack;
        private final UUID recipient;
        private int readyAt;
        private boolean directOrder;
        private boolean ownOre;
        private boolean gardenLoot;
        private boolean miningFind;
        private Entry(ItemStack stack, UUID recipient, int readyAt) {
            this.stack = stack.copy();
            this.recipient = recipient;
            this.readyAt = readyAt;
        }
        ItemStack stack() { return stack.copy(); }
        UUID recipient() { return recipient; }
    }

    boolean hasOrderFor(UUID recipient) {
        return recipient != null && entries.stream().anyMatch(e -> e.directOrder && recipient.equals(e.recipient));
    }

    boolean hasRoom() { return hasRoom(1); }
    boolean hasRoom(int count) { return count >= 0 && count <= LIMIT - entries.size(); }
    boolean contains(Entry entry) { return entry != null && entries.contains(entry); }

    /** Caller transfers ownership only when this returns a non-null entry. */
    Entry accept(ItemStack stack, UUID recipient, int readyAt) {
        if (!hasRoom() || stack.isEmpty()) return null;
        Entry entry = new Entry(stack, recipient, readyAt);
        entries.add(entry);
        return entry;
    }

    Entry acceptOrderLoot(ItemStack stack, UUID recipient, int readyAt) {
        Entry entry = accept(stack, recipient, readyAt);
        if (entry != null) entry.directOrder = recipient != null;
        return entry;
    }

    Entry acceptOreLoot(ItemStack stack, int readyAt) {
        Entry entry = accept(stack, null, readyAt);
        if (entry != null) entry.ownOre = true;
        return entry;
    }

    Entry acceptGardenLoot(ItemStack stack, int readyAt) {
        Entry entry = accept(stack, null, readyAt);
        if (entry != null) entry.gardenLoot = true;
        return entry;
    }

    Entry acceptMiningFind(ItemStack stack, int readyAt) {
        Entry entry = accept(stack, null, readyAt);
        if (entry != null) entry.miningFind = true;
        return entry;
    }

    /** Keep any produced remainder as an actual persisted stack until delivery succeeds.
     * Producers check capacity before consuming ingredients on the server thread.
     */
    boolean storeProduced(BoryaEntity who, ItemStack output) {
        Entry entry = accept(output, null, who.age);
        if (entry == null) return false;
        stowReserved(who, entry);
        return true;
    }

    void discard(Entry entry) { entries.remove(entry); }

    void stowReserved(BoryaEntity who, Entry entry) {
        if (!contains(entry) || entry.recipient != null) return;
        ItemStack remainder = who.stow(entry.stack.copy());
        int inserted = entry.stack.getCount() - remainder.getCount();
        if (entry.ownOre && inserted > 0) who.кирка().добыл(entry.stack.getItem(), inserted);
        if (remainder.isEmpty()) entries.remove(entry);
        else entry.stack.setCount(remainder.getCount());
    }

    Entry reserve(BoryaEntity who, ItemStack wanted, UUID recipient, boolean mainHand, int delay) {
        if (!hasRoom() || wanted.isEmpty()) return null;
        ItemStack exact = wanted.copy();
        int count = Math.min(exact.getCount(), exact.getMaxCount());
        ItemStack reserved = Toss.take(who.bag(), exact, count);
        int missing = count - reserved.getCount();
        ItemStack held = who.getMainHandStack();
        if (mainHand && missing > 0 && ItemStack.areItemsAndComponentsEqual(held, exact)) {
            int amount = Math.min(missing, held.getCount());
            if (reserved.isEmpty()) reserved = held.copyWithCount(amount);
            else reserved.increment(amount);
            held.decrement(amount);
            who.setStackInHand(Hand.MAIN_HAND, held.isEmpty() ? ItemStack.EMPTY : held);
        }
        return accept(reserved, recipient, who.age + delay);
    }

    void release(BoryaEntity who, Entry entry) {
        if (!contains(entry)) return;
        entry.readyAt = who.age;
        send(who, entry, false);
    }

    void tick(BoryaEntity who) {
        if (who.age % RETRY_TICKS != 0 || !who.isAlive() || who.погиб()) return;
        int sent = 0;
        for (Entry entry : List.copyOf(entries)) {
            if (who.age - entry.readyAt < 0) continue;
            if (send(who, entry, false) && ++sent >= 4) break;
        }
    }

    private boolean send(BoryaEntity who, Entry entry, boolean force) {
        if (!(who.getWorld() instanceof ServerWorld world)) return false;
        PlayerEntity player = entry.recipient == null ? null : world.getPlayerByUuid(entry.recipient);
        boolean nearby = player != null && player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && player.getWorld() == world && player.squaredDistanceTo(who) <= 64;
        if (!force && entry.recipient != null && !nearby) return false;
        if ((entry.ownOre || entry.gardenLoot || entry.miningFind) && !force) {
            stowReserved(who, entry);
            return !contains(entry);
        }
        if (entry.directOrder && nearby) {
            if (deposit(entry, offered -> {
                player.getInventory().insertStack(offered);
                return offered;
            })) return true;
            if (!force) return false;
        }
        return deliver(entry, e -> Toss.returnTo(who, e.stack, nearby ? player.getPos() : who.getPos(), e.recipient) != null);
    }

    /** Partial deposit consumes only the exact accepted count; a full target keeps the debt as real items. */
    boolean deposit(Entry entry, java.util.function.UnaryOperator<ItemStack> insert) {
        if (!contains(entry)) return false;
        ItemStack before = entry.stack.copy();
        ItemStack left = insert.apply(before.copy());
        if (left == null || (!left.isEmpty() && (!ItemStack.areItemsAndComponentsEqual(left, before)
                || left.getCount() > before.getCount()))) return false;
        if (left.isEmpty()) {
            entries.remove(entry);
            return true;
        }
        entry.stack.setCount(left.getCount());
        return false;
    }

    boolean deliver(Entry entry, Predicate<Entry> sender) {
        if (!contains(entry) || !sender.test(entry)) return false;
        entries.remove(entry);
        return true;
    }

    void dropOnDeath(BoryaEntity who) {
        for (Entry entry : List.copyOf(entries)) {
            if (send(who, entry, true)) continue;
            if (who.getWorld() instanceof ServerWorld world) {
                net.donila.friend.drop.DeathReturns.of(world).retain(who.getBlockPos(), entry.stack, entry.recipient);
                entries.remove(entry);
            }
        }
    }

    void save(NbtCompound root, RegistryWrapper.WrapperLookup registries) {
        NbtList list = new NbtList();
        for (Entry entry : entries) {
            NbtCompound tag = new NbtCompound();
            tag.put("stack", entry.stack.encode(registries));
            if (entry.recipient != null) tag.putUuid("recipient", entry.recipient);
            if (entry.directOrder) tag.putBoolean("directOrder", true);
            if (entry.ownOre) tag.putBoolean("ownOre", true);
            if (entry.gardenLoot) tag.putBoolean("gardenLoot", true);
            if (entry.miningFind) tag.putBoolean("miningFind", true);
            list.add(tag);
        }
        root.put(NBT_FIELD, list);
    }

    void load(NbtCompound root, RegistryWrapper.WrapperLookup registries, int age) {
        entries.clear();
        NbtList list = root.getList(NBT_FIELD, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < Math.min(list.size(), LIMIT); i++) {
            NbtCompound tag = list.getCompound(i);
            if (!tag.contains("stack", NbtElement.COMPOUND_TYPE)) continue;
            UUID recipient = tag.containsUuid("recipient") ? tag.getUuid("recipient") : null;
            ItemStack.fromNbt(registries, tag.getCompound("stack")).ifPresent(stack -> {
                if (tag.getBoolean("ownOre") && recipient == null) acceptOreLoot(stack, age);
                else if (tag.getBoolean("gardenLoot") && recipient == null) acceptGardenLoot(stack, age);
                else if (tag.getBoolean("miningFind") && recipient == null) acceptMiningFind(stack, age);
                else if (tag.getBoolean("directOrder")) acceptOrderLoot(stack, recipient, age);
                else accept(stack, recipient, age);
            });
        }
    }

    List<Entry> snapshot() { return List.copyOf(entries); }
}
