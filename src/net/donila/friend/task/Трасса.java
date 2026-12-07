/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Кирка;
import net.donila.friend.task.ПодЗемлёй;
import net.donila.friend.task.СвояШахта;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;

final class Трасса {
    static final int КОРОБКА = 40;
    static final int ПОВОРОТ = 300;
    static final int ПОДЛОЖИТЬ = 30;
    static final int ПЛОЩАДКА = 30;
    static final int ПЕЩЕРА = 30;
    static final int ВЕС = 110;
    static final int УЗЛОВ = 120000;
    private static final int[][] СТОРОНЫ = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
    private static final int НЕЛЬЗЯ = -1;
    private final ServerWorld мир;
    private final BoryaEntity who;
    private final СвояШахта шахта;
    private final BlockPos старт;
    private final int цельY;
    private final Heat жар;
    private final Placed твоё;
    private final PriorityQueue<Узел> очередь = new PriorityQueue<>();
    private final Map<Long, Integer> лучшее = new HashMap<Long, Integer>();
    private final Map<Long, Long> откуда = new HashMap<Long, Long>();
    private final Map<Long, Integer> колонки = new HashMap<Long, Integer>();
    private final BlockPos.Mutable клетка = new BlockPos.Mutable();
    private int номер;
    private int узлов;
    private boolean готово;
    private List<BlockPos> путь;
    private long глубокий = -1L;
    private int глубокийY;
    private boolean доЦели;

    Трасса(ServerWorld мир, BoryaEntity who, СвояШахта шахта, BlockPos старт, int напр, int цельY) {
        this.мир = мир;
        this.who = who;
        this.шахта = шахта;
        this.старт = старт.toImmutable();
        this.цельY = цельY;
        this.жар = Heat.of((BlockView)мир);
        this.твоё = Placed.of(мир);
        this.глубокийY = старт.getY();
        for (int d = 0; d < 4; ++d) {
            if (напр >= 0 && d == (напр + 2) % 4) continue;
            long ключ = this.ключ(старт.getX(), старт.getY(), старт.getZ(), d, 0);
            int цена = напр >= 0 && d != напр ? 300 : 0;
            this.лучшее.put(ключ, цена);
            this.очередь.add(new Узел(цена + (старт.getY() - цельY) * 110, цена, ключ, this.номер++));
        }
        if (старт.getY() <= цельY) {
            this.готово = true;
            this.путь = new ArrayList<BlockPos>();
        }
    }

    static int сторона(BlockPos от, BlockPos к) {
        for (int d = 0; d < 4; ++d) {
            if (к.getX() - от.getX() != СТОРОНЫ[d][0] || к.getZ() - от.getZ() != СТОРОНЫ[d][1]) continue;
            return d;
        }
        return -1;
    }

    boolean готово() {
        return this.готово;
    }

    List<BlockPos> путь() {
        return this.путь;
    }

    int узлов() {
        return this.узлов;
    }

    boolean доЦели() {
        return this.доЦели;
    }

    boolean шаг(int бюджет) {
        for (int i = 0; i < бюджет && !this.готово; ++i) {
            Узел у = this.очередь.poll();
            if (у == null || this.узлов++ > 120000) {
                if (this.глубокий >= 0L && this.глубокийY <= this.старт.getY() - 4) {
                    this.собрать(this.глубокий);
                } else {
                    this.готово = true;
                    this.путь = null;
                }
                return true;
            }
            if (this.лучшее.getOrDefault(у.ключ, Integer.MAX_VALUE) < у.цена) continue;
            int x = this.x(у.ключ);
            int y = this.y(у.ключ);
            int z = this.z(у.ключ);
            int d = (int)(у.ключ >> 2 & 3L);
            int ровно = (int)(у.ключ & 3L);
            if (y <= this.цельY) {
                this.доЦели = true;
                this.собрать(у.ключ);
                return true;
            }
            if (y < this.глубокийY) {
                this.глубокийY = y;
                this.глубокий = у.ключ;
            }
            for (int поворот = 0; поворот < 3; ++поворот) {
                int прямо;
                int вниз;
                int nd = поворот == 0 ? d : (поворот == 1 ? (d + 1) % 4 : (d + 3) % 4);
                int nx = x + СТОРОНЫ[nd][0];
                int nz = z + СТОРОНЫ[nd][1];
                if (Math.abs(nx - this.старт.getX()) > 40 || Math.abs(nz - this.старт.getZ()) > 40) continue;
                int сверх = поворот == 0 ? 0 : 300;
                int опасноНиже = this.шахта.ценаОпасности(nx, y - 1, nz, this.старт);
                int n = вниз = опасноНиже < 0 ? -1 : this.колонка(nx, y - 1, nz, 3);
                if (вниз != -1) {
                    this.открыть(у, this.ключ(nx, y - 1, nz, nd, 0), у.цена + вниз + 6 + сверх + опасноНиже, y - 1);
                }
                if (ровно >= 3) continue;
                int опасноТут = this.шахта.ценаОпасности(nx, y, nz, this.старт);
                int n2 = прямо = опасноТут < 0 ? -1 : this.колонка(nx, y, nz, 2);
                if (прямо == -1) continue;
                this.открыть(у, this.ключ(nx, y, nz, nd, ровно + 1), у.цена + прямо + 30 + сверх + опасноТут, y);
            }
        }
        return this.готово;
    }

