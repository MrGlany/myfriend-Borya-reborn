package net.donila.friend.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerEntityManager;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read-only access to the actual entity storage load state, not terrain. */
@Mixin(ServerWorld.class)
public interface ServerEntityManagerAccess {
    @Accessor("entityManager")
    ServerEntityManager<Entity> mcfriend$entityManager();
}
