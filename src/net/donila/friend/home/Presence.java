/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Zones;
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
        return (Presence)level.getPersistentStateManager().getOrCreate(FACTORY, ИМЯ);
    }

    public static void тик(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) {
            return;
        }
        for (ServerPlayerEntity игрок : server.getPlayerManager().getPlayerList()) {
            if (игрок.isSpectator() || !игрок.isAlive()) continue;
            ServerWorld level = игрок.getServerWorld();
            BlockPos где = игрок.getBlockPos();
            if (!Placed.of(level).естьРядом(где, 6)) continue;
            Presence.of(level).побыть(игрок.getUuid(), где, level.isNight() ? 2.0 : 1.0, level.getTime());
        }
        if (server.getTicks() % 1200 == 0) {
            for (ServerWorld level : server.getWorlds()) {
                Presence.of(level).подмести(level.getTime());
            }
        }
    }

    private static long клетка(BlockPos где) {
        return BlockPos.asLong((int)(где.getX() >> 2), (int)(где.getY() >> 2), (int)(где.getZ() >> 2));
    }

    private static double тает(double секунд, long было, long сейчас) {
        if (!Double.isFinite(секунд) || секунд <= 0.0) return 0.0;
        double age = Math.max(0.0, (double)сейчас - (double)было);
        return секунд * Math.pow(0.5, age / ПОЛУРАСПАД);
    }

    public void побыть(UUID кто, BlockPos где, double секунд, long сейчас) {
        if (кто == null || где == null || !Double.isFinite(секунд) || секунд <= 0.0 || сейчас < 0L) return;
        Копилка к = (Копилка)this.игроки.computeIfAbsent(кто, u -> new Long2ObjectOpenHashMap<>()).computeIfAbsent(Presence.клетка(где), ключ -> new Копилка());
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

    private static double sum(Long2ObjectOpenHashMap<Копилка> cells, Zones.Зона зона, int запас, long сейчас) {
        double сумма = 0.0;
        for (Long2ObjectMap.Entry<Копилка> е : cells.long2ObjectEntrySet()) {
                long ключ = е.getLongKey();
                double cx = (double)(BlockPos.unpackLongX((long)ключ) << 2) + 2.0;
                double cy = (double)(BlockPos.unpackLongY((long)ключ) << 2) + 2.0;
                double cz = (double)(BlockPos.unpackLongZ((long)ключ) << 2) + 2.0;
                if (cy < (double)(зона.низ() - запас) || cy > (double)(зона.верх() + запас) || !HomeGuess.рядом(зона, cx, cz, запас)) continue;
                сумма += Presence.тает(е.getValue().секунд, е.getValue().тик, сейчас);
        }
        return сумма;
    }

    public long последний(UUID кто, double x, double z, int низ, int верх, double радиус) {
        Long2ObjectOpenHashMap<Копилка> клетки = this.игроки.get(кто);
        long когда = Long.MIN_VALUE;
        if (клетки == null) {
            return когда;
        }
        for (Long2ObjectMap.Entry<Копилка> е : клетки.long2ObjectEntrySet()) {
            long ключ = е.getLongKey();
            double cx = (double)(BlockPos.unpackLongX((long)ключ) << 2) + 2.0;
            double cy = (double)(BlockPos.unpackLongY((long)ключ) << 2) + 2.0;
            double cz = (double)(BlockPos.unpackLongZ((long)ключ) << 2) + 2.0;
            if (!(cy >= (double)низ - радиус) || !(cy <= (double)верх + радиус) || !(Math.hypot(cx - x, cz - z) <= радиус)) continue;
            когда = Math.max(когда, е.getValue().тик);
        }
        return когда;
    }

    public void подмести(long сейчас) {
        boolean было = false;
        for (Long2ObjectOpenHashMap<Копилка> клетки : this.игроки.values()) {
            было |= клетки.values().removeIf(к -> Presence.тает(к.секунд, к.тик, сейчас) < 1.0);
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

