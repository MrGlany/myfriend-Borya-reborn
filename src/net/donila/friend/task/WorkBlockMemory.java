package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.home.Placed;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Temporary work blocks are identified by world, position, state and persistent generation.
 * Coordinate/state-only legacy records cannot establish ownership and are left untouched.
 */
public final class WorkBlockMemory {
    private static final int LIMIT = 512;
    private record Key(String dimension, BlockPos pos) {}
    private record Entry(NbtCompound state, UUID identity) {}
    private final Map<Key, Entry> states = new LinkedHashMap<>();

    private static Key key(ServerWorld world, BlockPos pos) {
        return new Key(world.getRegistryKey().getValue().toString(), pos.toImmutable());
    }

    private static NbtCompound state(ServerWorld world, BlockPos pos) {
        var current = world.getBlockState(pos);
        // A furnace changing its LIT property is not a replacement.
        if (current.getBlock() instanceof AbstractFurnaceBlock) current = current.with(AbstractFurnaceBlock.LIT, false);
        return NbtHelper.fromBlockState(current);
    }

    public void record(ServerWorld world, BlockPos pos) {
        if (!BehaviorMining.canChange(world, pos) || world.getBlockState(pos).isAir()) return;
        Key key = key(world, pos);
        states.remove(key);
        states.put(key, new Entry(state(world, pos), Placed.of(world).trackIdentity(pos)));
        while (states.size() > LIMIT) states.remove(states.keySet().iterator().next());
    }

    public boolean matches(ServerWorld world, BlockPos pos) {
        if (!BehaviorMining.canChange(world, pos) || Placed.of(world).есть(pos)) return false;
        Entry entry = states.get(key(world, pos));
        return entry != null && !world.getBlockState(pos).isAir()
                && Placed.of(world).matchesIdentity(pos, entry.identity())
                && entry.state().equals(state(world, pos));
    }

    public void forget(ServerWorld world, BlockPos pos) { states.remove(key(world, pos)); }
    public void forget(BlockPos pos) { states.keySet().removeIf(key -> key.pos().equals(pos)); }
    public void clear() { states.clear(); }

    public NbtCompound save() {
        NbtCompound tag = new NbtCompound();
        NbtList blocks = new NbtList();
        states.forEach((key, entry) -> {
            NbtCompound block = new NbtCompound();
            block.putString("dimension", key.dimension());
            block.putLong("pos", key.pos().asLong());
            block.put("state", entry.state().copy());
            block.putUuid("identity", entry.identity());
            blocks.add(block);
        });
        tag.put("blocks", blocks);
        return tag;
    }

    public void load(NbtCompound tag) {
        clear();
        NbtList blocks = tag.getList("blocks", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < Math.min(LIMIT, blocks.size()); i++) {
            NbtCompound block = blocks.getCompound(i);
            if (!block.contains("pos", NbtElement.LONG_TYPE)
                    || !block.contains("state", NbtElement.COMPOUND_TYPE) || !block.containsUuid("identity")) continue;
            String dimension = block.getString("dimension");
            NbtCompound state = block.getCompound("state");
            if (!dimension.isBlank() && Identifier.tryParse(dimension) != null && state.contains("Name", NbtElement.STRING_TYPE)) {
                states.put(new Key(dimension, BlockPos.fromLong(block.getLong("pos"))),
                        new Entry(state.copy(), block.getUuid("identity")));
            }
        }
    }
}
