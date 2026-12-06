/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.mind.Settings;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;

public final class ЗлыеВокругБори {
    private static final double ИГРОК_БЛИЗКО = 128.0;
    private static final int КУСКОВ_НА_ПРЕДЕЛ = 289;
    private static final Map<ServerWorld, List<Vec3d>> ГДЕ = new WeakHashMap<ServerWorld, List<Vec3d>>();
    public static long дал;

    private ЗлыеВокругБори() {
    }

    public static void register() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.UNLOAD.register((server, world) -> ГДЕ.remove(world));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ГДЕ.clear();
            дал = 0;
        });
    }

    public static double ближе(double игроку, World мир, double x, double y, double z) {
        List<Vec3d> бори;
        if (мир instanceof ServerWorld) {
            ServerWorld с = (ServerWorld)мир;
            бори = ГДЕ.get(с);
        } else {
            бори = null;
        }
        if (бори == null) {
            return игроку;
        }
        double d = игроку;
        for (Vec3d б : бори) {
            d = Math.min(d, б.squaredDistanceTo(x, y, z));
        }
        return d;
    }

    public static void тик(ServerWorld мир) {
        // Раз в секунду, а не каждый тик: позиции Бори для спавна/деспавна не
        // обязаны обновляться 20 раз в секунду, а пересчёт кусков и обход мобов
        // здесь — самый дорогой серверный тик мода.
        if (мир.getServer().getTicks() % 20 != 0) {
            return;
        }
        List<? extends BoryaEntity> бори = мир.getEntitiesByType(ModEntities.BORYA, б -> б.isAlive());
        if (бори.isEmpty()) {
            ГДЕ.remove(мир);
            return;
        }
        ArrayList<Vec3d> где = new ArrayList<Vec3d>(бори.size());
        for (BoryaEntity б2 : бори) {
            где.add(б2.getPos());
        }
        ГДЕ.put(мир, где);
        if (!мир.getGameRules().getBoolean(GameRules.DO_MOB_SPAWNING) || мир.getDifficulty() == Difficulty.PEACEFUL || !мир.getServer().isMonsterSpawningEnabled()) {
            return;
        }
        Set<Long> куски = ЗлыеВокругБори.куски(мир, бори);
        if (куски.isEmpty()) {
            return;
        }
        int предел = SpawnGroup.MONSTER.getCapacity() * куски.size() / 289;
        int[] злых = new int[]{ЗлыеВокругБори.злых(мир, куски)};
        if (злых[0] >= предел) {
            return;
        }
        ArrayList<Long> порядок = new ArrayList<Long>(куски);
        Collections.shuffle(порядок, new Random(мир.random.nextLong()));
        Iterator iterator = порядок.iterator();
        while (iterator.hasNext()) {
            long к = (Long)iterator.next();
            if (злых[0] >= предел) break;
            WorldChunk кусок = мир.getChunkManager().getWorldChunk(ChunkPos.getPackedX((long)к), ChunkPos.getPackedZ((long)к));
            if (кусок == null) continue;
            SpawnHelper.spawnEntitiesInChunk((SpawnGroup)SpawnGroup.MONSTER, (ServerWorld)мир, (WorldChunk)кусок, (тип, место, ч) -> злых[0] < предел, (моб, ч) -> {
                злых[0] = злых[0] + 1;
                ++дал;
            });
        }
    }

    public static Set<Long> куски(ServerWorld мир, List<? extends BoryaEntity> бори) {
        int радиус = Math.max(0, Settings.get().ownLoading() - 2);
        LinkedHashSet<Long> куски = new LinkedHashSet<Long>();
        for (BoryaEntity boryaEntity : бори) {
            ChunkPos ц = boryaEntity.getChunkPos();
            for (int dx = -радиус; dx <= радиус; ++dx) {
                for (int dz = -радиус; dz <= радиус; ++dz) {
                    ChunkPos к = new ChunkPos(ц.x + dx, ц.z + dz);
                    if (ЗлыеВокругБори.игрокБлизко(мир, к) || !мир.shouldTick(к) || !мир.getWorldBorder().contains(к)) continue;
                    куски.add(к.toLong());
                }
            }
        }
        return куски;
    }

    private static boolean игрокБлизко(ServerWorld мир, ChunkPos к) {
        double x = к.getCenterX();
        double z = к.getCenterZ();
        for (ServerPlayerEntity игрок : мир.getPlayers()) {
            double dx = x - игрок.getX();
            double dz = z - игрок.getZ();
            if (игрок.isSpectator() || !(dx * dx + dz * dz < 16384.0)) continue;
            return true;
        }
        return false;
    }

    public static int злых(ServerWorld мир, Set<Long> куски) {
        int x0 = Integer.MAX_VALUE;
        int z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z1 = Integer.MIN_VALUE;
        for (long к : куски) {
            x0 = Math.min(x0, ChunkPos.getPackedX((long)к));
            z0 = Math.min(z0, ChunkPos.getPackedZ((long)к));
            x1 = Math.max(x1, ChunkPos.getPackedX((long)к));
            z1 = Math.max(z1, ChunkPos.getPackedZ((long)к));
        }
        Box рамка = new Box((double)x0 * 16.0, (double)мир.getBottomY(), (double)z0 * 16.0, (double)(x1 + 1) * 16.0, (double)мир.getTopY(), (double)(z1 + 1) * 16.0);
        return мир.getEntitiesByClass(MobEntity.class, рамка, м -> м.getType().getSpawnGroup() == SpawnGroup.MONSTER && !м.isPersistent() && !м.cannotDespawn() && куски.contains(ChunkPos.toLong((BlockPos)м.getBlockPos()))).size();
    }
}

