/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.perception;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.EntityPositionSource;
import net.minecraft.world.event.GameEvent;
import net.minecraft.world.event.PositionSource;
import net.minecraft.world.event.listener.GameEventListener;

public final class Ears
implements GameEventListener {
    public static final int СЛЫШНО = 16;
    private static final int ПОМНИТ = 100;
    private static final int НЕ_БОЛЬШЕ = 32;
    private final PositionSource где;
    private final ArrayDeque<Звук> звуки = new ArrayDeque<>();
    private static final List<RegistryEntry.Reference<GameEvent>> СЛУШАЕМ = List.of(GameEvent.EXPLODE, GameEvent.PRIME_FUSE, GameEvent.BLOCK_DESTROY, GameEvent.BLOCK_PLACE, GameEvent.CONTAINER_OPEN, GameEvent.BLOCK_OPEN, GameEvent.EAT);
    public static final int МОЛНИЮ_СЛЫШНО = 48;
    public static final int ВЗРЫВ_СЛЫШНО = 25;
    private final List<Entity> вотВот = new ArrayList<Entity>();
    private final LinkedHashSet<Integer> молнии = new LinkedHashSet<>();

    public Ears(Entity who) {
        this.где = new EntityPositionSource(who, 1.0f);
    }

    public PositionSource getPositionSource() {
        return this.где;
    }

    public int getRange() {
        return 16;
    }

    private static boolean слушаем(RegistryEntry<GameEvent> что) {
        for (RegistryEntry.Reference<GameEvent> какой : СЛУШАЕМ) {
            if (!что.matchesKey(какой.registryKey())) continue;
            return true;
        }
        return false;
    }

    public void взрывы(Entity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        long сейчас = мир.getTime();
        for (Entity был : this.вотВот) {
            Vec3d где = был.getPos();
            if (был.getRemovalReason() != Entity.RemovalReason.DISCARDED || this.есть(сейчас, з -> з.это((RegistryEntry.Reference<GameEvent>)GameEvent.EXPLODE) && сейчас - з.когда() <= 2L && з.где().distanceTo(где) < 4.0)) continue;
            this.запомнить(new Звук((RegistryEntry<GameEvent>)GameEvent.EXPLODE, где, был, сейчас));
        }
        this.вотВот.clear();
        this.вотВот.addAll(мир.getOtherEntities(who, who.getBoundingBox().expand(25.0), кто -> кто.distanceTo(who) <= 25.0f && Ears.рванёт(кто)));
    }

    private static boolean рванёт(Entity кто) {
        TntMinecartEntity вагонетка;
        if (!кто.isAlive()) {
            return false;
        }
        if (кто instanceof TntEntity) {
            TntEntity динамит = (TntEntity)кто;
            return динамит.getFuse() <= 2;
        }
        if (кто instanceof CreeperEntity) {
            CreeperEntity крипер = (CreeperEntity)кто;
            return крипер.getClientFuseTime(1.0f) >= 1.0f;
        }
        return кто instanceof TntMinecartEntity && (вагонетка = (TntMinecartEntity)кто).isPrimed() && вагонетка.getFuseTicks() <= 2;
    }

    public void небо(Entity who) {
        World world = who.getWorld();
        if (!(world instanceof ServerWorld)) {
            return;
        }
        ServerWorld мир = (ServerWorld)world;
        List<LightningEntity> удары = мир.getEntitiesByClass(LightningEntity.class, who.getBoundingBox().expand(48.0), удар -> удар.isAlive() && удар.distanceTo(who) <= 48.0f);
        for (LightningEntity удар2 : удары) {
            if (!this.молнии.add(удар2.getId())) continue;
            while (this.молнии.size() > 16) {
                Iterator<Integer> и = this.молнии.iterator();
                и.next();
                и.remove();
            }
            this.запомнить(new Звук((RegistryEntry<GameEvent>)GameEvent.LIGHTNING_STRIKE, удар2.getPos(), (Entity)удар2, мир.getTime()));
        }
    }

    public boolean listen(ServerWorld world, RegistryEntry<GameEvent> event, GameEvent.Emitter emitter, Vec3d emitterPos) {
        if (!Ears.слушаем(event)) {
            return false;
        }
        this.запомнить(new Звук(event, emitterPos, emitter.sourceEntity(), world.getTime()));
        return true;
    }

    private void запомнить(Звук з) {
        this.забыть(з.когда());
        this.звуки.addLast(з);
        while (this.звуки.size() > 32) {
            this.звуки.removeFirst();
        }
    }

    public boolean есть(long сейчас, Predicate<Звук> какой) {
        this.забыть(сейчас);
        for (Звук з : this.звуки) {
            if (!какой.test(з)) continue;
            return true;
        }
        return false;
    }

    public Звук найти(long сейчас, Predicate<Звук> какой) {
        this.забыть(сейчас);
        for (Звук з : this.звуки) {
            if (!какой.test(з)) continue;
            return з;
        }
        return null;
    }

    public Звук взять(long сейчас, Predicate<Звук> какой) {
        this.забыть(сейчас);
        Iterator<Звук> и = this.звуки.iterator();
        while (и.hasNext()) {
            Звук з = и.next();
            if (!какой.test(з)) continue;
            и.remove();
            return з;
        }
        return null;
    }

    private void забыть(long сейчас) {
        while (!this.звуки.isEmpty() && сейчас - this.звуки.peekFirst().когда() > 100L) {
            this.звуки.removeFirst();
        }
    }

    public static String словами(RegistryEntry<GameEvent> что) {
        return что.getKey().map(RegistryKey::getValue).map(Object::toString).orElse("?");
    }

    public record Звук(RegistryEntry<GameEvent> что, Vec3d где, Entity кто, long когда) {
        public boolean это(RegistryEntry.Reference<GameEvent> какой) {
            return this.что.matchesKey(какой.registryKey());
        }
    }
}

