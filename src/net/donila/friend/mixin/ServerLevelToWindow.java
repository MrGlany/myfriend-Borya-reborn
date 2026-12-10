/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.mixin;

import net.donila.friend.okno.ЧастицыОкну;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={ServerWorld.class})
public abstract class ServerLevelToWindow {
    @Inject(method={"spawnParticles(Lnet/minecraft/particle/ParticleEffect;DDDIDDDD)I"}, at={@At(value="HEAD")})
    private void mcfriend$частицыОкну(ParticleEffect что, double x, double y, double z, int сколько, double dx, double dy, double dz, double скорость, CallbackInfoReturnable<Integer> ответ) {
        ЧастицыОкну.частицы((ServerWorld)(Object)this, что, x, y, z, сколько, dx, dy, dz, скорость);
    }

    @Inject(method="sendEntityStatus", at=@At("HEAD"))
    private void mcfriend$animalHearts(net.minecraft.entity.Entity entity, byte status, CallbackInfo ci) {
        if (status != 18 || !(entity instanceof net.minecraft.entity.passive.AnimalEntity)) return;
        ЧастицыОкну.частицы((ServerWorld)(Object)this, net.minecraft.particle.ParticleTypes.HEART,
                entity.getX(), entity.getBodyY(0.7), entity.getZ(), 7, 0.4, 0.3, 0.4, 0.02);
    }

    @Inject(method={"syncWorldEvent"}, at={@At(value="HEAD")})
    private void mcfriend$событиеОкну(@Nullable PlayerEntity кто, int вид, BlockPos где, int данные, CallbackInfo ответ) {
        ЧастицыОкну.событие((ServerWorld)(Object)this, вид, где, данные);
    }
}