    private void открыть(Узел от, long ключ, int цена, int y) {
        if (цена >= this.лучшее.getOrDefault(ключ, Integer.MAX_VALUE)) {
            return;
        }
        this.лучшее.put(ключ, цена);
        this.откуда.put(ключ, от.ключ);
        this.очередь.add(new Узел(цена + Math.max(0, y - this.цельY) * 110, цена, ключ, this.номер++));
    }

    private void собрать(long ключ) {
        ArrayList<BlockPos> путь = new ArrayList<BlockPos>();
        Long к = ключ;
        while (к != null && this.откуда.containsKey(к)) {
            путь.add(new BlockPos(this.x(к), this.y(к), this.z(к)));
            к = this.откуда.get(к);
        }
        Collections.reverse(путь);
        this.готово = true;
        this.путь = this.наложилась(путь) ? null : путь;
    }

    private boolean наложилась(List<BlockPos> путь) {
        HashMap<Long, List<Integer>> столбы = new HashMap<>();
        for (BlockPos с : путь) {
            столбы.computeIfAbsent((long)с.getX() << 32 ^ (long)с.getZ() & 0xFFFFFFFFL, к -> new ArrayList<>()).add(с.getY());
        }
        for (List<Integer> высоты : столбы.values()) {
            Collections.sort(высоты);
            for (int i = 1; i < высоты.size(); ++i) {
                if ((Integer)высоты.get(i) - (Integer)высоты.get(i - 1) >= 5) continue;
                return true;
            }
        }
        return false;
    }

    private long ключ(int x, int y, int z, int d, int ровно) {
        long dx = x - this.старт.getX() + 64;
        long dz = z - this.старт.getZ() + 64;
        long dy = y + 128;
        return dx << 24 | dz << 16 | dy << 4 | (long)d << 2 | (long)ровно;
    }

    private int x(long ключ) {
        return (int)(ключ >> 24 & 0xFFL) - 64 + this.старт.getX();
    }

    private int z(long ключ) {
        return (int)(ключ >> 16 & 0xFFL) - 64 + this.старт.getZ();
    }

    private int y(long ключ) {
        return (int)(ключ >> 4 & 0xFFFL) - 128;
    }

    private int колонка(int x, int y, int z, int высота) {
        long ключ = (long)(x - this.старт.getX() + 64) << 24 | (long)(z - this.старт.getZ() + 64) << 16 | (long)(y + 128) << 4 | (long)высота;
        Integer было = this.колонки.get(ключ);
        if (было != null) {
            return было;
        }
        int цена = this.считать(x, y, z, высота);
        this.колонки.put(ключ, цена);
        return цена;
    }

