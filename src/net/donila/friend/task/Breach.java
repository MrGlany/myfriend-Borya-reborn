/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.Set;
import net.donila.friend.move.Terrain;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;

public final class Breach {
    static final double РОСТ = 1.95;
    static final double ШИРИНА = 0.6;
    static final double ШАГ = 0.6;
    static final double ПРЫЖОК = 1.125;
    static final int УЛИЦА = 8;
    static final int КЛЕТОК = 20000;

    private Breach() {
    }

    public static Итог найти(ServerWorld мир, BlockPos боря, Set<BlockPos> дом, List<BlockPos> злые, int падение, Set<BlockPos> мимо) {
        if (дом.isEmpty()) {
            return new Итог(Вид.ЗАКРЫТО, null, null, 0);
        }
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y0 = Integer.MAX_VALUE;
        int y1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;
        for (BlockPos п : дом) {
            x0 = Math.min(x0, п.getX());
            x1 = Math.max(x1, п.getX());
            y0 = Math.min(y0, п.getY());
            y1 = Math.max(y1, п.getY());
            z0 = Math.min(z0, п.getZ());
            z1 = Math.max(z1, п.getZ());
        }
        int[] пределы = new int[]{x0 - 8, x1 + 8, y0 - 8, y1 + 8, z0 - 8, z1 + 8};
        Long2IntOpenHashMap цена = new Long2IntOpenHashMap();
        цена.defaultReturnValue(Integer.MAX_VALUE);
        Long2LongOpenHashMap откуда = new Long2LongOpenHashMap();
        Long2DoubleOpenHashMap ноги = new Long2DoubleOpenHashMap();
        LongOpenHashSet готово = new LongOpenHashSet();
        LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
        long старт = боря.asLong();
        цена.put(старт, 0);
        ноги.put(старт, Terrain.footHeight((BlockView)мир, боря));
        очередь.enqueue(старт);
        while (!очередь.isEmpty()) {
            long к = очередь.dequeueLong();
            if (!готово.add(к)) continue;
            BlockPos сюда = BlockPos.fromLong((long)к);
            int ц = цена.get(к);
            if (готово.size() > 20000 || Breach.улица(мир, сюда, пределы, злые)) {
                return Breach.итог(мир, к, ц, откуда, дом, готово.size(), цена);
            }
            double ногиСюда = ноги.get(к);
            for (Direction ход : Direction.Type.HORIZONTAL) {
                if (Breach.дверьМешает(мир, сюда, ход, true)) continue;
                BlockPos колонна = сюда.offset(ход.getOpposite());
                for (int dy = -1; dy <= падение + 1 && (dy < 2 || Terrain.clearBand((BlockView)мир, сюда, ногиСюда, (double)(сюда.getY() + dy) + 1.95)); ++dy) {
                    int новая;
                    double h;
                    double ногиОттуда;
                    BlockPos оттуда = колонна.up(dy);
                    long о = оттуда.asLong();
                    if (готово.contains(о) || мимо.contains(оттуда)) continue;
                    if (ноги.containsKey(о)) {
                        ногиОттуда = ноги.get(о);
                    } else {
                        ногиОттуда = Breach.ноги(мир, оттуда);
                        ноги.put(о, ногиОттуда);
                    }
                    if (Double.isNaN(ногиОттуда) || (h = ногиСюда - ногиОттуда) > 1.125 || h > 0.6 && !Terrain.clearBand((BlockView)мир, оттуда, ногиОттуда, ногиСюда + 1.95) || -h > (double)падение || -h > 0.6 && !Terrain.clearBand((BlockView)мир, сюда, ногиСюда, ногиОттуда + 1.95) || Breach.дверьМешает(мир, оттуда, ход, false) || (новая = ц + (Breach.дверьДома(мир, оттуда, дом) ? 1 : 0)) >= цена.get(о)) continue;
                    цена.put(о, новая);
                    откуда.put(о, к);
                    if (новая == ц) {
                        очередь.enqueueFirst(о);
                        continue;
                    }
                    очередь.enqueue(о);
                }
            }
        }
        return new Итог(Вид.ЗАКРЫТО, null, null, готово.size());
    }

