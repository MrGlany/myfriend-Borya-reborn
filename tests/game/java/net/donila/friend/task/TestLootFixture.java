package net.donila.friend.task;

import net.fabricmc.api.ModInitializer;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

/** Test-only external namespace with a non-vanilla loot table. Not shipped. */
public final class TestLootFixture implements ModInitializer {
    static Block ORE;

    @Override public void onInitialize() {
        ORE = Registry.register(Registries.BLOCK, Identifier.of("mcfriend_gametest", "fixture_ore"),
                new Block(AbstractBlock.Settings.create().strength(0.5f)));
    }
}
