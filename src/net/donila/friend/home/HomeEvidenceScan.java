package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.donila.friend.move.Terrain;
import net.minecraft.block.AbstractFurnaceBlock;
import net.minecraft.block.AbstractSkullBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.TransparentBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.decoration.AbstractDecorationEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.WorldChunk;

import net.donila.friend.home.HomeGuess.Признаки;
import net.donila.friend.home.HomeGuess.Улика;
import net.donila.friend.home.HomeGuess.Материал;

/** Server-thread assessment cursor. No volume-sized arrays or eager queue of interior cells. */
final class HomeEvidenceScan {
    private enum Phase { MARKS, DECOR, INTERIOR, FINISH, DONE }
    private Phase phase = Phase.MARKS;
    private static final int MARKS_PER_SLICE = 512;
    private static final int CELLS_PER_SLICE = 32;
    private static final int EXIT_PER_SLICE = 64;
    private final Zones.Зона зона;
    private final LongOpenHashSet клетки;
    private final LongIterator marks;
    private final int x0, x1, z0, z1, верхНог;
    private int seedX, seedY, seedZ;
    private final int[] материал = new int[Материал.values().length];
    private int улики = Улика.СТЕНЫ.бит();
    private int коробка, подКрышей, площадь, природных, чужих;
    private boolean выход, дырявая;
    private final LongOpenHashSet columns = new LongOpenHashSet();
    private final LongOpenHashSet обошли = new LongOpenHashSet();
    private final LongOpenHashSet смотрели = new LongOpenHashSet();
    private final LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
    private final BlockPos.Mutable pos = new BlockPos.Mutable(), ноги = new BlockPos.Mutable(), голова = new BlockPos.Mutable();
    private ExitSearch exit;
    private Признаки result;

    HomeEvidenceScan(Zones.Зона zone, LongOpenHashSet cells) {
        зона = zone; клетки = cells; marks = cells.iterator();
        x0 = (int)Math.floor(HomeGuess.мин(zone.x()));
        x1 = (int)Math.ceil(HomeGuess.макс(zone.x())) - 1;
        z0 = (int)Math.floor(HomeGuess.мин(zone.z()));
        z1 = (int)Math.ceil(HomeGuess.макс(zone.z())) - 1;
        верхНог = Math.max(zone.верх() - 2, zone.низ());
        seedX = x0; seedY = zone.низ(); seedZ = z0;
    }

    boolean advance(ServerWorld level, ServerPlayerEntity игрок) {
        switch (phase) {
            case MARKS -> {
                for (int n = 0; n < MARKS_PER_SLICE && marks.hasNext(); n++) inspectMark(level);
                if (!marks.hasNext()) phase = Phase.DECOR;
            }
            case DECOR -> {
                inspectDecor(level);
                phase = Phase.INTERIOR;
            }
            case INTERIOR -> {
                if (exit != null) {
                    exit.advance(level, EXIT_PER_SLICE);
                    if (exit.done()) {
                        выход = exit.found;
                        exit = null;
                        if (completeInterior()) phase = Phase.FINISH;
                    }
                    break;
                }
                for (int n = 0; n < CELLS_PER_SLICE && phase == Phase.INTERIOR && exit == null; n++) {
                    if (seedY <= верхНог && x0 <= x1 && z0 <= z1) {
                        int x = seedX, y = seedY, z = seedZ;
                        if (++seedZ > z1) { seedZ = z0; if (++seedX > x1) { seedX = x0; ++seedY; } }
                        if (insideSeed(x,y,z)) inspectInterior(level, BlockPos.asLong(x,y,z));
                    } else if (!очередь.isEmpty()) inspectInterior(level, очередь.dequeueLong());
                    else phase = Phase.FINISH;
                }
            }
            case FINISH -> { result = finish(level, игрок); phase = Phase.DONE; }
            case DONE -> {}
        }
        return phase == Phase.DONE;
    }

    Признаки result() {
        if (phase != Phase.DONE) throw new IllegalStateException("Home assessment incomplete");
        return result;
    }

