/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Set;
import net.donila.friend.diary.Where;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;

public final class ХодЗлого {
    static final int ДАЛЬ = 24;
    static final int КЛЕТОК = 8000;
    public static final int КАМНЯ = 2;
    private final Long2IntOpenHashMap шаги = new Long2IntOpenHashMap();
    private boolean общий;
    private LongOpenHashSet столбцы;

    private ХодЗлого() {
        this.шаги.defaultReturnValue(-1);
    }

    static boolean открыта(ServerWorld мир, BlockPos к) {
        return BehaviorMining.canChange(мир, к) && мир.getBlockState(к).getCollisionShape((BlockView)мир, к).isEmpty();
    }

    public static ХодЗлого от(ServerWorld мир, BlockPos откуда, BlockPos боря) {
        ХодЗлого ход = new ХодЗлого();
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        BlockPos.Mutable к = new BlockPos.Mutable();
        long ноги = боря.asLong();
        long голова = боря.up().asLong();
        for (int dy = 0; dy <= 1; ++dy) {
            к.set(откуда.getX(), откуда.getY() + dy, откуда.getZ());
            if (!ХодЗлого.открыта(мир, (BlockPos)к) || !ХодЗлого.подКрышей(мир, (BlockPos)к)) continue;
            ход.шаги.put(к.asLong(), 0);
            очередь.enqueue(к.asLong());
        }
        while (!очередь.isEmpty() && ход.шаги.size() < 8000) {
            long тут = очередь.dequeueLong();
            int шагов = ход.шаги.get(тут);
            int x = BlockPos.unpackLongX((long)тут);
            int y = BlockPos.unpackLongY((long)тут);
            int z = BlockPos.unpackLongZ((long)тут);
            if (тут == ноги || тут == голова) {
                ход.общий = true;
            }
            for (Direction d : Direction.values()) {
                long туда;
                int nx = x + d.getOffsetX();
                int ny = y + d.getOffsetY();
                int nz = z + d.getOffsetZ();
                if (Math.abs(nx - откуда.getX()) > 24 || Math.abs(ny - откуда.getY()) > 24 || Math.abs(nz - откуда.getZ()) > 24 || ход.шаги.containsKey(туда = BlockPos.asLong((int)nx, (int)ny, (int)nz))) continue;
                к.set(nx, ny, nz);
                if (!ХодЗлого.открыта(мир, (BlockPos)к) || !ХодЗлого.подКрышей(мир, (BlockPos)к)) continue;
                ход.шаги.put(туда, шагов + 1);
                очередь.enqueue(туда);
            }
        }
        return ход;
    }

    private static boolean подКрышей(ServerWorld мир, BlockPos к) {
        return к.getY() < мир.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, к.getX(), к.getZ()) || к.getY() < Where.рельеф(мир, к.getX(), к.getZ(), Heightmap.Type.OCEAN_FLOOR_WG);
    }

    public boolean пуст() {
        return this.шаги.isEmpty();
    }

    public int клеток() {
        return this.шаги.size();
    }

    public boolean общий() {
        return this.общий;
    }

    public boolean есть(BlockPos к) {
        return this.шаги.containsKey(к.asLong());
    }

    public double доХода(int x, int z) {
        if (this.столбцы == null) {
            this.столбцы = new LongOpenHashSet();
            LongIterator longIterator = this.шаги.keySet().iterator();
            while (longIterator.hasNext()) {
                long к = (Long)longIterator.next();
                this.столбцы.add((long)BlockPos.unpackLongX((long)к) << 32 | (long)BlockPos.unpackLongZ((long)к) & 0xFFFFFFFFL);
            }
        }
        double ближе = Double.MAX_VALUE;
        LongIterator longIterator = this.столбцы.iterator();
        while (longIterator.hasNext()) {
            long с = (Long)longIterator.next();
            double dx = (int)(с >> 32) - x;
            double dz = (int)с - z;
            ближе = Math.min(ближе, dx * dx + dz * dz);
        }
        return Math.sqrt(ближе);
    }

    public double доКлетки(int x, int y, int z) {
        double ближе = Double.MAX_VALUE;
        LongIterator все = this.шаги.keySet().iterator();
        while (все.hasNext()) {
            long к = все.nextLong();
            double dx = BlockPos.unpackLongX((long)к) - x;
            double dy = BlockPos.unpackLongY((long)к) - y;
            double dz = BlockPos.unpackLongZ((long)к) - z;
            ближе = Math.min(ближе, dx * dx + dy * dy + dz * dz);
        }
        return Math.sqrt(ближе);
    }

    public int шагов(BlockPos к) {
        return this.шаги.get(к.asLong());
    }

    public void стенки(ServerWorld мир, int камня, Set<BlockPos> куда) {
        Long2IntOpenHashMap слой = new Long2IntOpenHashMap();
        слой.defaultReturnValue(-1);
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        BlockPos.Mutable к = new BlockPos.Mutable();
        LongIterator longIterator = this.шаги.keySet().iterator();
        while (longIterator.hasNext()) {
            long клетка = (Long)longIterator.next();
            очередь.enqueue(клетка);
            слой.put(клетка, 0);
        }
        while (!очередь.isEmpty()) {
            long тут = очередь.dequeueLong();
            int глубина = слой.get(тут);
            if (глубина >= камня) continue;
            int x = BlockPos.unpackLongX((long)тут);
            int y = BlockPos.unpackLongY((long)тут);
            int z = BlockPos.unpackLongZ((long)тут);
            for (Direction d : Direction.values()) {
                long туда = BlockPos.asLong((int)(x + d.getOffsetX()), (int)(y + d.getOffsetY()), (int)(z + d.getOffsetZ()));
                if (слой.containsKey(туда)) continue;
                к.set(x + d.getOffsetX(), y + d.getOffsetY(), z + d.getOffsetZ());
                if (ХодЗлого.открыта(мир, (BlockPos)к)) continue;
                слой.put(туда, глубина + 1);
                очередь.enqueue(туда);
                куда.add(к.toImmutable());
            }
        }
    }
}

