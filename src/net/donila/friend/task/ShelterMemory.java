package net.donila.friend.task;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private final Map<BlockPos, NbtCompound> states = new LinkedHashMap<>();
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
        states.put(pos.toImmutable(), NbtHelper.fromBlockState(world.getBlockState(pos)));
    }

    public void forget(BlockPos pos) { states.remove(pos); }

    public List<BlockPos> positions(World world) {
        return dimension(world).equals(dimension) ? List.copyOf(states.keySet()) : List.of();
    }

    public boolean matches(ServerWorld world, BlockPos pos) {
        if (!dimension(world).equals(dimension) || !BehaviorMining.canChange(world, pos)) return false;
        NbtCompound expected = states.get(pos);
        return expected != null && !Placed.of(world).есть(pos)
                && expected.equals(NbtHelper.fromBlockState(world.getBlockState(pos)));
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
                block.put("state", entry.getValue().copy());
                blocks.add(block);
            }
        }
        tag.put("blocks", blocks);
        root.put(NBT_FIELD, tag);
    }

    public void load(NbtCompound root, World world, boolean oldExitPlan) {
        clear();
        if (!root.contains(NBT_FIELD, NbtElement.COMPOUND_TYPE)) {
            dimension = dimension(world);
            legacyExit = oldExitPlan;
            return;
        }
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
            states.put(BlockPos.fromLong(block.getLong("pos")), state.copy());
        }
    }
}
