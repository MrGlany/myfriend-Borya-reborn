/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.СвояШахта;
import net.donila.friend.task.Теснота;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

final class Вылазка {
    static final double КРОШКА = 4.0;
    static final int ОБХОД = 10;
    static final int КЛЕТОК = 700;
    static final double ПОВОДОК = 48.0;
    static final int НЕ_ДОЛЬШЕ = 3600;
    static final int ПРОХОД = 8;
    private static final int[][] СТОРОНЫ = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    final BlockPos окно;
    final List<BlockPos> путь = new ArrayList<BlockPos>();
    final int начал;
    boolean назад;

    Вылазка(BlockPos окно, int тик) {
        this.окно = окно.toImmutable();
        this.начал = тик;
    }

    double длина() {
        double длина = 0.0;
        BlockPos прошлая = this.окно;
        for (BlockPos точка : this.путь) {
            длина += Math.sqrt(точка.getSquaredDistance((Vec3i)прошлая));
            прошлая = точка;
        }
        return длина;
    }

    static BlockPos дальше(ServerWorld мир, BoryaEntity who, СвояШахта ш, BlockPos от, Set<BlockPos> дошёл, boolean начало) {
        boolean проход;
        дошёл.clear();
        // A saved/obsolete origin is not permission to load or explore terrain.
        if (!loaded(мир, от)) return null;
        double рост = who.getHeight();
        Heat жар = Heat.of((BlockView)мир);
        HashMap<BlockPos, Integer> шаги = new HashMap<BlockPos, Integer>();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        BlockPos старт = от.toImmutable();
        шаги.put(старт, 0);
        очередь.add(старт);
        дошёл.add(старт);
        BlockPos лучшая = null;
        boolean bl = проход = !начало;
        while (!очередь.isEmpty() && шаги.size() < 700) {
            BlockPos здесь = (BlockPos)очередь.poll();
            int шаг = (Integer)шаги.get(здесь);
            if ((лучшая == null && шаг >= 3 || !проход && шаг >= 8) && !ш.место(здесь) && !ш.былТут(здесь, 4.0) && !ш.опасноБлиже(здесь, 12.0) && !Вылазка.рядомСШахтой(ш, здесь) && Where.подЗемлёй(мир, здесь)) {
                if (лучшая == null) {
                    лучшая = здесь;
                }
                проход |= шаг >= 8;
            }
            if (шаг >= 10) continue;
            for (int[] с : СТОРОНЫ) {
                for (int dy = -1; dy <= 1; ++dy) {
                    BlockPos туда = здесь.add(с[0], dy, с[1]);
                    if (шаги.containsKey(туда) || !loaded(мир, туда) || !мир.canSetBlock(туда) || !Вылазка.встанет(мир, жар, здесь, туда, dy, рост)) continue;
                    шаги.put(туда, шаг + 1);
                    очередь.add(туда);
                    дошёл.add(туда);
                }
            }
        }
        return проход || шаги.size() >= 700 ? лучшая : null;
    }

    private static boolean loaded(ServerWorld world, BlockPos pos) {
        return !world.isOutOfHeightLimit(pos) && world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4, false) != null;
    }

    private static boolean встанет(ServerWorld мир, Heat жар, BlockPos здесь, BlockPos туда, int dy, double рост) {
        if (!(Terrain.standable((BlockView)мир, туда, рост) && мир.getFluidState(туда).isEmpty() && мир.getFluidState(туда.up()).isEmpty())) {
            return false;
        }
        BlockPos надГоловой = dy > 0 ? здесь.up(2) : (dy < 0 ? туда.up(2) : null);
        if (надГоловой != null && !мир.getBlockState(надГоловой).getCollisionShape((BlockView)мир, надГоловой).isEmpty()) {
            return false;
        }
        return жар.body(туда) > 3 && !Теснота.подСталактитом((World)мир, туда);
    }

    private static boolean рядомСШахтой(СвояШахта ш, BlockPos где) {
        for (BlockPos к : BlockPos.iterate((BlockPos)где.add(-2, -1, -2), (BlockPos)где.add(2, 1, 2))) {
            if (!ш.место(к)) continue;
            return true;
        }
        return false;
    }
}

