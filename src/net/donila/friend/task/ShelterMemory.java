package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.home.Placed;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Per-companion record of blocks actually placed while closing a temporary shelter. */
public final class ShelterMemory {
    private static final String NBT_FIELD = "ShelterBlocksV2";
    private static final int LIMIT = 64;
    private record Entry(NbtCompound state, UUID identity) {}
    private final Map<BlockPos, Entry> states = new LinkedHashMap<>();
    private String dimension;
    private boolean legacyExit;
    private static final int EXIT_ATTEMPTS = 400;
    private BlockPos exitCell;
    private int exitAttempts;
    private boolean exitBlocked;

    boolean retryExit(BlockPos pos) {
        if (!pos.equals(exitCell)) {
            exitCell = pos.toImmutable();
            exitAttempts = 0;
        }
        return ++exitAttempts <= EXIT_ATTEMPTS;
    }

    void blockedExit() { exitBlocked = true; }
    boolean exitBlocked() { return exitBlocked; }

    void resetExitAttempt() {
        exitCell = null;
        exitAttempts = 0;
        exitBlocked = false;
    }

    private static String dimension(World world) {
        return world.getRegistryKey().getValue().toString();
    }

    public void clear() {
        states.clear();
        dimension = null;
        legacyExit = false;
        resetExitAttempt();
    }

    public void record(ServerWorld world, BlockPos pos) {
        String key = dimension(world);
        if (!key.equals(dimension)) clear();
        dimension = key;
        if (!states.containsKey(pos) && states.size() >= LIMIT) return;
        if (!BehaviorMining.canChange(world, pos) || world.getBlockState(pos).isAir()) return;
        states.put(pos.toImmutable(), new Entry(NbtHelper.fromBlockState(world.getBlockState(pos)), Placed.of(world).trackIdentity(pos)));
    }

    public void forget(BlockPos pos) { states.remove(pos); }

    public List<BlockPos> positions(World world) {
        return dimension(world).equals(dimension) ? List.copyOf(states.keySet()) : List.of();
    }

    public boolean matches(ServerWorld world, BlockPos pos) {
        if (!dimension(world).equals(dimension) || !BehaviorMining.canChange(world, pos)) return false;
        Entry expected = states.get(pos);
        return expected != null && !Placed.of(world).есть(pos)
                && Placed.of(world).matchesIdentity(pos, expected.identity())
                && expected.state().equals(NbtHelper.fromBlockState(world.getBlockState(pos)));
    }

    // Old saves had only an exit plan. Preserve deliberate escape for those saves,
    // but never use such an unverified plan for destructive interruption cleanup.
    public boolean mayOpen(ServerWorld world, BlockPos pos) {
        return matches(world, pos) || legacyExit && dimension(world).equals(dimension)
                && !Placed.of(world).есть(pos) && !states.containsKey(pos);
    }

    public void save(NbtCompound root, World world) {
        NbtCompound tag = new NbtCompound();
        tag.putString("dimension", dimension(world));
        NbtList blocks = new NbtList();
        if (dimension(world).equals(dimension)) {
            tag.putBoolean("legacyExit", legacyExit);
            for (var entry : states.entrySet()) {
                NbtCompound block = new NbtCompound();
                block.putLong("pos", entry.getKey().asLong());
                block.put("state", entry.getValue().state().copy());
                if (entry.getValue().identity() != null) block.putUuid("identity", entry.getValue().identity());
                blocks.add(block);
            }
        }
        tag.put("blocks", blocks);
        root.put(NBT_FIELD, tag);
    }

    public void load(NbtCompound root, World world, boolean oldExitPlan) {
        clear();
        if (!root.contains(NBT_FIELD)) {
            dimension = dimension(world);
            legacyExit = oldExitPlan;
            return;
        }
        if (!root.contains(NBT_FIELD, NbtElement.COMPOUND_TYPE)) return;
        NbtCompound tag = root.getCompound(NBT_FIELD);
        if (!dimension(world).equals(tag.getString("dimension"))) return;
        dimension = dimension(world);
        legacyExit = tag.getBoolean("legacyExit") && oldExitPlan;
        NbtList blocks = tag.getList("blocks", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < Math.min(blocks.size(), LIMIT); i++) {
            NbtCompound block = blocks.getCompound(i);
            if (!block.contains("pos", NbtElement.LONG_TYPE)
                    || !block.contains("state", NbtElement.COMPOUND_TYPE)) continue;
            NbtCompound state = block.getCompound("state");
            if (!state.contains("Name", NbtElement.STRING_TYPE)) continue;
            // Older V2 entries lack proof that the original block still exists.
            // Retain the cell to prevent legacyExit from treating it as unrecorded,
            // but never promote it to a confirmed destructive cleanup target.
            states.put(BlockPos.fromLong(block.getLong("pos")), new Entry(state.copy(),
                    block.containsUuid("identity") ? block.getUuid("identity") : null));
        }
    }
}
