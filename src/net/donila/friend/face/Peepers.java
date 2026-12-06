/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.face;

import net.donila.friend.McFriend;
import net.donila.friend.entity.Атрибуты;
import net.donila.friend.face.EyeWand;
import net.donila.friend.face.FacePanel;
import net.donila.friend.face.Peeper;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class Peepers {
    public static final EntityType<Peeper> PEEPER = (EntityType)Registry.register((Registry)Registries.ENTITY_TYPE, (Identifier)McFriend.id("lupoglazych"), EntityType.Builder.create(Peeper::new, (SpawnGroup)SpawnGroup.CREATURE).dimensions(0.6f, 1.8f).build("lupoglazych"));
    public static final Item GAZE = (Item)Registry.register((Registry)Registries.ITEM, (Identifier)McFriend.id("gaze"), (new EyeWand(new Item.Settings().maxCount(1))));
    private static final RegistryKey<ItemGroup> TOOLS = RegistryKey.of((RegistryKey)RegistryKeys.ITEM_GROUP, (Identifier)Identifier.ofVanilla((String)"tools_and_utilities"));

    private Peepers() {
    }

    public static void register() {
        Атрибуты.зарегистрировать(PEEPER, () -> (DefaultAttributeContainer.Builder)Peeper.createAttributes());
        ItemGroupEvents.modifyEntriesEvent(TOOLS).register(entries -> entries.add((ItemConvertible)GAZE));
    }
}

