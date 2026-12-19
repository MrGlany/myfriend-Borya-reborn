/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.PersistentState;

public final class Placed
extends PersistentState {
    private static final String ИМЯ = "mcfriend_placed";
    public static final PersistentState.Type<Placed> FACTORY = new PersistentState.Type<>(Placed::new, Placed::load, null);
    private static final int ПРЕДЕЛ = 16384;
    private final Long2ObjectOpenHashMap<LongOpenHashSet> куски = new Long2ObjectOpenHashMap<>();
    private record PlacementScope(ServerWorld world, UUID player) {}
    private record Placement(UUID player, long tick) {}
    private static final ThreadLocal<ArrayDeque<PlacementScope>> SCOPES =
            ThreadLocal.withInitial(ArrayDeque::new);
    private final Map<Long, Placement> recentActors = new LinkedHashMap<>();
    private static final int IDENTITY_LIMIT = 8192;
    private static final int STOCK_LIMIT = 16384;
    private final Map<Long, UUID> identities = new LinkedHashMap<>();
    // Authoritative placement data, not a time-limited cache. Deleted with the block.
    private final Map<Long, UUID> containerOwners = new LinkedHashMap<>();
    private final Map<Long, UUID> stockOwners = new LinkedHashMap<>();
    private final LongOpenHashSet stockDenied = new LongOpenHashSet();
    private final LongOpenHashSet выросло = new LongOpenHashSet();
    private long саженецУбран = Long.MIN_VALUE;
    private long саженецКогда = -1L;
    private final LongArrayList свежиеГде = new LongArrayList();
    private final LongArrayList свежиеКогда = new LongArrayList();
    private long placementSequence;

    public record RecentPlacement(BlockPos pos, long tick, long sequence) {}
    public long placementCursor() { return placementSequence; }

    /** Latest nearby placement after the consumer's cursor; a cursor cannot replay old cells. */
    public RecentPlacement recentPlacement(BlockPos center, int radius, long since, long now, long after) {
        for (int i = свежиеГде.size() - 1; i >= 0; i--) {
            long sequence = placementSequence - (свежиеГде.size() - 1L - i);
            if (sequence <= after) break;
            long tick = свежиеКогда.getLong(i);
            if (tick < since || tick > now) continue;
            BlockPos pos = BlockPos.fromLong(свежиеГде.getLong(i));
            if (Math.abs(pos.getX()-center.getX()) > radius || Math.abs(pos.getZ()-center.getZ()) > radius
                    || pos.getY()-center.getY() < -2 || pos.getY()-center.getY() > 1 || !есть(pos)) continue;
            return new RecentPlacement(pos, tick, sequence);
        }
        return null;
    }
    public static final long ПОМНИТ_СВЕЖЕЕ = 6000L;

    public static void ставитНачал() { ставитНачал(null, null); }

    public static void ставитНачал(ServerWorld world, UUID actor) {
        SCOPES.get().push(new PlacementScope(world, actor));
    }

    public static void ставитКончил() {
        var stack = SCOPES.get();
        if (!stack.isEmpty()) stack.pop();
        if (stack.isEmpty()) SCOPES.remove();
    }

    /** Scoped placement attribution, including nested calls and exceptional exits. */
    public static <T> T duringPlacement(ServerWorld world, UUID actor, Supplier<T> action) {
        ставитНачал(world, actor);
        try {
            return action.get();
        } finally {
            ставитКончил();
        }
    }

    public static void сброс() { SCOPES.remove(); }

    public static Placed of(ServerWorld level) {
        return (Placed)level.getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
    }

    public static void сменился(ServerWorld level, BlockPos pos, BlockState было, BlockState стало) {
        if (было.getBlock() == стало.getBlock()) {
            return;
        }
        Placed отметки = Placed.of(level);
        PlacementScope scope = SCOPES.get().peek();
        отметки.recentActors.remove(pos.asLong());
        if (отметки.identities.remove(pos.asLong()) != null) отметки.markDirty();
        if(отметки.stockOwners.remove(pos.asLong())!=null)отметки.markDirty();
        if(отметки.stockDenied.remove(pos.asLong()))отметки.markDirty();
        UUID formerOwner=отметки.containerOwners.remove(pos.asLong());
        if(formerOwner!=null)отметки.markDirty();
        // Budding tomatoes turn into a different block when growing, not a new player's placement.
        if(formerOwner!=null&&isDelightCrop(было,"budding_tomatoes")&&isDelightCrop(стало,"tomatoes")){
            отметки.containerOwners.put(pos.asLong(),formerOwner);отметки.markDirty();
        }
        UUID actor = scope != null && scope.world() == level ? scope.player() : null;
        net.donila.friend.place.Watch.changed(level, pos, было, стало, actor);
        if (scope != null && (scope.world() == null || scope.world() == level && scope.player() != null)
                && !стало.isAir() && !(стало.getBlock() instanceof FluidBlock)) {
            отметки.отметить(pos);
            отметки.запомнить(pos, level.getTime());
            if (scope.player() != null) {
                if (стало.hasBlockEntity() || стало.getBlock() instanceof net.minecraft.block.CropBlock
                        ||isDelightCrop(стало,"rice")||isDelightCrop(стало,"budding_tomatoes")) {
                    отметки.containerOwners.put(pos.asLong(), scope.player());
                    отметки.markDirty();
                }
                отметки.recentActors.put(pos.asLong(), new Placement(scope.player(), level.getTime()));
                if (отметки.recentActors.size() > ПРЕДЕЛ) {
                    var iterator = отметки.recentActors.keySet().iterator();
                    iterator.next();
                    iterator.remove();
                }
            }
            return;
        }
        if (стало.isIn(BlockTags.LOGS) && отметки.саженецУбран == pos.asLong() && отметки.саженецКогда == level.getTime() && отметки.выросло.add(pos.asLong())) {
            отметки.markDirty();
        }
        if (!отметки.выросло.isEmpty() && !стало.isIn(BlockTags.LOGS) && отметки.выросло.remove(pos.asLong())) {
            отметки.markDirty();
        }
        if (!отметки.есть(pos)) {
            return;
        }
        if (было.isIn(BlockTags.SAPLINGS) && стало.isAir()) {
            отметки.саженецУбран = pos.asLong();
            отметки.саженецКогда = level.getTime();
        }
        if (было.isIn(BlockTags.SAPLINGS) && стало.isIn(BlockTags.LOGS) && отметки.выросло.add(pos.asLong())) {
            отметки.markDirty();
        }
        if (!(стало.isAir() || стало.getBlock() instanceof FluidBlock || было.getCollisionShape((BlockView)level, pos).isEmpty() || стало.getCollisionShape((BlockView)level, pos).isEmpty())) {
            return;
        }
        отметки.снять(pos);
    }

    private static boolean isDelightCrop(BlockState state,String path){
        return net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).equals(net.minecraft.util.Identifier.of("farmersdelight",path));
    }

    /** No inference from proximity: only an actual observed placement is attributed. */
    public UUID placedBy(BlockPos pos, long since, long now) {
        Placement placement = recentActors.get(pos.asLong());
        return placement != null && placement.tick() >= since && now >= placement.tick()
                && now - placement.tick() <= ПОМНИТ_СВЕЖЕЕ ? placement.player() : null;
    }

    /** Persistent generation for explicitly tracked cells, scoped to this world's state.
     * A block-type transition invalidates the generation, including removal and identical replacement.
     */
    public UUID containerOwner(BlockPos pos) { return containerOwners.get(pos.asLong()); }
    public UUID stockOwner(BlockPos pos) {
        UUID placed=containerOwner(pos);return placed==null?stockOwners.get(pos.asLong()):placed;
    }
    public boolean stockPermitted(BlockPos pos,UUID owner) {
        UUID known=stockOwner(pos);
        return (known==null||known.equals(owner))&&!stockDenied.contains(pos.asLong());
    }
    public void setStockAccess(BlockPos pos,UUID owner,boolean allowed) {
        if(owner==null||stockOwner(pos)!=null&&!owner.equals(stockOwner(pos)))return;
        long key=pos.asLong();
        if(containerOwner(pos)==null)stockOwners.put(key,owner);
        if(allowed)stockDenied.remove(key);else stockDenied.add(key);
        markDirty();
    }

    public UUID trackIdentity(BlockPos pos) {
        long key = pos.asLong();
        UUID current = identities.get(key);
        if (current != null) return current;
        UUID identity = UUID.randomUUID();
        identities.put(key, identity);
        while (identities.size() > IDENTITY_LIMIT) identities.remove(identities.keySet().iterator().next());
        markDirty();
        return identity;
    }

    public boolean matchesIdentity(BlockPos pos, UUID identity) {
        return identity != null && identity.equals(identities.get(pos.asLong()));
    }

    public boolean есть(BlockPos pos) {
        LongOpenHashSet клетки = (LongOpenHashSet)this.куски.get(ChunkPos.toLong((int)(pos.getX() >> 4), (int)(pos.getZ() >> 4)));
        return клетки != null && клетки.contains(pos.asLong());
    }

    public boolean выросло(BlockPos pos) {
        return this.выросло.contains(pos.asLong());
    }

    void запомнить(BlockPos pos, long когда) {
        int старых;
        ++placementSequence;
        this.свежиеГде.add(pos.asLong());
        this.свежиеКогда.add(когда);
        for (старых = 0; старых < this.свежиеКогда.size() && когда - this.свежиеКогда.getLong(старых) > 6000L; ++старых) {
        }
        старых = Math.max(старых, this.свежиеГде.size() - ПРЕДЕЛ);
        if (старых > 0) {
            this.свежиеГде.removeElements(0, старых);
            this.свежиеКогда.removeElements(0, старых);
        }
    }

    public List<BlockPos> свежие(BlockPos центр, int радиус, long сЧего) {
        // Список отсортирован по времени: если даже самый новый блок старше
        // запрошенного момента, копировать и перебирать нечего.
        if (this.свежиеГде.isEmpty() || this.свежиеКогда.getLong(this.свежиеКогда.size() - 1) < сЧего) {
            return List.of();
        }
        ArrayList<BlockPos> найдено = new ArrayList<BlockPos>();
        for (int i = 0; i < this.свежиеГде.size(); ++i) {
            BlockPos p;
            if (this.свежиеКогда.getLong(i) < сЧего || Math.abs((p = BlockPos.fromLong((long)this.свежиеГде.getLong(i))).getX() - центр.getX()) > радиус || Math.abs(p.getY() - центр.getY()) > радиус || Math.abs(p.getZ() - центр.getZ()) > радиус) continue;
            найдено.add(p);
        }
        return найдено;
    }

    public boolean естьРядом(BlockPos центр, int радиус) {
        if (радиус < 0) return false;
        int minX = центр.getX() - радиус;
        int maxX = центр.getX() + радиус;
        int minZ = центр.getZ() - радиус;
        int maxZ = центр.getZ() + радиус;
        int minY = центр.getY() - радиус;
        int maxY = центр.getY() + радиус;
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                LongOpenHashSet cells = this.куски.get(ChunkPos.toLong(cx, cz));
                if (cells == null) continue;
                // Dense chunks near a small query: probe the bounded box instead of every marked cell.
                int x0 = Math.max(minX, cx << 4), x1 = Math.min(maxX, (cx << 4) + 15);
                int z0 = Math.max(minZ, cz << 4), z1 = Math.min(maxZ, (cz << 4) + 15);
                long volume = (long)(x1 - x0 + 1) * (z1 - z0 + 1) * (maxY - minY + 1);
                if (volume < cells.size()) {
                    for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++)
                        for (int y = minY; y <= maxY; y++)
                            if (cells.contains(BlockPos.asLong(x, y, z))) return true;
                    continue;
                }
                LongIterator iterator = cells.iterator();
                while (iterator.hasNext()) {
                    long cell = iterator.nextLong();
                    int x = BlockPos.unpackLongX(cell), y = BlockPos.unpackLongY(cell), z = BlockPos.unpackLongZ(cell);
                    if (x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ) return true;
                }
            }
        }
        return false;
    }

    public void отметить(BlockPos pos) {
        long кусок = ChunkPos.toLong((int)(pos.getX() >> 4), (int)(pos.getZ() >> 4));
        if (((LongOpenHashSet)this.куски.computeIfAbsent(кусок, к -> new LongOpenHashSet())).add(pos.asLong())) {
            this.markDirty();
        }
    }

    public void снять(BlockPos pos) {
        long кусок = ChunkPos.toLong((int)(pos.getX() >> 4), (int)(pos.getZ() >> 4));
        LongOpenHashSet клетки = (LongOpenHashSet)this.куски.get(кусок);
        if (клетки != null && клетки.remove(pos.asLong())) {
            if (клетки.isEmpty()) {
                this.куски.remove(кусок);
            }
            this.markDirty();
        }
    }

    // Copy only one chunk: no live hash iterator can survive a world tick.
    long[] snapshotChunk(int x, int z) {
        LongOpenHashSet cells = куски.get(ChunkPos.toLong(x, z));
        return cells == null ? new long[0] : cells.toLongArray();
    }

    public long[] рядом(BlockPos центр, int радиус) {
        LongArrayList найдено = new LongArrayList();
        int кx0 = центр.getX() - радиус >> 4;
        int кx1 = центр.getX() + радиус >> 4;
        int кz0 = центр.getZ() - радиус >> 4;
        int кz1 = центр.getZ() + радиус >> 4;
        for (int кx = кx0; кx <= кx1; ++кx) {
            for (int кz = кz0; кz <= кz1; ++кz) {
                LongOpenHashSet клетки = (LongOpenHashSet)this.куски.get(ChunkPos.toLong((int)кx, (int)кz));
                if (клетки == null) continue;
                LongIterator longIterator = клетки.iterator();
                while (longIterator.hasNext()) {
                    long к = longIterator.nextLong();
                    if (Math.abs(BlockPos.unpackLongX((long)к) - центр.getX()) > радиус || Math.abs(BlockPos.unpackLongY((long)к) - центр.getY()) > радиус || Math.abs(BlockPos.unpackLongZ((long)к) - центр.getZ()) > радиус) continue;
                    найдено.add(к);
                    if (найдено.size() < 16384) continue;
                    return найдено.toLongArray();
                }
            }
        }
        return найдено.toLongArray();
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtList список = new NbtList();
        for (LongOpenHashSet клетки : this.куски.values()) {
            список.add(new NbtLongArray(клетки.toLongArray()));
        }
        nbt.put("cells", (NbtElement)список);
        nbt.put("grown", (NbtElement)new NbtLongArray(this.выросло.toLongArray()));
        NbtList tracked = new NbtList();
        identities.forEach((pos, identity) -> {
            NbtCompound entry = new NbtCompound();
            entry.putLong("pos", pos);
            entry.putUuid("id", identity);
            tracked.add(entry);
        });
        nbt.put("identitiesV1", tracked);
        NbtList owners = new NbtList();
        containerOwners.forEach((pos, owner) -> {
            NbtCompound entry = new NbtCompound();
            entry.putLong("pos", pos);
            entry.putUuid("owner", owner);
            owners.add(entry);
        });
        nbt.put("containerOwnersV1", owners);
        NbtList stock=new NbtList();
        stockOwners.forEach((pos,owner)->{NbtCompound e=new NbtCompound();e.putLong("pos",pos);e.putUuid("owner",owner);stock.add(e);});
        nbt.put("stockOwnersV1",stock);
        nbt.putLongArray("stockDeniedV1",stockDenied.toLongArray());
        return nbt;
    }

    public static Placed load(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        Placed отметки = new Placed();
        NbtList список = tag.getList("cells", 12);
        for (int i = 0; i < список.size(); ++i) {
            long[] lArray = ((NbtLongArray)список.get(i)).getLongArray();
            int n = lArray.length;
            for (int j = 0; j < n; ++j) {
                long к = lArray[j];
                отметки.отметить(BlockPos.fromLong((long)к));
            }
        }
        for (long к : tag.getLongArray("grown")) {
            отметки.выросло.add(к);
        }
        NbtList tracked = tag.getList("identitiesV1", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < Math.min(IDENTITY_LIMIT, tracked.size()); i++) {
            NbtCompound entry = tracked.getCompound(i);
            if (entry.contains("pos", NbtElement.LONG_TYPE) && entry.containsUuid("id")) {
                отметки.identities.put(entry.getLong("pos"), entry.getUuid("id"));
            }
        }
        NbtList owners = tag.getList("containerOwnersV1", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < Math.min(STOCK_LIMIT, owners.size()); i++) {
            NbtCompound entry = owners.getCompound(i);
            if (entry.contains("pos", NbtElement.LONG_TYPE) && entry.containsUuid("owner")) {
                отметки.containerOwners.put(entry.getLong("pos"), entry.getUuid("owner"));
            }
        }
        NbtList stock=tag.getList("stockOwnersV1",NbtElement.COMPOUND_TYPE);
        for(int i=0;i<Math.min(STOCK_LIMIT,stock.size());i++){
            NbtCompound e=stock.getCompound(i);
            if(e.contains("pos",NbtElement.LONG_TYPE)&&e.containsUuid("owner"))
                отметки.stockOwners.put(e.getLong("pos"),e.getUuid("owner"));
        }
        long[] denied=tag.getLongArray("stockDeniedV1");
        for(int i=0;i<Math.min(STOCK_LIMIT,denied.length);i++){
            long pos=denied[i];
            if(отметки.stockOwners.containsKey(pos)||отметки.containerOwners.containsKey(pos))
                отметки.stockDenied.add(pos);
        }
        return отметки;
    }
}

