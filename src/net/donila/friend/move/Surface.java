/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.move;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import net.donila.friend.move.Terrain;
import net.minecraft.fluid.FluidState;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
 import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.HeightLimitView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;

public final class Surface {
    public static final int NEAR = 48;
    private static final int FAR = 512;
    private static final int FAR_STEP = 16;
    static final int НЕБО_РЯДОМ = 6;

    private static final int QUEUE_LIMIT = 16;
    private static MinecraftServer running;
    private static ThreadPoolExecutor worker;

    private Surface() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            running = server;
            worker = new ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS,
                    new ArrayBlockingQueue<>(QUEUE_LIMIT), job -> {
                        Thread thread = new Thread(job, "McFriend surface search");
                        thread.setDaemon(true);
                        thread.setPriority(Thread.NORM_PRIORITY - 1);
                        return thread;
                    });
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (running != server) return;
            running = null;
            ThreadPoolExecutor executor = worker;
            worker = null;
            if (executor != null) {
                for (Runnable pending : executor.shutdownNow()) {
                    if (pending instanceof MapSearch search) search.result.cancel(false);
                }
            }
        });
    }

    /** Captured on the server thread. No live World, chunk manager or border in the worker. */
    private record MapInput(ChunkGenerator generator, NoiseConfig noise, HeightLimitView height,
                            int sea, double west, double east, double north, double south) {
        boolean inside(int x, int z) {
            return x + 0.5 >= west && x + 0.5 < east && z + 0.5 >= north && z + 0.5 < south;
        }
    }

    private static MapInput capture(ServerWorld level) {
        ServerChunkManager source = level.getChunkManager();
        var border = level.getWorldBorder();
        int bottom = level.getBottomY(), height = level.getHeight();
        HeightLimitView limits = new HeightLimitView() {
            @Override public int getBottomY() { return bottom; }
            @Override public int getHeight() { return height; }
        };
        return new MapInput(source.getChunkGenerator(), source.getNoiseConfig(), limits,
                level.getSeaLevel(), border.getBoundWest(), border.getBoundEast(),
                border.getBoundNorth(), border.getBoundSouth());
    }

    private static final class MapSearch implements Runnable {
        final MapInput input;
        final BlockPos from;
        final CompletableFuture<Exit> result = new CompletableFuture<>();

        MapSearch(MapInput input, BlockPos from) {
            this.input = input;
            this.from = from.toImmutable();
        }

        @Override public void run() {
            if (result.isCancelled()) return;
            try {
                result.complete(fromMap(input, from, result::isCancelled));
            } catch (RuntimeException failure) {
                result.completeExceptionally(failure);
            }
        }
    }

    public static Exit find(ServerWorld level, BlockPos from) {
        Exit near = Surface.near(level, from);
        return near != null ? near : Surface.fromMap(capture(level), from, () -> false);
    }

    public static Exit near(ServerWorld level, BlockPos from) {
        Exit небо = Surface.небоРядом(level, from);
        if (небо != null) {
            return небо;
        }
        if (Surface.open(level, from.getX(), from.getZ(), from.getY())) {
            return new Exit(Surface.top(level, from.getX(), from.getZ()), "свой столб");
        }
        for (int d = 1; d <= 48; ++d) {
            for (int dx = -d; dx <= d; ++dx) {
                for (int dz = -d; dz <= d; ++dz) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != d) continue;
                    int x = from.getX() + dx;
                    int z = from.getZ() + dz;
                    if (!level.getChunkManager().isChunkLoaded(x >> 4, z >> 4) || !Surface.open(level, x, z, from.getY())) continue;
                    return new Exit(Surface.top(level, x, z), "сухой столб в " + d + " бл");
                }
            }
        }
        return null;
    }

    private static Exit небоРядом(ServerWorld level, BlockPos from) {
        for (int d = 1; d <= 6; ++d) {
            for (int dx = -d; dx <= d; ++dx) {
                for (int dz = -d; dz <= d; ++dz) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != d) continue;
                    int x = from.getX() + dx;
                    int z = from.getZ() + dz;
                    if (!level.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) continue;
                    for (int dy : new int[]{0, 1, -1}) {
                        BlockPos ноги = new BlockPos(x, from.getY() + dy, z);
                        if (!level.getWorldBorder().contains(ноги) || !Surface.outside(level, ноги)
                                || !Terrain.standable((BlockView)level, ноги, 1.9)) continue;
                        return new Exit(ноги, "небо рядом в " + d + " бл");
                    }
                }
            }
        }
        return null;
    }

    public static CompletableFuture<Exit> farLater(ServerWorld level, BlockPos from) {
        ThreadPoolExecutor executor = worker;
        if (running != level.getServer() || executor == null || !level.getServer().isOnThread()) {
            return CompletableFuture.failedFuture(new RejectedExecutionException("Surface search unavailable"));
        }
        MapSearch search = new MapSearch(capture(level), from);
        search.result.whenComplete((answer, failure) -> {
            if (search.result.isCancelled()) executor.remove(search);
        });
        try {
            executor.execute(search);
        } catch (RejectedExecutionException full) {
            search.result.completeExceptionally(full);
        }
        return search.result;
    }

    public static boolean outside(ServerWorld level, BlockPos feet) {
        if (!level.getFluidState(feet).isEmpty() || feet.getY() < level.getSeaLevel() - 1) {
            return false;
        }
        return feet.getY() >= level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
    }

    private static BlockPos top(ServerWorld level, int x, int z) {
        return new BlockPos(x, level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private static boolean open(ServerWorld level, int x, int z, int feetY) {
        if (!loaded(level, x, z) || !level.getWorldBorder().contains(new BlockPos(x, feetY, z))) return false;
        int top = level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (!level.getFluidState(new BlockPos(x, top - 1, z)).isEmpty()) {
            return false;
        }
        for (int y = feetY + 1; y < top; ++y) {
            BlockPos cell = new BlockPos(x, y, z);
            if (!level.getFluidState(cell).isEmpty()) {
                return false;
            }
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos adjacent = cell.offset(side);
                if (!loaded(level, adjacent.getX(), adjacent.getZ())) return false;
                FluidState fluid = level.getFluidState(adjacent);
                if (fluid.isEmpty() || !fluid.isStill()) continue;
                return false;
            }
        }
        return true;
    }

    private static boolean loaded(ServerWorld world, int x, int z) {
        return world.getChunkManager().isChunkLoaded(x >> 4, z >> 4);
    }

    private static Exit fromMap(MapInput input, BlockPos from, java.util.function.BooleanSupplier cancelled) {
        for (int d = 64; d <= FAR; d += FAR_STEP) {
            if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) return null;
            BlockPos best = null;
            double bestGap = Double.MAX_VALUE;
            for (int dx = -d; dx <= d; dx += 16) {
                for (int dz = -d; dz <= d; dz += 16) {
                    double gap;
                    int z;
                    int x;
                    int ground;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != d) continue;
                    if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) return null;
                    x = from.getX() + dx;
                    z = from.getZ() + dz;
                    if (!input.inside(x, z)) continue;
                    gap = (double)dx * dx + (double)dz * dz;
                    if (gap >= bestGap) continue;
                    ground = input.generator.getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG, input.height, input.noise);
                    if (ground <= input.sea || ground < input.height.getBottomY() || ground >= input.height.getTopY()) continue;
                    bestGap = gap;
                    best = new BlockPos(x, ground, z);
                }
            }
            if (best == null) continue;
            return new Exit(best, "суша по карте мира в " + d + " бл");
        }
        return null;
    }

    public record Exit(BlockPos feet, String how) {
    }
}

