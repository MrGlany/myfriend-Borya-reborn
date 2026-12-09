/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;

public final class Чары {
    private Чары() {
    }

    public static int уровень(ItemStack вещь, RegistryKey<Enchantment> чары) {
        for (Object2IntMap.Entry<RegistryEntry<Enchantment>> ч : вещь.getEnchantments().getEnchantmentEntries()) {
            if (!ч.getKey().matchesKey(чары)) continue;
            return ч.getIntValue();
        }
        return 0;
    }

    public static double эффективность(ItemStack вещь) {
        int у = Чары.уровень(вещь, (RegistryKey<Enchantment>)Enchantments.EFFICIENCY);
        return у > 0 ? (double)(у * у) + 1.0 : 0.0;
    }
}

