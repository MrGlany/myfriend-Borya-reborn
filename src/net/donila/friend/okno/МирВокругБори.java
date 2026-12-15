package net.donila.friend.okno;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.light.ChunkLightingView;

public final class МирВокругБори {
    public static final int ВОКРУГ = 2;
    public static final int ВВЕРХ_ВНИЗ = 1;
    static final int ПРЕДЕЛ = 700000;
    static final long ЗАЛИВАТЬ_РАЗ_В = 20L;
    private static final Map<BoryaEntity, Видно> ВИДНО = new java.util.WeakHashMap<>();

    private static final Map<BoryaEntity, Видно> LOCAL_VISIBLE = new java.util.WeakHashMap<>();

    public static void forget(BoryaEntity borya) { ВИДНО.remove(borya); LOCAL_VISIBLE.remove(borya); }
    public static void clear() { ВИДНО.clear(); LOCAL_VISIBLE.clear(); }
    static final int FLOOD_BUDGET = 16384;
    static final int SECTION_BUDGET = 25;
    private static final int LOCAL_RADIUS = 6;
    private static final int LOCAL_WIDTH = 2 * LOCAL_RADIUS + 1;

    private МирВокругБори() {
    }

    public static boolean видноБоре(BoryaEntity боря, double x, double y, double z) {
        if (!(боря.getWorld() instanceof ServerWorld world)) return false;
        BlockPos pos = BlockPos.ofFloored(x, y, z);
        if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4) || world.isOutOfHeightLimit(pos)
                || !открыт(world, world.getBlockState(pos), pos)) return false;
        int bx = pos.getX(), by = pos.getY(), bz = pos.getZ();
        Видно local = LOCAL_VISIBLE.get(боря);
        // The freshly scanned local connected space is authoritative near the companion.
        if (local != null && local.где(bx, by, bz) >= 0) return local.залит(bx, by, bz);
        Видно wide = ВИДНО.get(боря);
        return wide != null && wide.залит(bx, by, bz);
    }

    /** Opaque block faces are visible only from already authorized connected space. */
    static boolean visibleBlock(BoryaEntity who, BlockPos pos) {
        if (!(who.getWorld() instanceof ServerWorld world) || world.isOutOfHeightLimit(pos)
                || !world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)) return false;
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        boolean open = открыт(world, world.getBlockState(pos), pos);
        Видно local = LOCAL_VISIBLE.get(who);
        Видно wide = ВИДНО.get(who);
        if (local != null && local.где(x,y,z) >= 0) return local.виден(x,y,z,open);
        return wide != null && wide.виден(x,y,z,open);
    }

    static boolean открыт(ServerWorld мир, BlockState что, BlockPos где) {
        return что.isAir() || !что.getFluidState().isEmpty() || !что.isOpaqueFullCube((BlockView)мир, где);
    }

    /** Snapshot traversal runs only on the server thread, in bounded slices. */
    private static final class Scan {
        final int sx, sy, sz;
        final long origin;
        final Видно mask;
        final VisibilityFlood flood;
        private final ChunkSection[] sections = new ChunkSection[75];
        private final BlockPos.Mutable pos = new BlockPos.Mutable();

        Scan(BoryaEntity who, int sx, int sy, int sz, VisibilityFlood flood) {
            this.flood = flood;
            flood.reset();
            this.sx = sx; this.sy = sy; this.sz = sz;
            origin = who.getBlockPos().asLong();
            mask = new Видно((sx - ВОКРУГ) << 4, (sy - ВВЕРХ_ВНИЗ) << 4, (sz - ВОКРУГ) << 4, 80, 48);
            seed(who.getBlockPos());
            seed(BlockPos.ofFloored(who.getEyePos()));
        }

        private void seed(BlockPos pos) {
            flood.seed(pos.getX() - mask.x0, pos.getY() - mask.y0, pos.getZ() - mask.z0);
        }

        boolean contains(BoryaEntity who) {
            // Finish a scan while walking within its central section, instead of restarting every block.
            return sx == who.getBlockX() >> 4 && sy == who.getBlockY() >> 4 && sz == who.getBlockZ() >> 4;
        }

        int advance(ServerWorld world) {
            // References must never survive a slice: chunks can unload or change.
            try {
                for (int dx = 0; dx < 5; dx++) for (int dz = 0; dz < 5; dz++) {
                    WorldChunk chunk = world.getChunkManager().getWorldChunk(sx - ВОКРУГ + dx, sz - ВОКРУГ + dz);
                    if (chunk == null) continue;
                    for (int dy = 0; dy < 3; dy++) {
                        int y = sy - ВВЕРХ_ВНИЗ + dy;
                        if (y >= world.getBottomSectionCoord() && y < world.getTopSectionCoord())
                            sections[(dx * 3 + dy) * 5 + dz] = chunk.getSection(chunk.sectionCoordToIndex(y));
                    }
                }
                return flood.advance(FLOOD_BUDGET, (x, y, z) -> {
                    ChunkSection section = sections[((x >> 4) * 3 + (y >> 4)) * 5 + (z >> 4)];
                    if (section == null) return false;
                    BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                    return открыт(world, state, pos.set(mask.x0 + x, mask.y0 + y, mask.z0 + z));
                });
            } finally {
                Arrays.fill(sections, null);
            }
        }

        Видно finish() {
            flood.copyVisibleTo(mask.залито);
            return mask;
        }
    }

    // A small live flood covers normal interaction range, independent of the slower
    // world-sized scan. Never seed remote cavities or extend through closed blocks.
    private static Видно localVisibility(Послано sent, ServerWorld world, BoryaEntity who) {
        BlockPos at = who.getBlockPos();
        int x0 = at.getX() - LOCAL_RADIUS, y0 = at.getY() - LOCAL_RADIUS, z0 = at.getZ() - LOCAL_RADIUS;
        VisibilityFlood flood = sent.localFlood();
        flood.reset();
        sent.localScans++;
        BlockPos.Mutable pos = sent.localPos;
        VisibilityFlood.OpenCell open = (x, y, z) -> {
            pos.set(x0 + x, y0 + y, z0 + z);
            return !world.isOutOfHeightLimit(pos) && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                    && открыт(world, world.getBlockState(pos), pos);
        };
        seedLocal(flood, open, at, x0, y0, z0);
        seedLocal(flood, open, BlockPos.ofFloored(who.getEyePos()), x0, y0, z0);
        flood.advance(LOCAL_WIDTH * LOCAL_WIDTH * LOCAL_WIDTH, open);
        Видно previous = sent.local;
        if (previous != null && previous.x0 == x0 && previous.y0 == y0 && previous.z0 == z0
                && flood.sameVisible(previous.залито)) return previous;
        Видно mask = new Видно(x0, y0, z0, LOCAL_WIDTH, LOCAL_WIDTH);
        flood.copyVisibleTo(mask.залито);
        return mask;
    }

    private static void seedLocal(VisibilityFlood flood, VisibilityFlood.OpenCell open, BlockPos seed,
                                  int x0, int y0, int z0) {
        int x = seed.getX() - x0, y = seed.getY() - y0, z = seed.getZ() - z0;
        if (x >= 0 && y >= 0 && z >= 0 && x < LOCAL_WIDTH && y < LOCAL_WIDTH && z < LOCAL_WIDTH
                && open.test(x, y, z)) flood.seed(x, y, z);
    }

    private static void refreshLocalVisibility(Послано sent, ServerWorld world, BoryaEntity who) {
        Видно previous = sent.local;
        Видно next = localVisibility(sent, world, who);
        LOCAL_VISIBLE.put(who, next);
        if (previous == next) return;
        // Only invalidate snapshots whose block visibility could depend on the local mask.
        sent.снимки.keySet().removeIf(key -> next.touchesSection(key)
                || previous != null && previous.touchesSection(key));
        sent.local = next;
    }

    static ChunkSection скрыть(ServerWorld мир, ChunkSection было, ChunkSectionPos sp, Видно в) {
        return скрыть(мир, было, sp, в, null);
    }

    static ChunkSection скрыть(ServerWorld мир, ChunkSection было, ChunkSectionPos sp, Видно в, Видно local) {
        return скрыть(мир, было, sp, в, local, null);
    }

    private static ChunkSection скрыть(ServerWorld мир, ChunkSection было, ChunkSectionPos sp, Видно в,
                                      Видно local, byte[] rawSection) {
        ChunkSection стало = null;
        BlockPos.Mutable p = new BlockPos.Mutable();
        BlockState камень = Blocks.STONE.getDefaultState();
        BlockState сланец = Blocks.DEEPSLATE.getDefaultState();
        for (int y = 0; y < 16; ++y) {
            int by = sp.getMinY() + y;
            BlockState вместо = by < 0 ? сланец : камень;
            for (int z = 0; z < 16; ++z) {
                for (int x = 0; x < 16; ++x) {
                    BlockState что = было.getBlockState(x, y, z);
                    int bx = sp.getMinX() + x;
                    int bz = sp.getMinZ() + z;
                    if (что == вместо) continue;
                    boolean open = МирВокругБори.открыт(мир, что, p.set(bx, by, bz));
                    // A previously visible wall face becoming air must not turn into
                    // synthetic stone while the larger visibility flood catches up.
                    // This exception is air-only and does not expand the flood or reveal ores.
                    if (в.виден(bx, by, bz, open && !что.isAir())
                            || local != null && local.виден(bx, by, bz, open)) continue;
                    if (стало == null) {
                        стало = copyForMask(мир, было, вместо, rawSection);
                    }
                    стало.setBlockState(x, y, z, вместо, false);
                }
            }
        }
        if (стало == null) {
            return было;
        }
        стало.calculateCounts();
        return стало;
    }

    /**
     * In Minecraft 1.21.1 PalettedContainer.copy() is a read-oriented copy:
     * resizing its palette can call the original container's listener (MC-251664).
     * A section is aligned to 16 blocks, so every replacement uses the same
     * cover state. Only use copy() if that state already has a palette entry.
     * Otherwise decode the raw snapshot we already serialized for deduplication
     * into a fresh section with its own resize listener. Do not modify the source.
     */
    private static ChunkSection copyForMask(ServerWorld world, ChunkSection source,
                                            BlockState cover, byte[] rawSection) {
        if (source.getBlockStateContainer().hasAny(state -> state == cover)) {
            return new ChunkSection(source.getBlockStateContainer().copy(), source.getBiomeContainer());
        }
        ChunkSection result = new ChunkSection(world.getRegistryManager().get(RegistryKeys.BIOME));
        PacketByteBuf buffer = new PacketByteBuf(rawSection == null
                ? Unpooled.buffer(source.getPacketSize()) : Unpooled.wrappedBuffer(rawSection));
        try {
            if (rawSection == null) source.toPacket(buffer);
            result.readDataPacket(buffer);
            return result;
        } finally {
            buffer.release();
        }
    }

    public static ОкноБориМир что(Послано было, BoryaEntity боря) {
        if (!(боря.getWorld() instanceof ServerWorld мир)) return null;
        long started = System.nanoTime();
        HashSet<Long> reset = new HashSet<>();
        if (было.боря != боря.getId() || !java.util.Objects.equals(было.мир, мир.getRegistryKey())) {
            reset.addAll(было.куски.keySet());
            было.clear();
            forget(боря);
            было.cursor = 0;
            было.боря = боря.getId();
            было.мир = мир.getRegistryKey();
        }
        int sx = ChunkSectionPos.getSectionCoord(боря.getBlockX());
        int sy = ChunkSectionPos.getSectionCoord(боря.getBlockY());
        int sz = ChunkSectionPos.getSectionCoord(боря.getBlockZ());
        long сейчас = мир.getTime();
        long стоит = боря.getBlockPos().asLong();
        if (было.pending != null && !было.pending.contains(боря)) было.pending = null;
        if (было.pending == null && (было.видно == null || было.видноГде != стоит
                || сейчас - было.видноВ >= ЗАЛИВАТЬ_РАЗ_В || сейчас < было.видноВ)) {
            было.pending = new Scan(боря, sx, sy, sz, было.wideFlood());
            было.wideScans++;
        }
        if (было.pending != null) {
            int visited = было.pending.advance(мир);
            было.floodVisited += visited;
            было.maxFloodSlice = Math.max(было.maxFloodSlice, visited);
            if (было.pending.flood.done()) {
                Видно next = было.pending.finish();
                if (было.видно == null || !было.видно.sameMask(next)) ++было.видноНомер;
                было.видно = next;
                было.видноГде = было.pending.origin;
                было.видноВ = сейчас;
                было.pending = null;
                ВИДНО.put(боря, next);
            }
        }
        // Never send unmasked world data while the initial visibility scan is incomplete.
        if (было.видно == null) {
            было.maxScanNanos = Math.max(было.maxScanNanos, System.nanoTime() - started);
            return reset.isEmpty() ? null : new ОкноБориМир(боря.getId(), List.of(),
                    reset.stream().mapToLong(Long::longValue).toArray());
        }
        refreshLocalVisibility(было, мир, боря);
        // Enumerate only loaded sections; serialize a rotating bounded subset.
        Map<Long, WorldChunk> loaded = new java.util.LinkedHashMap<>();
        for (int dx = -ВОКРУГ; dx <= ВОКРУГ; dx++) {
            for (int dz = -ВОКРУГ; dz <= ВОКРУГ; dz++) {
                WorldChunk chunk = мир.getChunkManager().getWorldChunk(sx + dx, sz + dz);
                if (chunk == null) continue;
                for (int dy = -ВВЕРХ_ВНИЗ; dy <= ВВЕРХ_ВНИЗ; dy++) {
                    int y = sy + dy;
                    if (y >= мир.getBottomSectionCoord() && y < мир.getTopSectionCoord())
                        loaded.put(ChunkSectionPos.asLong(sx + dx, y, sz + dz), chunk);
                }
            }
        }
        List<Long> order = new ArrayList<>(loaded.keySet());
        order.sort(java.util.Comparator.comparingLong(key -> {
            long dx = ChunkSectionPos.unpackX(key) - sx;
            long dy = ChunkSectionPos.unpackY(key) - sy;
            long dz = ChunkSectionPos.unpackZ(key) - sz;
            return dx * dx + dy * dy + dz * dz;
        }));
        // The central section and nearest neighbours change most visibly during work.
        // Reserve seven slots for them; rotate the remaining slots without increasing budget.
        int priority = Math.min(7, order.size());
        int rotatingSize = order.size() - priority;
        int rotatingCount = Math.min(SECTION_BUDGET - priority, rotatingSize);
        int start = rotatingSize == 0 ? 0 : Math.floorMod(было.cursor, rotatingSize);
        Map<Long, ОкноБориМир.Кусок> raw = new java.util.LinkedHashMap<>();
        for (int i = 0; i < priority; i++) {
            long key = order.get(i);
            raw.put(key, снять(мир, loaded.get(key), key));
        }
        for (int i = 0; i < rotatingCount; i++) {
            long key = order.get(priority + (start + i) % rotatingSize);
            raw.put(key, снять(мир, loaded.get(key), key));
        }
        int count = raw.size();
        было.cursor = start + rotatingCount;
        ArrayList<ОкноБориМир.Кусок> changed = new ArrayList<>();
        int bytes = 0;
        for (Map.Entry<Long, ОкноБориМир.Кусок> entry : raw.entrySet()) {
            long key = entry.getKey();
            ОкноБориМир.Кусок next = снятьДляОкна(мир, loaded.get(key), key, было, entry.getValue());
            if (same(было.куски.get(key), next)) continue;
            int weight = next.блоки().length + next.небо().length + next.свет().length + 24;
            if (weight > ПРЕДЕЛ - bytes) continue;
            changed.add(next);
            bytes += weight;
            было.куски.put(key, next);
        }
        for (long key : было.куски.keySet()) if (!loaded.containsKey(key)) reset.add(key);
        for (long key : reset) if (!loaded.containsKey(key)) было.куски.remove(key);
        было.снимки.keySet().retainAll(loaded.keySet());
        long[] removed = reset.stream().mapToLong(Long::longValue).toArray();
        было.scanned += count;
        было.sent += changed.size();
        было.bytes += bytes;
        было.maxScanNanos = Math.max(было.maxScanNanos, System.nanoTime() - started);
        return changed.isEmpty() && removed.length == 0 ? null : new ОкноБориМир(боря.getId(), changed, removed);
    }

    private static boolean same(ОкноБориМир.Кусок first, ОкноБориМир.Кусок second) {
        return first == second || first != null && second != null
                && Arrays.equals(first.блоки(), second.блоки())
                && Arrays.equals(first.небо(), second.небо())
                && Arrays.equals(first.свет(), second.свет());
    }

    static ОкноБориМир.Кусок снятьДляОкна(ServerWorld мир, WorldChunk чанк, long где, Послано было) {
        return МирВокругБори.снятьДляОкна(мир, чанк, где, было, null);
    }

    static ОкноБориМир.Кусок снятьДляОкна(ServerWorld мир, WorldChunk чанк, long где, Послано было, ОкноБориМир.Кусок уже) {
        ChunkSection секция = чанк.getSection(чанк.sectionCoordToIndex(ChunkSectionPos.unpackY((long)где)));
        ОкноБориМир.Кусок как = уже != null ? уже : МирВокругБори.снять(мир, где, секция);
        Снимок прежний = было.снимки.get(где);
        if (прежний != null && same(прежний.сырой(), как) && прежний.заливка() == было.видноНомер) {
            return прежний.кусок();
        }
        ChunkSection скрытый = было.видно == null ? секция : МирВокругБори.скрыть(мир, секция, ChunkSectionPos.from((long)где), было.видно, было.local, как.блоки());
        ОкноБориМир.Кусок вОкно = скрытый == секция ? как : МирВокругБори.снять(мир, где, скрытый);
        было.снимки.put(где, new Снимок(как, было.видноНомер, вОкно));
        return вОкно;
    }

    public static ОкноБориМир.Кусок снять(ServerWorld мир, WorldChunk чанк, long где) {
        return МирВокругБори.снять(мир, где, чанк.getSection(чанк.sectionCoordToIndex(ChunkSectionPos.unpackY((long)где))));
    }

    static ОкноБориМир.Кусок снять(ServerWorld мир, long где, ChunkSection секция) {
        PacketByteBuf buf = new PacketByteBuf(Unpooled.buffer((int)секция.getPacketSize()));
        byte[] блоки;
        try {
            секция.toPacket(buf);
            блоки = new byte[buf.readableBytes()];
            buf.readBytes(блоки);
        } finally {
            buf.release();
        }
        ChunkSectionPos sp = ChunkSectionPos.from((long)где);
        return new ОкноБориМир.Кусок(где, блоки, МирВокругБори.свет(мир, LightType.SKY, sp), МирВокругБори.свет(мир, LightType.BLOCK, sp));
    }

    static byte[] свет(ServerWorld мир, LightType слой, ChunkSectionPos sp) {
        byte[] байты;
        ChunkLightingView слушатель = мир.getLightingProvider().get(слой);
        ChunkNibbleArray данные = слушатель.getLightSection(sp);
        if (данные != null) {
            if (данные.isArrayUninitialized()) {
                return new byte[]{(byte)данные.get(0, 0, 0)};
            }
            байты = данные.copy().asByteArray();
        } else {
            if (слой == LightType.BLOCK) {
                return new byte[]{0};
            }
            байты = new byte[2048];
            BlockPos.Mutable p = new BlockPos.Mutable();
            for (int z = 0; z < 16; ++z) {
                for (int x = 0; x < 16; ++x) {
                    int v = слушатель.getLightLevel((BlockPos)p.set(sp.getMinX() + x, sp.getMinY(), sp.getMinZ() + z));
                    for (int y = 0; y < 16; ++y) {
                        МирВокругБори.положить(байты, x, y, z, v);
                    }
                }
            }
        }
        byte первый = байты[0];
        if ((первый & 0xF) == (первый >> 4 & 0xF)) {
            for (byte b : байты) {
                if (b == первый) continue;
                return байты;
            }
            return new byte[]{(byte)(первый & 0xF)};
        }
        return байты;
    }

    static void положить(byte[] байты, int x, int y, int z, int v) {
        int i = y << 8 | z << 4 | x;
        int сдвиг = (i & 1) << 2;
        байты[i >> 1] = (byte)(байты[i >> 1] & ~(15 << сдвиг) | (v & 0xF) << сдвиг);
    }

    static int отпечаток(ОкноБориМир.Кусок к) {
        return (Arrays.hashCode(к.блоки()) * 31 + Arrays.hashCode(к.небо())) * 31 + Arrays.hashCode(к.свет());
    }

    static final class Видно {
        final int x0;
        final int y0;
        final int z0;
        final int шир;
        final int выс;
        final BitSet залито;

        Видно(int x0, int y0, int z0, int шир, int выс) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
            this.шир = шир;
            this.выс = выс;
            this.залито = new BitSet(шир * выс * шир);
        }

        boolean touchesSection(long key) {
            int x = ChunkSectionPos.unpackX(key) << 4;
            int y = ChunkSectionPos.unpackY(key) << 4;
            int z = ChunkSectionPos.unpackZ(key) << 4;
            // Include the single-block face boundary of the flood.
            return x <= x0 + шир && x + 15 >= x0 - 1
                    && y <= y0 + выс && y + 15 >= y0 - 1
                    && z <= z0 + шир && z + 15 >= z0 - 1;
        }

        boolean sameMask(Видно other) {
            return x0 == other.x0 && y0 == other.y0 && z0 == other.z0 && залито.equals(other.залито);
        }

        int где(int x, int y, int z) {
            int dx = x - this.x0;
            int dy = y - this.y0;
            int dz = z - this.z0;
            return dx < 0 || dy < 0 || dz < 0 || dx >= this.шир || dy >= this.выс || dz >= this.шир ? -1 : (dx * this.выс + dy) * this.шир + dz;
        }

        boolean залит(int x, int y, int z) {
            int i = this.где(x, y, z);
            return i >= 0 && this.залито.get(i);
        }

        boolean виден(int x, int y, int z, boolean открыт) {
            if (this.залит(x, y, z)) {
                return true;
            }
            return !открыт && (this.залит(x + 1, y, z) || this.залит(x - 1, y, z) || this.залит(x, y + 1, z) || this.залит(x, y - 1, z) || this.залит(x, y, z + 1) || this.залит(x, y, z - 1));
        }
    }

    public static final class Послано {
        int боря = -1;
        RegistryKey<World> мир;
        final Map<Long, ОкноБориМир.Кусок> куски = new HashMap<>();
        int cursor;
        long scanned, sent, bytes, maxScanNanos, floodVisited, maxFloodSlice;
        private Scan pending;
        // Scratch belongs to this window only, allocated lazily on the server.
        // Never share an in-progress flood between viewers.
        private VisibilityFlood wideScratch, localScratch;
        private final BlockPos.Mutable localPos = new BlockPos.Mutable();
        private long wideScans, localScans, floodBufferAllocations;

        private VisibilityFlood wideFlood() {
            if (wideScratch == null) {
                wideScratch = new VisibilityFlood(80, 48);
                floodBufferAllocations++;
            }
            return wideScratch;
        }

        private VisibilityFlood localFlood() {
            if (localScratch == null) {
                localScratch = new VisibilityFlood(LOCAL_WIDTH, LOCAL_WIDTH);
                floodBufferAllocations++;
            }
            return localScratch;
        }

        boolean needsVisibility() { return видно == null || pending != null; }
        boolean visibilityReady() { return видно != null; }
        void clear() {
            куски.clear();
            снимки.clear();
            видно = null;
            local = null;
            pending = null;
            wideScratch = null;
            localScratch = null;
        }

        public Stats stats() { return new Stats(scanned, sent, bytes, maxScanNanos, floodVisited, maxFloodSlice,
                wideScans, localScans, floodBufferAllocations); }
        Видно видно;
        Видно local;
        long видноГде = Long.MIN_VALUE;
        long видноВ = Long.MIN_VALUE;
        int видноНомер;
        final Map<Long, Снимок> снимки = new HashMap<Long, Снимок>();
    }

    public record Stats(long sectionsScanned, long sectionsSent, long payloadBytes, long maxScanNanos,
                        long floodVisited, long maxFloodSlice, long wideScans, long localScans,
                        long floodBufferAllocations) {}

    record Снимок(ОкноБориМир.Кусок сырой, int заливка, ОкноБориМир.Кусок кусок) {
    }
}

