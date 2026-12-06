package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Per-companion, transient perception of underground threats and retreat failures. */
public final class MineThreatMemory {
    private static final int LIMIT = 64;
    private World world;
    private final Map<UUID, Reach> air = new LinkedHashMap<>();
    private final Map<UUID, Reach> walk = new LinkedHashMap<>();
    private List<ХодЗлого> passages = List.of();
    Retreat retreat;

    private record Reach(int age, BlockPos from, BlockPos target, boolean reachable) {}

    static final class Retreat {
        final BlockPos start;
        int failures;
        int retryAt;

        Retreat(BlockPos start, int failures) {
            this.start = start.toImmutable();
            this.failures = failures;
        }
    }

    public void bind(World current) {
        if (world == current) return;
        clear();
        world = current;
    }

    public void clear() {
        air.clear();
        walk.clear();
        passages = List.of();
        retreat = null;
        world = null;
    }

    void invalidateReachability() {
        air.clear();
        walk.clear();
    }

    Boolean cached(boolean walking, UUID mob, BlockPos from, BlockPos target, int age) {
        Map<UUID, Reach> cache = walking ? walk : air;
        Reach result = cache.get(mob);
        int ttl = walking ? 20 : 10;
        if (result == null) return null;
        if (age < result.age || age - result.age >= ttl
                || !from.equals(result.from) || !target.equals(result.target)) {
            cache.remove(mob);
            return null;
        }
        return result.reachable;
    }

    void remember(boolean walking, UUID mob, BlockPos from, BlockPos target, int age, boolean reachable) {
        Map<UUID, Reach> cache = walking ? walk : air;
        if (!cache.containsKey(mob) && cache.size() >= LIMIT) cache.remove(cache.keySet().iterator().next());
        cache.put(mob, new Reach(age, from.toImmutable(), target.toImmutable(), reachable));
    }

    List<ХодЗлого> passages() { return passages; }

    void passages(List<ХодЗлого> value) {
        passages = List.copyOf(value);
    }
}
