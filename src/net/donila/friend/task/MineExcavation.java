package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.home.Placed;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Actual excavated cells, not the mine's planned walkable geometry.
 * Used only for the existing debug scene reset; never recreates mined ore.
 */
final class MineExcavation {
    private static final int LIMIT = 4096;
    private final Map<Long, UUID> cells = new LinkedHashMap<>();
    private String dimension = "";

    void record(ServerWorld world, BlockPos pos) {
        if (!BehaviorMining.canChange(world, pos) || !world.getBlockState(pos).isAir()
                || !world.getFluidState(pos).isEmpty()) return;
        String key = world.getRegistryKey().getValue().toString();
        if (dimension.isEmpty()) dimension = key;
        if (!dimension.equals(key)) return;
        cells.put(pos.asLong(), Placed.of(world).trackIdentity(pos));
        while (cells.size() > LIMIT) cells.remove(cells.keySet().iterator().next());
    }

    void fillForDebugReset(ServerWorld world) {
        if (!dimension.equals(world.getRegistryKey().getValue().toString())) return;
        Placed placed = Placed.of(world);
        for (var entry : cells.entrySet()) {
            BlockPos pos = BlockPos.fromLong(entry.getKey());
            if (!BehaviorMining.canChange(world, pos) || !placed.matchesIdentity(pos, entry.getValue())
                    || !world.getBlockState(pos).isAir() || !world.getFluidState(pos).isEmpty()
                    || !world.getOtherEntities(null, new net.minecraft.util.math.Box(pos)).isEmpty()) continue;
            world.setBlockState(pos, (pos.getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE).getDefaultState(), 3);
        }
    }

    void clear() {
        dimension = "";
        cells.clear();
    }

    NbtCompound save() {
        NbtCompound data = new NbtCompound();
        data.putString("dimension", dimension);
        NbtList list = new NbtList();
        cells.forEach((pos, identity) -> {
            NbtCompound entry = new NbtCompound();
            entry.putLong("pos", pos);
            entry.putUuid("id", identity);
            list.add(entry);
        });
        data.put("cells", list);
        return data;
    }

    void load(NbtCompound data) {
        clear();
        dimension = data.getString("dimension");
        if (dimension.isEmpty()) return;
        NbtList list = data.getList("cells", 10);
        for (int i = 0; i < Math.min(LIMIT, list.size()); i++) {
            NbtCompound entry = list.getCompound(i);
            if (entry.contains("pos", 4) && entry.containsUuid("id")) {
                cells.put(entry.getLong("pos"), entry.getUuid("id"));
            }
        }
    }
}
