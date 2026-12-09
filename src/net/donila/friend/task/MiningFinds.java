package net.donila.friend.task;

import java.util.List;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.EnchantedBookItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.random.Random;

/** Mining reward books use the actual registry enchantment and stored component. */
final class MiningFinds {
    private static final List<RegistryKey<Enchantment>> USEFUL = List.of(
            Enchantments.EFFICIENCY, Enchantments.UNBREAKING, Enchantments.FORTUNE,
            Enchantments.SHARPNESS, Enchantments.PROTECTION, Enchantments.POWER,
            Enchantments.FEATHER_FALLING, Enchantments.MENDING);

    private MiningFinds() {}

    /** Same exact-stack custody as mined loot, but finds are not ore quota. */
    static boolean collect(net.donila.friend.entity.BoryaEntity who, ServerWorld world,
                           net.minecraft.util.math.BlockPos pos, ItemStack stack) {
        if (who.getWorld() != world || stack.isEmpty()) return false;
        PendingReturns pending = who.снаряжение().returns();
        var entry = pending.acceptMiningFind(stack, who.age);
        if (entry != null) {
            pending.stowReserved(who, entry);
            return true;
        }
        // Only when the bounded persistent queue is exhausted: insert what fits,
        // then keep the exact remainder through the durable world drop path.
        ItemStack remainder = who.stow(stack.copy());
        if (!remainder.isEmpty() && !net.donila.friend.drop.DeathReturns.spawn(world,pos,remainder,null))
            net.donila.friend.drop.DeathReturns.of(world).retain(pos,remainder,null);
        return true;
    }

    static ItemStack enchantedBook(ServerWorld world, Random random) {
        var registry = world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
        int start = random.nextInt(USEFUL.size());
        for (int i = 0; i < USEFUL.size(); i++) {
            var entry = registry.getEntry(USEFUL.get((start + i) % USEFUL.size()));
            if (entry.isEmpty()) continue;
            int maximum = Math.min(3, entry.get().value().getMaxLevel());
            if (maximum < 1) continue;
            return EnchantedBookItem.forEnchantment(new EnchantmentLevelEntry(entry.get(), 1 + random.nextInt(maximum)));
        }
        // A custom datapack may remove all candidates. Do not generate a blank book.
        return new ItemStack(Items.GOLDEN_APPLE);
    }
}
