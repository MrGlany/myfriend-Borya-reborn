/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIntArray;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtLongArray;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

public final class Presence
extends PersistentState {
    private static final String ИМЯ = "mcfriend_presence";
    public static final PersistentState.Type<Presence> FACTORY = new PersistentState.Type<>(Presence::new, Presence::load, null);
    public static final long ПОЛУРАСПАД = 120000L;
    private static final int РЯДОМ = 6;
    private static final int КЛЕТКА = 2;
    private static final double ЗАБЫТО = 1.0;
    private final Map<UUID, Long2ObjectOpenHashMap<Копилка>> игроки = new HashMap<UUID, Long2ObjectOpenHashMap<Копилка>>();

    public static Presence of(ServerWorld level) {
        return level.getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
    }

    public static void тик(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) {
            return;
        }
        for (ServerPlayerEntity игрок : server.getPlayerManager().getPlayerList()) {
            if (игрок.isSpectator() || !игрок.isAlive()) continue;
            ServerWorld level = игрок.getServerWorld();
            BlockPos где = игрок.getBlockPos();
            if (!Placed.of(level).естьРядом(где, РЯДОМ)) continue;
            Presence.of(level).побыть(игрок.getUuid(), где, level.isNight() ? 2.0 : 1.0, level.getTime());
        }
        if (server.getTicks() % 1200 == 0) {
            for (ServerWorld level : server.getWorlds()) {
                Presence.of(level).подмести(level.getTime());
            }
        }
    }

    private static long клетка(BlockPos где) {
        return BlockPos.asLong(где.getX() >> КЛЕТКА, где.getY() >> КЛЕТКА, где.getZ() >> КЛЕТКА);
    }

    private static double тает(double секунд, long было, long сейчас) {
        if (!Double.isFinite(секунд) || секунд <= 0.0) return 0.0;
        double age = Math.max(0.0, (double)сейчас - (double)было);
        return секунд * Math.pow(0.5, age / ПОЛУРАСПАД);
    }

    public void побыть(UUID кто, BlockPos где, double секунд, long сейчас) {
        if (кто == null || где == null || !Double.isFinite(секунд) || секунд <= 0.0 || сейчас < 0L) return;
        Копилка к = this.игроки.computeIfAbsent(кто, u -> new Long2ObjectOpenHashMap<>()).computeIfAbsent(Presence.клетка(где), ключ -> new Копилка());
        к.секунд = Math.min(Float.MAX_VALUE, Presence.тает(к.секунд, к.тик, сейчас) + секунд);
        к.тик = сейчас;
        this.markDirty();
    }

    public double сколько(UUID кто, Zones.Зона зона, int запас, long сейчас) {
        double сумма = 0.0;
        if (кто != null) {
            var cells = this.игроки.get(кто);
            return cells == null ? 0.0 : sum(cells, зона, запас, сейчас);
        }
        for (var cells : this.игроки.values()) сумма += sum(cells, зона, запас, сейчас);
        return сумма;
    }

    private static double sum(Long2ObjectOpenHashMap<Копилка> cells, Zones.Зона zone, int margin, long now) {
        double[] total = {0.0};
        visitBox(cells, HomeGuess.мин(zone.x()) - margin, zone.низ() - (double)margin, HomeGuess.мин(zone.z()) - margin,
                HomeGuess.макс(zone.x()) + margin, zone.верх() + (double)margin, HomeGuess.макс(zone.z()) + margin,
                (key, value) -> {
                    double x = center(BlockPos.unpackLongX(key)), z = center(BlockPos.unpackLongZ(key));
                    if (HomeGuess.рядом(zone, x, z, margin)) total[0] += тает(value.секунд, value.тик, now);
                });
        return total[0];
    }

    public long последний(UUID who, double x, double z, int bottom, int top, double radius) {
        Long2ObjectOpenHashMap<Копилка> cells = игроки.get(who);
        if (cells == null || !Double.isFinite(radius) || radius < 0 || !Double.isFinite(x) || !Double.isFinite(z))
            return Long.MIN_VALUE;
        long[] latest = {Long.MIN_VALUE};
        visitBox(cells, x - radius, bottom - radius, z - radius, x + radius, top + radius, z + radius,
                (key, value) -> {
                    if (Math.hypot(center(BlockPos.unpackLongX(key)) - x, center(BlockPos.unpackLongZ(key)) - z) <= radius)
                        latest[0] = Math.max(latest[0], value.тик);
                });
        return latest[0];
    }

    @FunctionalInterface
    private interface CellVisitor { void visit(long key, Копилка cell); }

    private static double center(int coordinate) { return coordinate * 4.0 + 2.0; }

    /** Choose local grid probes when cheaper than scanning a player's entire history. */
    private static void visitBox(Long2ObjectOpenHashMap<Копилка> cells, double minX, double minY, double minZ,
                                 double maxX, double maxY, double maxZ, CellVisitor visitor) {
        if (cells.isEmpty() || minX > maxX || minY > maxY || minZ > maxZ) return;
        long x0 = (long)Math.ceil((minX - 2) / 4), x1 = (long)Math.floor((maxX - 2) / 4);
        long y0 = (long)Math.ceil((minY - 2) / 4), y1 = (long)Math.floor((maxY - 2) / 4);
        long z0 = (long)Math.ceil((minZ - 2) / 4), z1 = (long)Math.floor((maxZ - 2) / 4);
        if (x0 > x1 || y0 > y1 || z0 > z1) return;
        boolean representable = x0 >= -33554432L && x1 <= 33554431L && z0 >= -33554432L && z1 <= 33554431L
                && y0 >= -2048L && y1 <= 2047L;
        double volume = ((double)x1 - x0 + 1) * ((double)y1 - y0 + 1) * ((double)z1 - z0 + 1);
        if (representable && volume <= cells.size()) {
            for (long x = x0; x <= x1; x++) for (long y = y0; y <= y1; y++) for (long z = z0; z <= z1; z++) {
                long key = BlockPos.asLong((int)x, (int)y, (int)z);
                Копилка value = cells.get(key);
                if (value != null) visitor.visit(key, value);
            }
            return;
        }
        for (Long2ObjectMap.Entry<Копилка> entry : cells.long2ObjectEntrySet()) {
            long key = entry.getLongKey();
            int x = BlockPos.unpackLongX(key), y = BlockPos.unpackLongY(key), z = BlockPos.unpackLongZ(key);
            if (x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1) visitor.visit(key, entry.getValue());
        }
    }

    public void подмести(long сейчас) {
        boolean было = false;
        for (Long2ObjectOpenHashMap<Копилка> клетки : this.игроки.values()) {
            было |= клетки.values().removeIf(к -> Presence.тает(к.секунд, к.тик, сейчас) < ЗАБЫТО);
        }
        this.игроки.values().removeIf(Map::isEmpty);
        if (было) {
            this.markDirty();
        }
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtList список = new NbtList();
        for (Map.Entry<UUID, Long2ObjectOpenHashMap<Копилка>> игрок : this.игроки.entrySet()) {
            int n = игрок.getValue().size();
            long[] ключи = new long[n];
            int[] секунды = new int[n];
            long[] тики = new long[n];
            int i = 0;
            for (Long2ObjectMap.Entry<Копилка> е : игрок.getValue().long2ObjectEntrySet()) {
                ключи[i] = е.getLongKey();
                секунды[i] = Float.floatToIntBits((float)е.getValue().секунд);
                тики[i] = е.getValue().тик;
                ++i;
            }
            NbtCompound один = new NbtCompound();
            один.putUuid("player", игрок.getKey());
            один.put("cells", (NbtElement)new NbtLongArray(ключи));
            один.put("seconds", (NbtElement)new NbtIntArray(секунды));
            один.put("ticks", (NbtElement)new NbtLongArray(тики));
            список.add(один);
        }
        nbt.put("players", (NbtElement)список);
        return nbt;
    }

    public static Presence load(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        Presence p = new Presence();
        NbtList список = tag.getList("players", 10);
        for (int i = 0; i < список.size(); ++i) {
            NbtCompound один = список.getCompound(i);
            if (!один.containsUuid("player")) continue;
            long[] ключи = один.getLongArray("cells");
            int[] секунды = один.getIntArray("seconds");
            long[] тики = один.getLongArray("ticks");
            Long2ObjectOpenHashMap<Копилка> клетки = new Long2ObjectOpenHashMap<>();
            for (int j = 0; j < Math.min(ключи.length, Math.min(секунды.length, тики.length)); ++j) {
                Копилка к = new Копилка();
                к.секунд = Float.intBitsToFloat(секунды[j]);
                к.тик = тики[j];
                if (!Double.isFinite(к.секунд) || к.секунд <= 0.0 || к.тик < 0L) continue;
                клетки.put(ключи[j], к);
            }
            if (клетки.isEmpty()) continue;
            p.игроки.computeIfAbsent(один.getUuid("player"), ignored -> new Long2ObjectOpenHashMap<>()).putAll(клетки);
        }
        return p;
    }

    private static final class Копилка {
        double секунд;
        long тик;

        private Копилка() {
        }
    }
}

