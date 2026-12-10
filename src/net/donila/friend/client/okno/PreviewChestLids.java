package net.donila.friend.client.okno;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

/** Detached chest models retain their animation across terrain mesh rebuilds. */
final class PreviewChestLids {
    private static final Map<BlockPos, ChestBlockEntity> MODELS = new HashMap<>();
    private static Set<Long> open = Set.of();

    private PreviewChestLids() {}

    static void accept(List<Long> positions) {
        open = new HashSet<>(positions);
        for (var model : MODELS.values()) setLid(model);
    }

    static ChestBlockEntity model(ChestBlockEntity created, BlockState state) {
        BlockPos pos = created.getPos();
        ChestBlockEntity old = MODELS.get(pos);
        if (old != null && old.getType() == created.getType() && old.getCachedState().equals(state)) return old;
        if (MODELS.size() < 1024 || old != null) MODELS.put(pos.toImmutable(),created);
        setLid(created);
        return created;
    }

    private static void setLid(ChestBlockEntity model) {
        model.onSyncedBlockEvent(1,open.contains(model.getPos().asLong()) ? 1 : 0);
    }

    static void tick(ClientWorld world) {
        if (world == null) { clear(); return; }
        MODELS.entrySet().removeIf(entry -> !МирКопия.ОН.есть(entry.getKey())
                || !МирКопия.ОН.getBlockState(entry.getKey()).equals(entry.getValue().getCachedState()));
        for (var model : MODELS.values()) {
            ChestBlockEntity.clientTick(world,model.getPos(),model.getCachedState(),model);
        }
    }

    static void clear() { MODELS.clear(); open = Set.of(); }
}
