package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.donila.friend.wood.Request;
import net.donila.friend.wood.Trees;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Per-companion, per-request snapshot of candidates, never a permission to cut. */
final class TreeWorkBatch {
    private final List<Trees.Дерево> remaining = new ArrayList<>();
    private ServerWorld world;
    private Request request;
    private UUID owner;
    private BlockPos origin;
    private boolean distant;
    private boolean self;
    private int radius;
    private boolean local;

    void remember(ServerWorld world, Request request, int radius, boolean local,
                  List<Trees.Дерево> found, Trees.Дерево selected) {
        clear();
        this.world = world;
        this.request = request;
        this.owner = request.чей;
        this.origin = request.откуда.toImmutable();
        this.distant = request.далеко;
        this.self = request.себе;
        this.radius = radius;
        this.local = local;
        for (var tree : found) if (!tree.equals(selected)) remaining.add(tree);
    }

    boolean matches(ServerWorld world, Request request, int radius) {
        return !remaining.isEmpty() && this.world == world && this.request == request
                && java.util.Objects.equals(owner, request.чей) && origin.equals(request.откуда)
                && distant == request.далеко && self == request.себе && this.radius == radius
                && !request.помощь;
    }

    boolean local() { return local; }
    int size() { return remaining.size(); }

    Trees.Дерево take(Function<List<Trees.Дерево>, Trees.Дерево> choose) {
        var selected = choose.apply(remaining);
        if (selected == null) {
            clear();
            return null;
        }
        remaining.remove(selected);
        return selected;
    }

    /** Re-check exactly one candidate before use. A changed tree is not trusted;
     * a subsequent bounded scan can discover it again under its new shape. */
    static Trees.Дерево revalidate(ServerWorld world, Trees.Дерево old) {
        if (old == null || !world.isChunkLoaded(old.низ().getX() >> 4, old.низ().getZ() >> 4)
                || !world.getBlockState(old.низ()).isOf(old.порода())) return null;
        var fresh = Trees.разглядеть(world, old.низ(), null);
        return old.equals(fresh) ? fresh : null;
    }

    void clear() {
        remaining.clear();
        world = null;
        request = null;
        owner = null;
        origin = null;
        local = false;
    }
}
