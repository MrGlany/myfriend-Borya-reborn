/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Теснота;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

final class ПоТоннелю {
    static final int ДАЛЬ = 12;
    static final int КЛЕТОК = 400;
    private final World мир;
    private final double рост;
    private final BlockPos ты;
    private final Long2IntOpenHashMap шагов = new Long2IntOpenHashMap();
    private final Long2LongOpenHashMap откуда = new Long2LongOpenHashMap();
    private final LongOpenHashSet черезНего = new LongOpenHashSet();

    private ПоТоннелю(World мир, BlockPos ты, double рост) {
        this.мир = мир;
        this.ты = ты;
        this.рост = рост;
        this.шагов.defaultReturnValue(-1);
    }

    static ПоТоннелю от(World мир, BlockPos ты, BlockPos он, double рост) {
        ПоТоннелю д = new ПоТоннелю(мир, ты, рост);
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        д.шагов.put(ты.asLong(), 0);
        очередь.add(ты);
        if (ты.equals(он)) {
            д.черезНего.add(ты.asLong());
        }
        while (!очередь.isEmpty() && д.шагов.size() < 400) {
            BlockPos к = (BlockPos)очередь.poll();
            long кл = к.asLong();
            int сколько = д.шагов.get(кл);
            if (сколько >= 12) continue;
            for (BlockPos с : ПоТоннелю.соседи(мир, к, рост)) {
                long сл = с.asLong();
                if (д.шагов.containsKey(сл)) continue;
                д.шагов.put(сл, сколько + 1);
                д.откуда.put(сл, кл);
                if (д.черезНего.contains(кл) || с.equals(он)) {
                    д.черезНего.add(сл);
                }
                очередь.add(с);
            }
        }
        return д;
    }

    static BlockPos клетка(World мир, BlockPos ноги, double рост) {
        for (BlockPos к : List.of(ноги, ноги.down(), ноги.up())) {
            if (!Terrain.standable((BlockView)мир, к, рост)) continue;
            return к;
        }
        return null;
    }

    static List<BlockPos> соседи(World мир, BlockPos к, double рост) {
        ArrayList<BlockPos> вот = new ArrayList<BlockPos>(4);
        boolean надГоловой = Terrain.passable((BlockView)мир, к.up(2));
        for (Direction сторона : Direction.Type.HORIZONTAL) {
            BlockPos р = к.offset(сторона);
            if (Terrain.standable((BlockView)мир, р, рост)) {
                вот.add(р);
                continue;
            }
            if (надГоловой && Terrain.standable((BlockView)мир, р.up(), рост)) {
                вот.add(р.up());
                continue;
            }
            if (!Terrain.passable((BlockView)мир, р) || !Terrain.passable((BlockView)мир, р.up()) || !Terrain.standable((BlockView)мир, р.down(), рост)) continue;
            вот.add(р.down());
        }
        return вот;
    }

    int шагов(BlockPos к) {
        return this.шагов.get(к.asLong());
    }

    List<BlockPos> путьМимо(Vec3d ход) {
        long лучшая = 0L;
        int дальше = -1;
        double поХоду = -1.7976931348623157E308;
        Vec3d куда = ход.lengthSquared() < 1.0E-6 ? Vec3d.ZERO : ход.normalize();
        LongIterator longIterator = this.черезНего.iterator();
        while (longIterator.hasNext()) {
            long кл = longIterator.nextLong();
            int сколько = this.шагов.get(кл);
            BlockPos к = BlockPos.fromLong((long)кл);
            double х = (double)(к.getX() - this.ты.getX()) * куда.x + (double)(к.getZ() - this.ты.getZ()) * куда.z;
            if (сколько <= дальше && (сколько != дальше || !(х > поХоду))) continue;
            дальше = сколько;
            поХоду = х;
            лучшая = кл;
        }
        if (дальше < 0) {
            return List.of();
        }
        LinkedList<BlockPos> путь = new LinkedList<BlockPos>();
        long к = лучшая;
        for (int шаг = 0; к != this.ты.asLong() && шаг <= 13; ++шаг) {
            путь.addFirst(BlockPos.fromLong((long)к));
            к = this.откуда.get(к);
        }
        путь.addFirst(this.ты);
        return new ArrayList<BlockPos>(путь);
    }

    BlockPos сбоку(List<BlockPos> путь, int он, int вперёд) {
        HashSet<BlockPos> наПути = new HashSet<BlockPos>(путь);
        for (int j = он; j <= Math.min(он + вперёд, путь.size() - 1); ++j) {
            for (BlockPos с : ПоТоннелю.соседи(this.мир, путь.get(j), this.рост)) {
                if (наПути.contains(с) || Теснота.подСталактитом(this.мир, с)) continue;
                return с;
            }
        }
        return null;
    }
}