    private int считать(int x, int y, int z, int высота) {
        BlockPos.Mutable p = this.клетка;
        p.set(x, y, z);
        if (y - 1 <= this.мир.getBottomY() || !this.мир.canSetBlock((BlockPos)p)) {
            return -1;
        }
        int цена = 0;
        for (int yy = y + высота - 1; yy >= y; --yy) {
            p.set(x, yy, z);
            BlockState s = this.мир.getBlockState((BlockPos)p);
            if (!s.getFluidState().isEmpty()) {
                return -1;
            }
            if (Трасса.пусто(this.мир, (BlockPos)p, s)) {
                if (Трасса.вредит(s)) {
                    return -1;
                }
                цена += 30;
                continue;
            }
            if (!Трасса.ломается(this.мир, this.who, this.шахта, this.твоё, (BlockPos)p, s)) {
                return -1;
            }
            цена += 6 + (int)(s.getHardness((BlockView)this.мир, (BlockPos)p) * 8.0f);
        }
        p.set(x, y + высота, z);
        for (int i = 0; i < 12 && this.мир.getBlockState((BlockPos)p).getBlock() instanceof FallingBlock; ++i) {
            цена += 18;
            p.move(Direction.UP);
        }
        p.set(x, y - 1, z);
        BlockState пол = this.мир.getBlockState((BlockPos)p);
        if (!пол.getFluidState().isEmpty() || пол.isOf(Blocks.MAGMA_BLOCK) || this.шахта.своя((BlockPos)p)) {
            return -1;
        }
        if (!пол.isSideSolidFullSquare((BlockView)this.мир, (BlockPos)p, Direction.UP)) {
            if (!Трасса.пусто(this.мир, (BlockPos)p, пол)) {
                return -1;
            }
            цена += 30;
        }
        for (int yy = y; yy <= y + 1; ++yy) {
            p.set(x, yy, z);
            if (Трасса.жарПосле(this.мир, this.жар, (BlockPos)p) > 3) continue;
            return -1;
        }
        return цена;
    }

    static int жарПосле(ServerWorld мир, Heat жар, BlockPos клетка) {
        BlockState s = мир.getBlockState(клетка);
        if (s.getFluidState().isEmpty() && Трасса.пусто(мир, клетка, s)) {
            return жар.at(клетка);
        }
        int лучший = 6;
        BlockPos.Mutable сосед = new BlockPos.Mutable();
        for (Direction d : Direction.values()) {
            сосед.set((Vec3i)клетка, d);
            BlockState с = мир.getBlockState((BlockPos)сосед);
            if (с.getFluidState().isIn(FluidTags.LAVA)) {
                return 1;
            }
            if (!с.getFluidState().isEmpty() || !Трасса.пусто(мир, (BlockPos)сосед, с)) continue;
            лучший = Math.min(лучший, жар.at((BlockPos)сосед) + 1);
        }
        return лучший;
    }

    static boolean пусто(ServerWorld мир, BlockPos p, BlockState s) {
        return s.isAir() || s.getCollisionShape((BlockView)мир, p).isEmpty();
    }

    static boolean вредит(BlockState s) {
        return s.isIn(BlockTags.FIRE) || s.isOf(Blocks.COBWEB) || s.isOf(Blocks.SWEET_BERRY_BUSH) || s.isOf(Blocks.WITHER_ROSE) || s.isOf(Blocks.POWDER_SNOW);
    }

    static boolean ломается(ServerWorld мир, BoryaEntity who, СвояШахта шахта, Placed твоё, BlockPos p, BlockState s) {
        return Трасса.ломается(мир, who, шахта, твоё, p, s, false);
    }

    static boolean ломается(ServerWorld мир, BoryaEntity who, СвояШахта шахта, Placed твоё, BlockPos p, BlockState s, boolean свойПол) {
        if (s.getHardness((BlockView)мир, p) < 0.0f || !свойПол && шахта.пол(p) || твоё.есть(p) || шахта.неКопать().contains(p) || Terrain.leaky((BlockView)мир, p, s)) {
            return false;
        }
        if (ПодЗемлёй.руда(s) != null) {
            return Кирка.поНавыку(s) && Кирка.естьЧем(who, s);
        }
        return Terrain.natural(s) || s.isIn(BlockTags.COPPER_ORES) || s.isOf(Blocks.CALCITE) || s.isOf(Blocks.DRIPSTONE_BLOCK) || s.isOf(Blocks.SMOOTH_BASALT) || s.isOf(Blocks.AMETHYST_BLOCK) || s.isIn(BlockTags.TERRACOTTA) || s.isOf(Blocks.SANDSTONE) || s.isOf(Blocks.RED_SANDSTONE) || s.isOf(Blocks.COBBLESTONE) || s.isOf(Blocks.COBBLED_DEEPSLATE) || s.isOf(Blocks.RAW_COPPER_BLOCK) || s.isOf(Blocks.RAW_IRON_BLOCK);
    }

    private record Узел(int оценка, int цена, long ключ, int номер) implements Comparable<Узел>
    {
        @Override
        public int compareTo(Узел другой) {
            return this.оценка != другой.оценка ? Integer.compare(this.оценка, другой.оценка) : Integer.compare(this.номер, другой.номер);
        }
    }
}