    private boolean insideSeed(int x,int y,int z) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1 && y >= зона.низ() && y <= верхНог
                && HomeGuess.внутри(зона, x + 0.5, z + 0.5);
    }

    private boolean completeInterior() { return коробка >= 2 && подКрышей >= 2 && площадь > 3 && выход; }

    private void inspectMark(ServerWorld level) {
            WorldChunk кусок;
            long к = marks.nextLong();
            int x = BlockPos.unpackLongX((long)к);
            int y = BlockPos.unpackLongY((long)к);
            int z = BlockPos.unpackLongZ((long)к);
            if (y < зона.низ() || y >= зона.верх() || !HomeGuess.внутри(зона, (double)x + 0.5, (double)z + 0.5) || (кусок = level.getChunkManager().getWorldChunk(x >> 4, z >> 4)) == null) return;
            pos.set(x, y, z);
            BlockState state = кусок.getBlockState((BlockPos)pos);
            Block блок = state.getBlock();
            if (блок instanceof DoorBlock) {
                улики |= Улика.ДВЕРЬ.бит();
                return;
            }
            if (блок instanceof BedBlock) {
                улики |= Улика.КРОВАТЬ.бит();
                return;
            }
            if (блок instanceof ChestBlock || блок instanceof BarrelBlock) {
                Inventory ящик;
                улики |= Улика.СУНДУКИ.бит();
                BlockEntity blockEntity = кусок.getBlockEntity((BlockPos)pos);
                if (!(blockEntity instanceof Inventory) || (ящик = (Inventory)blockEntity).isEmpty()) return;
                улики |= Улика.ВЕЩИ.бит();
                return;
            }
            if (HomeGuess.печь(state)) {
                улики |= Улика.ПЕЧЬ.бит();
                return;
            }
            if (HomeGuess.рабочий(state)) {
                улики |= Улика.ВЕРСТАК.бит();
                return;
            }
            if (state.getLuminance() > 0) {
                улики |= Улика.СВЕТ.бит();
                return;
            }
            if (блок instanceof TransparentBlock || блок instanceof PaneBlock) {
                улики |= Улика.ОКНА.бит();
                return;
            }
            if (HomeGuess.декор(state)) {
                улики |= Улика.ДЕКОР.бит();
                return;
            }
            if (state.getCollisionShape((BlockView)кусок, (BlockPos)pos).isEmpty()) return;
            int n = HomeGuess.материал(state).ordinal();
            материал[n] = материал[n] + 1;
    }

    private void inspectDecor(ServerWorld level) {
        if ((улики & Улика.ДЕКОР.бит()) == 0 && !level.getEntitiesByClass(AbstractDecorationEntity.class, new Box((double)x0, (double)зона.низ(), (double)z0, (double)(x1 + 1), (double)зона.верх(), (double)(z1 + 1)), вещь -> HomeGuess.внутри(зона, вещь.getX(), вещь.getZ())).isEmpty()) {
            улики |= Улика.ДЕКОР.бит();
        }

        double x = 0, z = 0;
        for (int i = 0; i < зона.x().length; i++) {
            x += зона.x()[i] / зона.x().length;
            z += зона.z()[i] / зона.z().length;
        }
        BlockPos center = BlockPos.ofFloored(x, зона.низ(), z);
        дырявая = level.getChunkManager().getWorldChunk(center.getX() >> 4, center.getZ() >> 4) != null
                && Structures.естьЧасть(level, center);
    }

    private void inspectInterior(ServerWorld level, long к) {
            int x = BlockPos.unpackLongX((long)к);
            int y = BlockPos.unpackLongY((long)к);
            int z = BlockPos.unpackLongZ((long)к);
            голова.set(x, y + 1, z);
            if (level.getChunkManager().getWorldChunk(x >> 4, z >> 4) == null || !HomeGuess.форма(level, голова).isEmpty()) return;
            boolean подСводом = HomeGuess.свод(level, (BlockPos)голова);
            int удары = HomeGuess.окружена(level, зона, (BlockPos)голова, клетки, дырявая && подСводом ? 1 : 0);
            if (удары < 0 && !подСводом) return;
            for (Direction вбок : Direction.Type.HORIZONTAL) {
                int nz;
                int nx = x + вбок.getOffsetX();
                if (!HomeGuess.рядом(зона, (double)nx + 0.5, (double)(nz = z + вбок.getOffsetZ()) + 0.5, 5)) continue;
                for (int ny = Math.max(зона.низ(), y - 1); ny <= Math.min(верхНог, y + 1); ++ny) {
                    long сосед = BlockPos.asLong((int)nx, (int)ny, (int)nz);
                    // Interior seeds are processed in the original Y/X/Z order before queued exterior cells.
                    if (insideSeed(nx, ny, nz) || !смотрели.add(сосед)) continue;
                    очередь.enqueue(сосед);
                }
            }
            if (удары < 0) return;
            if (columns.add(BlockPos.asLong(x, 0, z))) ++площадь;
            ноги.set(x, y, z);
            boolean стоять = HomeGuess.встать(level, (BlockPos)ноги);
            if (!стоять && !HomeGuess.мебель(HomeGuess.блок(level, ноги))) return;
            ++коробка;
            природных += удары & 7;
            чужих += удары >> 3;
            if (HomeGuess.крыша(level, зона, (BlockPos)голова, клетки)) {
                ++подКрышей;
            }
            if (!выход && стоять && !обошли.contains(ноги.asLong()) && HomeGuess.пройти(level, (BlockPos)ноги, (BlockPos)голова)) {
                exit = new ExitSearch(ноги, обошли);
            }
            if (completeInterior()) phase = Phase.FINISH;
    }

    private Признаки finish(ServerWorld level, ServerPlayerEntity игрок) {
        if (коробка >= 2) {
            улики |= Улика.КОРОБКА.бит();
            if (площадь <= 3) {
                улики |= Улика.ТЕСНО.бит();
            }
            if (!выход) {
                улики |= Улика.ЗАМУРОВАНО.бит();
            }
        }
        if (подКрышей >= 2) {
            улики |= Улика.КРЫША.бит();
        }
        int всего = 0;
        for (int n : материал) {
            всего += n;
        }
        float[] доли = new float[материал.length];
        for (int i = 0; i < материал.length && всего > 0; ++i) {
            доли[i] = (float)материал[i] / (float)всего;
        }
        float природные = коробка >= 2 ? (float)природных / (4.0f * (float)коробка) : 0.0f;
        float чужие = коробка >= 2 ? (float)чужих / (4.0f * (float)коробка) : 0.0f;
        float обжито = 0.0f;
        if (игрок != null) {
            BlockPos кровать = игрок.getSpawnPointPosition();
            if (кровать != null && игрок.getSpawnPointDimension() == level.getRegistryKey() && кровать.getY() >= зона.низ() - 1 && кровать.getY() <= зона.верх() && HomeGuess.рядом(зона, (double)кровать.getX() + 0.5, (double)кровать.getZ() + 0.5, 1)) {
                улики |= Улика.НОЧУЕТ.бит();
            }
            double секунд = Presence.of(level).сколько(игрок.getUuid(), зона, 2, level.getTime());
            обжито = (float)(1.0 - Math.exp(-секунд / 1200.0));
        }
        return new Признаки(улики, доли, площадь, природные, обжито, чужие);
    }

    private final class ExitSearch {
        private final LongArrayList очередь = new LongArrayList();
        private final LongOpenHashSet обошли;
        private final BlockPos.Mutable ноги = new BlockPos.Mutable(), голова = new BlockPos.Mutable();
        private boolean found;

        ExitSearch(BlockPos start, LongOpenHashSet seen) {
            обошли = seen;
            очередь.add(start.asLong());
            seen.add(start.asLong());
        }
        boolean done() { return found || очередь.isEmpty(); }
        void advance(ServerWorld level, int budget) {
            for (int i = 0; i < budget && !done(); i++) visit(level);
        }
        private void visit(ServerWorld level) {
            long к = очередь.removeLong(очередь.size() - 1);
            int x = BlockPos.unpackLongX((long)к);
            int y = BlockPos.unpackLongY((long)к);
            int z = BlockPos.unpackLongZ((long)к);
            block1: for (Direction сторона : Direction.Type.HORIZONTAL) {
                long с;
                int ny;
                int nz;
                int nx = x + сторона.getOffsetX();
                boolean снаружи = !HomeGuess.рядом(зона, (double)nx + 0.5, (double)(nz = z + сторона.getOffsetZ()) + 0.5, 3);
                for (int dy = -1; dy <= 1; ++dy) {
                    ny = y + dy;
                    ноги.set(nx, ny, nz);
                    голова.set(nx, ny + 1, nz);
                    if (снаружи) {
                        if (!HomeGuess.пройти(level, (BlockPos)ноги, (BlockPos)голова)) continue;
                        { found = true; return; }
                    }
                    с = ноги.asLong();
                    if (ny < зона.низ() - 1 - 3 || ny > зона.верх() || обошли.contains(с) || !HomeGuess.пройти(level, (BlockPos)ноги, (BlockPos)голова)) continue;
                    обошли.add(с);
                    очередь.add(с);
                }
                ноги.set(nx, y, nz);
                голова.set(nx, y + 1, nz);
                if (!HomeGuess.форма(level, (BlockPos)ноги).isEmpty() || !HomeGuess.форма(level, (BlockPos)голова).isEmpty()) continue;
                for (int k = 2; k <= 3; ++k) {
                    ny = y - k;
                    ноги.set(nx, ny, nz);
                    голова.set(nx, ny + 1, nz);
                    if (!HomeGuess.форма(level, (BlockPos)голова).isEmpty()) continue block1;
                    if (!HomeGuess.пройти(level, (BlockPos)ноги, (BlockPos)голова)) continue;
                    if (снаружи) {
                        { found = true; return; }
                    }
                    с = ноги.asLong();
                    if (ny < зона.низ() - 1 - 3 || !обошли.add(с)) continue block1;
                    очередь.add(с);
                    continue block1;
                }
            }
        }
    }
}
