/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Optional;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class Threat {
    private static final double ТАРАН = 2.0;

    private Threat() {
    }

    public static boolean угроза(Entity кто) {
        Optional куда;
        Angerable нейтральный;
        MobEntity моб;
        if (!(кто instanceof MobEntity) || !(моб = (MobEntity)кто).isAlive()) {
            return false;
        }
        if (Threat.наНас((Entity)Threat.цель(моб))) {
            return true;
        }
        if (моб instanceof Angerable && (нейтральный = (Angerable)моб).hasAngerTime()) {
            ServerWorld мир;
            World world;
            if (нейтральный.isUniversallyAngry(моб.getWorld())) {
                return true;
            }
            UUID на = нейтральный.getAngryAt();
            if (на != null && (world = моб.getWorld()) instanceof ServerWorld && Threat.наНас((мир = (ServerWorld)world).getEntity(на))) {
                return true;
            }
        }
        return (куда = Threat.память(моб.getBrain(), MemoryModuleType.RAM_TARGET)).isPresent() && !моб.getWorld().getOtherEntities((Entity)моб, new Box((Vec3d)куда.get(), (Vec3d)куда.get()).expand(2.0), Threat::наНас).isEmpty();
    }

    /** A companion's "you" is its actual owner, not another nearby player. */
    public static PlayerEntity companionPlayer(BoryaEntity who, double range) {
        PlayerEntity player = who.хозяин() == null ? who.свойРядом(range)
                : who.getWorld().getPlayerByUuid(who.хозяин());
        return validCompanionRecipient(who, player, range) ? player : null;
    }

    /** Validate the original recipient without silently switching to another nearby player. */
    public static boolean validCompanionRecipient(BoryaEntity who, PlayerEntity player, double range) {
        return present(who, player) && !player.isSpectator() && who.мой(player)
                && (range < 0 || player.squaredDistanceTo(who) <= range * range);
    }

    static boolean present(BoryaEntity who, Entity entity) {
        return entity != null && entity.isAlive() && !entity.isRemoved()
                && entity.getWorld() == who.getWorld();
    }

    public static boolean занят(MobEntity кто) {
        return Threat.цель(кто) != null || Threat.память(кто.getBrain(), MemoryModuleType.RAM_TARGET).isPresent();
    }

    public static LivingEntity наКого(MobEntity кто) {
        return Threat.цель(кто);
    }

    private static LivingEntity цель(MobEntity кто) {
        LivingEntity цель = кто.getTarget();
        if (validTarget(кто, цель)) return цель;
        return Threat.память(кто.getBrain(), MemoryModuleType.ATTACK_TARGET)
                .filter(target -> validTarget(кто, target)).orElse(null);
    }

    private static boolean validTarget(MobEntity mob, LivingEntity target) {
        return target != null && target.isAlive() && !target.isRemoved()
                && target.getWorld() == mob.getWorld() && !target.isSpectator();
    }

    private static <U> Optional<U> память(Brain<?> мозг, MemoryModuleType<U> какая) {
        return мозг.hasMemoryModule(какая) ? мозг.getOptionalRegisteredMemory(какая) : Optional.empty();
    }

    private static boolean наНас(Entity кто) {
        return кто != null && кто.isAlive() && !кто.isRemoved() && !кто.isSpectator()
                && (кто instanceof PlayerEntity || кто instanceof BoryaEntity);
    }
}

