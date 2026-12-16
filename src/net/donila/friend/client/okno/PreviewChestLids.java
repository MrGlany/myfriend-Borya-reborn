package net.donila.friend.client.okno;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.donila.friend.net.SophisticatedLidVisual;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;

/** Detached chest models retain their animation across terrain mesh rebuilds. */
final class PreviewChestLids {
    private static final Map<BlockPos, BlockEntity> MODELS = new HashMap<>();
    private static Set<Long> open = Set.of();

    private PreviewChestLids() {}

    static void accept(List<Long> positions) {
        open = new HashSet<>(positions);
        for (var model : MODELS.values()) setLid(model);
    }

    static BlockEntity model(BlockEntity created, BlockState state) {
        BlockPos pos = created.getPos();
        BlockEntity old = MODELS.get(pos);
        if (old != null && old.getType() == created.getType() && old.getCachedState().equals(state)) return old;
        if (MODELS.size() < 1024 || old != null) MODELS.put(pos.toImmutable(),created);
        setLid(created);
        return created;
    }

    private static void setLid(BlockEntity model) {
        boolean opened=open.contains(model.getPos().asLong());
        if (model instanceof ChestBlockEntity chest) chest.onSyncedBlockEvent(1,opened ? 1 : 0);
        else {
            var lid=SophisticatedLidVisual.animator(model);
            if (lid!=null) lid.setOpen(opened);
        }
    }

    static void tick(ClientWorld world) {
        if (world == null) { clear(); return; }
        MODELS.entrySet().removeIf(entry -> !МирКопия.ОН.есть(entry.getKey())
                || !МирКопия.ОН.getBlockState(entry.getKey()).equals(entry.getValue().getCachedState()));
        for (var model : MODELS.values()) {
            if (model instanceof ChestBlockEntity chest)
                ChestBlockEntity.clientTick(world,chest.getPos(),chest.getCachedState(),chest);
            else {
                var lid=SophisticatedLidVisual.animator(model);
                if (lid!=null) lid.step();
            }
        }
    }

    static void clear() { MODELS.clear(); open = Set.of(); }
}
