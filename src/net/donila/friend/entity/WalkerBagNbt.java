package net.donila.friend.entity;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;

/** Persistent inventory codec. Keeps the original bag and slot keys. */
final class WalkerBagNbt {
    private WalkerBagNbt() {}
    static void write(Inventory bag, RegistryWrapper.WrapperLookup registries, NbtCompound tag) {
        NbtList list = new NbtList();
        for (int slot = 0; slot < bag.size(); ++slot) {
            ItemStack stack = bag.getStack(slot);
            if (stack.isEmpty()) continue;
            NbtCompound one = new NbtCompound();
            one.putByte("Место", (byte)slot);
            list.add(stack.encode(registries, (NbtElement)one));
        }
        tag.put("Мешок", (NbtElement)list);
    }

    static void read(Inventory bag, RegistryWrapper.WrapperLookup registries, NbtCompound tag) {
        bag.clear();
        NbtList list = tag.getList("Мешок", 10);
        for (int i = 0; i < list.size(); ++i) {
            NbtCompound one = list.getCompound(i);
            if (!one.contains("Место", NbtElement.BYTE_TYPE)) continue;
            int slot = one.getByte("Место") & 0xFF;
            if (slot >= bag.size() || !bag.getStack(slot).isEmpty()) continue;
            ItemStack.fromNbt(registries, (NbtElement)one).ifPresent(stack -> bag.setStack(slot, stack));
        }
    }

}