    private static Итог итог(ServerWorld мир, long конец, int цена, Long2LongOpenHashMap откуда, Set<BlockPos> дом, int клеток, Long2IntOpenHashMap цены) {
        if (цена == 0) {
            return new Итог(Вид.ДЫРЯВЫЙ, null, null, клеток);
        }
        long к = конец;
        while (откуда.containsKey(к)) {
            BlockPos изнутри;
            BlockPos где = BlockPos.fromLong((long)к);
            BlockPos blockPos = изнутри = Breach.дверьДома(мир, где, дом) ? Breach.изнутри(мир, где, дом, цены) : null;
            if (изнутри != null) {
                return new Итог(Вид.ДВЕРЬ, где, изнутри, клеток);
            }
            к = откуда.get(к);
        }
        return new Итог(Вид.ДЫРЯВЫЙ, null, null, клеток);
    }

    private static BlockPos изнутри(ServerWorld мир, BlockPos дверь, Set<BlockPos> дом, Long2IntOpenHashMap цены) {
        Direction вдоль = (Direction)мир.getBlockState(дверь).get(DoorBlock.FACING);
        int своя = цены.get(дверь.asLong());
        BlockPos лучшая = null;
        int дешевле = своя;
        for (BlockPos рядом : new BlockPos[]{дверь.offset(вдоль), дверь.offset(вдоль.getOpposite())}) {
            int ц = цены.get(рядом.asLong());
            if (!дом.contains(рядом) || ц >= дешевле) continue;
            дешевле = ц;
            лучшая = рядом;
        }
        return лучшая;
    }

    private static boolean улица(ServerWorld мир, BlockPos где, int[] пределы, List<BlockPos> злые) {
        int x = где.getX();
        int y = где.getY();
        int z = где.getZ();
        if (x < пределы[0] || x > пределы[1] || y < пределы[2] || y > пределы[3] || z < пределы[4] || z > пределы[5]) {
            return true;
        }
        for (BlockPos з : злые) {
            if (Math.abs(x - з.getX()) > 1 || Math.abs(z - з.getZ()) > 1 || Math.abs(y - з.getY()) > 2) continue;
            return true;
        }
        for (Direction к : Direction.Type.HORIZONTAL) {
            if (мир.getChunkManager().getWorldChunk(x + к.getOffsetX() >> 4, z + к.getOffsetZ() >> 4) != null) continue;
            return true;
        }
        return false;
    }

    private static double ноги(ServerWorld мир, BlockPos где) {
        BlockState s = мир.getBlockState(где);
        if (Breach.закрытаяКалитка(s) || Breach.закрытаяКалитка(мир.getBlockState(где.up())) || s.getBlock() instanceof DoorBlock && s.get(DoorBlock.HALF) == DoubleBlockHalf.UPPER || мир.getBlockState(где.down()).getBlock() instanceof DoorBlock) {
            return Double.NaN;
        }
        boolean можно = Terrain.wet(s) ? !Terrain.wet((BlockView)мир, где.up()) && Terrain.fits((BlockView)мир, где, 1.95, s) : Terrain.fits((BlockView)мир, где, 1.95, s) && Terrain.supported((BlockView)мир, где, s);
        return можно ? Terrain.footHeight((BlockView)мир, где, s) : Double.NaN;
    }

    private static boolean закрытаяКалитка(BlockState s) {
        return s.getBlock() instanceof FenceGateBlock && (Boolean)s.get(FenceGateBlock.OPEN) == false;
    }

    private static boolean дверьМешает(ServerWorld мир, BlockPos клетка, Direction ход, boolean входит) {
        return Terrain.doorBars((BlockView)мир, клетка, ход, входит, 0.6) || Terrain.doorBars((BlockView)мир, клетка.up(), ход, входит, 0.6);
    }

    static boolean дверьДома(ServerWorld мир, BlockPos где, Set<BlockPos> дом) {
        BlockState s = мир.getBlockState(где);
        if (!Terrain.openableDoor(s) || s.get(DoorBlock.HALF) != DoubleBlockHalf.LOWER || !((Boolean)s.get(DoorBlock.OPEN)).booleanValue()) {
            return false;
        }
        Direction вдоль = (Direction)s.get(DoorBlock.FACING);
        return дом.contains(где.offset(вдоль)) || дом.contains(где.offset(вдоль.getOpposite()));
    }

    public record Итог(Вид вид, BlockPos дверь, BlockPos изнутри, int клеток) {
    }

    public static enum Вид {
        ЗАКРЫТО,
        ДЫРЯВЫЙ,
        ДВЕРЬ;

    }
}

