/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.FriendEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEntities {
    public static final EntityType<FriendEntity> FRIEND = Registry.register(Registries.ENTITY_TYPE, (Identifier)McFriend.id("friend"), EntityType.Builder.<FriendEntity>create(FriendEntity::new, (SpawnGroup)SpawnGroup.CREATURE).dimensions(0.6f, 1.8f).build("friend"));
    public static final EntityType<WalkerEntity> WALKER = Registry.register(Registries.ENTITY_TYPE, (Identifier)McFriend.id("walker"), EntityType.Builder.<WalkerEntity>create(WalkerEntity::new, (SpawnGroup)SpawnGroup.CREATURE).dimensions(0.6f, 1.8f).build("walker"));
    public static final EntityType<BoryaEntity> BORYA = Registry.register(Registries.ENTITY_TYPE, (Identifier)McFriend.id("borya"), EntityType.Builder.<BoryaEntity>create(BoryaEntity::new, (SpawnGroup)SpawnGroup.CREATURE).dimensions(0.6f, 1.8f).maxTrackingRange(10).build("borya"));

    public static void register() {
        Атрибуты.зарегистрировать(FRIEND, () -> (DefaultAttributeContainer.Builder)FriendEntity.createAttributes());
        Атрибуты.зарегистрировать(WALKER, () -> (DefaultAttributeContainer.Builder)WalkerEntity.createAttributes());
        Атрибуты.зарегистрировать(BORYA, () -> (DefaultAttributeContainer.Builder)WalkerEntity.createAttributes());
    }
}

