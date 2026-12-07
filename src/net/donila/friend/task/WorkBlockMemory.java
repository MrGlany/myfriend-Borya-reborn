package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.Map;
import net.donila.friend.home.Placed;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Provenance for temporary work blocks. Old coordinate-only saves cannot
 * establish that a block still belongs to this companion. */
public final class WorkBlockMemory {
    private static final int LIMIT = 512;
    private final Map<BlockPos, NbtCompound> states = new LinkedHashMap<>();
    private String dimension = "";

    public void record(ServerWorld world, BlockPos pos) {
        if (!BehaviorMining.canChange(world, pos)) return;
        String key = world.getRegistryKey().getValue().toString();
        if (!key.equals(dimension)) {
            states.clear();
            dimension = key;
        }
        states.remove(pos);
        states.put(pos.toImmutable(), NbtHelper.fromBlockState(world.getBlockState(pos)));
        while (states.size() > LIMIT) states.remove(states.keySet().iterator().next());
    }

    public boolean matches(ServerWorld world, BlockPos pos) {
        if (!dimension.equals(world.getRegistryKey().getValue().toString())
                || !BehaviorMining.canChange(world, pos) || Placed.of(world).есть(pos)) return false;
        NbtCompound state = states.get(pos);
        return state != null && !world.getBlockState(pos).isAir()
                && state.equals(NbtHelper.fromBlockState(world.getBlockState(pos)));
    }

    public void forget(BlockPos pos) { states.remove(pos); }
    public void clear() { states.clear(); dimension = ""; }

    public NbtCompound save() {
        NbtCompound tag = new NbtCompound();
        tag.putString("dimension", dimension);
        NbtList blocks = new NbtList();
        states.forEach((pos, state) -> {
            NbtCompound block = new NbtCompound();
            block.putLong("pos", pos.asLong());
            block.put("state", state.copy());
            blocks.add(block);
        });
        tag.put("blocks", blocks);
        return tag;
    }

    public void load(NbtCompound tag) {
        clear();
        dimension = tag.getString("dimension");
        NbtList blocks = tag.getList("blocks", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < Math.min(LIMIT, blocks.size()); i++) {
            NbtCompound block = blocks.getCompound(i);
            if (!block.contains("pos", NbtElement.LONG_TYPE)
                    || !block.contains("state", NbtElement.COMPOUND_TYPE)) continue;
            NbtCompound state = block.getCompound("state");
            if (state.contains("Name", NbtElement.STRING_TYPE)) states.put(BlockPos.fromLong(block.getLong("pos")), state.copy());
        }
    }
}
