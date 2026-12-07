/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.wood;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Structures;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Trees {
    private static final int БРЁВЕН_МАКС = 400;
    private static final int ВБОК = 12;
    private static final int ЛИСТВЫ_МИН = 4;
    private static final int УЛЕЙ = 4;
    private static final int КРОНА = 6;

    private Trees() {
    }

    public static boolean бревно(BlockState s) {
        return s.isIn(BlockTags.LOGS);
    }

    public static boolean живаяЛиства(BlockState s) {
        return s.getBlock() instanceof LeavesBlock && s.contains(LeavesBlock.PERSISTENT) && !s.get(LeavesBlock.PERSISTENT);
    }

    public static Дерево разглядеть(ServerWorld мир, BlockPos бревно, StringBuilder почему) {
        return Trees.разглядеть(мир, бревно, почему, false);
    }

    public static Дерево разглядеть(ServerWorld мир, BlockPos бревно, StringBuilder почему, boolean начатое) {
        BlockPos б2;
        if (!loaded(мир, бревно)) return отказ(почему, "чанк не загружен");
        BlockState первое = мир.getBlockState(бревно);
        if (!Trees.бревно(первое)) {
            return Trees.отказ(почему, "не бревно");
        }
        Block порода = первое.getBlock();
        LongOpenHashSet видел = new LongOpenHashSet();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        ArrayList<BlockPos> брёвна = new ArrayList<BlockPos>();
        очередь.add(бревно.toImmutable());
        видел.add(бревно.asLong());
        while (!очередь.isEmpty()) {
            BlockPos б3 = (BlockPos)очередь.poll();
            брёвна.add(б3);
            if (брёвна.size() > БРЁВЕН_МАКС) {
                return Trees.отказ(почему, "брёвен больше 400 — не дерево");
            }
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dy = -1; dy <= 1; ++dy) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        BlockPos с = б3.add(dx, dy, dz);
                        if (Math.abs(с.getX() - бревно.getX()) > ВБОК || Math.abs(с.getZ() - бревно.getZ()) > ВБОК || !видел.add(с.asLong()) || !мир.canSetBlock(с)) continue;
                        if (!loaded(мир, с)) return отказ(почему, "дерево у незагруженного чанка");
                        if (!мир.getBlockState(с).isOf(порода)) continue;
                        очередь.add(с);
                    }
                }
            }
        }
        брёвна.sort(Comparator.comparingInt((BlockPos б) -> б.getY()).thenComparingInt(б -> б.getX()).thenComparingInt(б -> б.getZ()));
        BlockPos низ = (BlockPos)брёвна.get(0);
        BlockState под = мир.getBlockState(низ.down());
        boolean висит = под.isAir() || под.getBlock() instanceof FluidBlock;
        Placed отметки = Placed.of(мир);
        boolean твоё = false;
        int листвы = 0;
        for (BlockPos б4 : брёвна) {
            if (отметки.есть(б4)) {
                return Trees.отказ(почему, "бревно поставил игрок: " + б4.toShortString());
            }
            твоё |= отметки.выросло(б4);
            for (Direction к : Direction.values()) {
                BlockPos с = б4.offset(к);
                if (отметки.есть(с) && !мир.getBlockState(с).isIn(BlockTags.SAPLINGS) && !Trees.факел(мир.getBlockState(с))) {
                    return Trees.отказ(почему, "к дереву прижат блок игрока: " + с.toShortString());
                }
                if (!Trees.живаяЛиства(мир.getBlockState(с))) continue;
                ++листвы;
            }
        }
        if (листвы < ЛИСТВЫ_МИН && !начатое) {
            return Trees.отказ(почему, висит ? "ствол не на земле, живой листвы " + листвы + " — остатки" : "живой листвы у брёвен " + листвы + " — не дерево");
        }
        if (!loadedMargin(мир, брёвна, КРОНА + 1)) return отказ(почему, "крона у незагруженного чанка");
        BlockPos наКроне = Trees.твоёНаКроне(мир, отметки, брёвна);
        if (наКроне != null) {
            return Trees.отказ(почему, "на кроне твоя постройка: " + наКроне.toShortString());
        }
        if (Trees.вПостройке(мир, брёвна) && Trees.касаетсяПостройки(мир, брёвна)) {
            return Trees.отказ(почему, "в постройке игры");
        }
        if (Trees.улейРядом(мир, брёвна)) {
            return Trees.отказ(почему, "рядом улей");
        }
        boolean гигант = false;
        Iterator<BlockPos> iterator = брёвна.iterator();
        while (iterator.hasNext() && (б2 = iterator.next()).getY() <= низ.getY() + 3) {
            if (!мир.getBlockState(б2.east()).isOf(порода) || !мир.getBlockState(б2.south()).isOf(порода) || !мир.getBlockState(б2.east().south()).isOf(порода)) continue;
            гигант = true;
            низ = б2;
            break;
        }
        return new Дерево(низ, порода, List.copyOf(брёвна), гигант, твоё);
    }

    private static BlockPos твоёНаКроне(ServerWorld мир, Placed отметки, List<BlockPos> брёвна) {
        int x0 = Integer.MAX_VALUE;
        int y0 = Integer.MAX_VALUE;
        int z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y1 = Integer.MIN_VALUE;
        int z1 = Integer.MIN_VALUE;
        LongOpenHashSet свои = new LongOpenHashSet();
        for (BlockPos б : брёвна) {
            x0 = Math.min(x0, б.getX());
            y0 = Math.min(y0, б.getY());
            z0 = Math.min(z0, б.getZ());
            x1 = Math.max(x1, б.getX());
            y1 = Math.max(y1, б.getY());
            z1 = Math.max(z1, б.getZ());
            свои.add(б.asLong());
        }
        int д = КРОНА + 1;
        BlockPos центр = new BlockPos((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
        int радиус = Math.max(Math.max(x1 - x0, y1 - y0), z1 - z0) / 2 + д + 1;
        for (long к : отметки.рядом(центр, радиус)) {
            BlockState s;
            BlockPos твоё = BlockPos.fromLong((long)к);
            if (твоё.getX() < x0 - д || твоё.getX() > x1 + д || твоё.getY() < y0 - д || твоё.getY() > y1 + д || твоё.getZ() < z0 - д || твоё.getZ() > z1 + д || (s = мир.getBlockState(твоё)).isAir() || s.isIn(BlockTags.SAPLINGS) || Trees.факел(s)) continue;
            for (Direction сторона : Direction.values()) {
                BlockPos с = твоё.offset(сторона);
                if (отметки.есть(с) || !Trees.живаяЛиства(мир.getBlockState(с)) || !Trees.держится(мир, с, свои)) continue;
                return твоё;
            }
        }
        return null;
    }

    private static boolean держится(ServerWorld мир, BlockPos лист, LongOpenHashSet свои) {
        LongOpenHashSet видел = new LongOpenHashSet();
        ArrayDeque<BlockPos> очередь = new ArrayDeque<BlockPos>();
        ArrayDeque<Integer> шаги = new ArrayDeque<Integer>();
        видел.add(лист.asLong());
        очередь.add(лист);
        шаги.add(0);
        while (!очередь.isEmpty()) {
            BlockPos б = (BlockPos)очередь.poll();
            int шаг = (Integer)шаги.poll();
            for (Direction сторона : Direction.values()) {
                BlockPos с = б.offset(сторона);
                if (свои.contains(с.asLong())) {
                    return true;
                }
                if (шаг + 1 >= КРОНА || !видел.add(с.asLong()) || !мир.canSetBlock(с) || !(мир.getBlockState(с).getBlock() instanceof LeavesBlock)) continue;
                очередь.add(с);
                шаги.add(шаг + 1);
            }
        }
        return false;
    }

    private static Дерево отказ(StringBuilder почему, String что) {
        if (почему != null) {
            почему.setLength(0);
            почему.append(что);
        }
        return null;
    }

    private static boolean вПостройке(ServerWorld мир, List<BlockPos> брёвна) {
        for (BlockPos б : брёвна) {
            if (!Structures.естьЧасть(мир, б)) continue;
            return true;
        }
        return false;
    }

    private static boolean касаетсяПостройки(ServerWorld мир, List<BlockPos> брёвна) {
        for (BlockPos б : брёвна) {
            for (Direction к : Direction.values()) {
                if (!Trees.стройка(мир.getBlockState(б.offset(к)))) continue;
                return true;
            }
        }
        return false;
    }

    static boolean стройка(BlockState s) {
        return !s.isAir() && !s.isIn(BlockTags.LOGS) && !s.isIn(BlockTags.LEAVES) && !s.isReplaceable() && !s.isIn(BlockTags.DIRT) && !s.isIn(BlockTags.SAND) && !s.isIn(BlockTags.BASE_STONE_OVERWORLD) && !s.isIn(BlockTags.SAPLINGS) && !s.isIn(BlockTags.FLOWERS) && !s.isIn(BlockTags.CROPS) && s.getFluidState().isEmpty() && !s.isOf(Blocks.GRAVEL) && !s.isOf(Blocks.FARMLAND) && !s.isOf(Blocks.DIRT_PATH) && !s.isOf(Blocks.SNOW_BLOCK) && !s.isOf(Blocks.ICE) && !s.isOf(Blocks.VINE) && !s.isOf(Blocks.COCOA) && !s.isOf(Blocks.BEE_NEST);
    }

    static boolean факел(BlockState s) {
        return s.isOf(Blocks.TORCH) || s.isOf(Blocks.WALL_TORCH) || s.isOf(Blocks.SOUL_TORCH) || s.isOf(Blocks.SOUL_WALL_TORCH);
    }

    private static boolean loaded(ServerWorld world, BlockPos pos) {
        return world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    private static boolean loadedMargin(ServerWorld world, List<BlockPos> logs, int margin) {
        int x0=Integer.MAX_VALUE,x1=Integer.MIN_VALUE,z0=Integer.MAX_VALUE,z1=Integer.MIN_VALUE;
        for (BlockPos p : logs) {
            x0=Math.min(x0,p.getX()); x1=Math.max(x1,p.getX());
            z0=Math.min(z0,p.getZ()); z1=Math.max(z1,p.getZ());
        }
        for (int x=(x0-margin)>>4; x<=(x1+margin)>>4; x++)
            for (int z=(z0-margin)>>4; z<=(z1+margin)>>4; z++)
                if (world.getChunkManager().getWorldChunk(x,z)==null) return false;
        return true;
    }

    private static boolean улейРядом(ServerWorld world, List<BlockPos> logs) {
        int margin = УЛЕЙ + 2;
        int x0=Integer.MAX_VALUE,x1=Integer.MIN_VALUE,z0=Integer.MAX_VALUE,z1=Integer.MIN_VALUE;
        for (BlockPos p : logs) {
            x0=Math.min(x0,p.getX()); x1=Math.max(x1,p.getX());
            z0=Math.min(z0,p.getZ()); z1=Math.max(z1,p.getZ());
        }
        x0-=margin; x1+=margin; z0-=margin; z1+=margin;
        int y0=Math.max(world.getBottomY(),logs.get(0).getY()-1);
        int y1=Math.min(world.getTopY()-1,logs.get(logs.size()-1).getY()+УЛЕЙ);
        // Palette rejection avoids walking thousands of ordinary stone/air cells per tree.
        for(int cx=x0>>4;cx<=x1>>4;cx++) for(int cz=z0>>4;cz<=z1>>4;cz++) {
            WorldChunk chunk=world.getChunkManager().getWorldChunk(cx,cz);
            if(chunk==null) return true;
            for(int sy=y0>>4;sy<=y1>>4;sy++) {
                int i=chunk.sectionCoordToIndex(sy);
                if(i<0||i>=chunk.getSectionArray().length) continue;
                ChunkSection section=chunk.getSection(i);
                if(section.isEmpty()||!section.hasAny(s->s.isIn(BlockTags.BEEHIVES))) continue;
                for(int x=Math.max(x0,cx<<4);x<=Math.min(x1,(cx<<4)+15);x++)
                    for(int z=Math.max(z0,cz<<4);z<=Math.min(z1,(cz<<4)+15);z++)
                        for(int y=Math.max(y0,sy<<4);y<=Math.min(y1,(sy<<4)+15);y++)
                            if(section.getBlockState(x&15,y&15,z&15).isIn(BlockTags.BEEHIVES)) return true;
            }
        }
        return false;
    }

    public record Дерево(BlockPos низ, Block порода, List<BlockPos> брёвна, boolean гигант, boolean твоё) {
        public int осталось(ServerWorld мир) {
            int n = 0;
            for (BlockPos б : this.брёвна) {
                if (!мир.getBlockState(б).isOf(this.порода)) continue;
                ++n;
            }
            return n;
        }

        public Box рамка() {
            Box р = new Box(this.низ);
            for (BlockPos б : this.брёвна) {
                р = р.union(new Box(б));
            }
            return р.expand(4.0, 3.0, 4.0);
        }
    }

    public static final class Поиск {
        static final int CELLS_PER_TICK = 8192;
        private static final int SECTIONS_PER_TICK = 48;
        private static final long SOFT_BUDGET_NS = 2_000_000L;
        private final BlockPos центр;
        private final int радиус;
        private final List<ChunkPos> куски = new ArrayList<ChunkPos>();
        private int следующий, sectionIndex, cellIndex;
        private long visitedCells;
        private net.minecraft.registry.RegistryKey<net.minecraft.world.World> dimension;
        private final LongOpenHashSet стволы = new LongOpenHashSet();
        private final List<Дерево> найдено = new ArrayList<Дерево>();
        private final Map<String, Integer> негодные = new TreeMap<String, Integer>();

        public Поиск(BlockPos центр, int радиус) {
            this.центр = центр.toImmutable();
            this.радиус = радиус;
            int к = (радиус >> 4) + 1;
            ChunkPos середина = new ChunkPos(центр);
            for (int dx = -к; dx <= к; ++dx) {
                for (int dz = -к; dz <= к; ++dz) {
                    this.куски.add(new ChunkPos(середина.x + dx, середина.z + dz));
                }
            }
            this.куски.sort(Comparator.comparingDouble(ч -> Math.hypot(ч.getCenterX() - центр.getX(), ч.getCenterZ() - центр.getZ())));
        }

        public boolean шаг(ServerWorld мир) {
            if (dimension == null) dimension = мир.getRegistryKey();
            if (!dimension.equals(мир.getRegistryKey())) {
                // Restart the cursor, never use candidates from a different dimension.
                dimension = мир.getRegistryKey(); следующий=sectionIndex=cellIndex=0;
                стволы.clear(); найдено.clear(); негодные.clear();
            }
            long start = System.nanoTime();
            int cells=0, sections=0;
            while (!готов() && cells < CELLS_PER_TICK && sections < SECTIONS_PER_TICK) {
                ChunkPos pos=куски.get(следующий);
                WorldChunk chunk=мир.getChunkManager().getWorldChunk(pos.x,pos.z);
                if (chunk==null || sectionIndex>=chunk.getSectionArray().length) {
                    следующий++; sectionIndex=cellIndex=0; sections++; continue;
                }
                ChunkSection section=chunk.getSection(sectionIndex);
                if (cellIndex==0 && (section==null || section.isEmpty() || !section.hasAny(Trees::бревно))) {
                    sectionIndex++; sections++; continue;
                }
                if (section==null || section.isEmpty()) { sectionIndex++; cellIndex=0; sections++; continue; }
                int y0=ChunkSectionPos.getBlockCoord(chunk.sectionIndexToCoord(sectionIndex));
                int i=cellIndex++, x=i&15, z=(i>>4)&15, y=i>>8;
                cells++; visitedCells++;
                BlockState state=section.getBlockState(x,y,z);
                boolean inspected=false;
                if (бревно(state)) {
                    BlockPos at=new BlockPos(pos.getStartX()+x,y0+y,pos.getStartZ()+z);
                    long dx=(long)at.getX()-центр.getX(), dz=(long)at.getZ()-центр.getZ();
                    if (dx*dx+dz*dz<=(long)радиус*радиус && !мир.getBlockState(at.down()).isOf(state.getBlock()))
                        inspected=ствол(мир,at);
                }
                if (cellIndex==4096) { cellIndex=0; sectionIndex++; sections++; }
                if (inspected || (cells&127)==0 && System.nanoTime()-start>=SOFT_BUDGET_NS) break;
            }
            return готов();
        }

        public boolean готов() { return следующий >= куски.size(); }
        public List<Дерево> найдено() { return найдено; }
        public String негодные() { return негодные.toString(); }
        public long visitedCells() { return visitedCells; }

        private boolean ствол(ServerWorld мир, BlockPos где) {
            if (this.стволы.contains(где.asLong())) return false;
            StringBuilder почему = new StringBuilder();
            Дерево д = Trees.разглядеть(мир, где, почему);
            if (д == null) {
                this.стволы.add(где.asLong());
                String reason = почему.toString();
                int colon = reason.indexOf(':');
                this.негодные.merge(colon < 0 ? reason : reason.substring(0,colon), 1, Integer::sum);
                return true;
            }
            for (BlockPos б : д.брёвна()) {
                if (мир.getBlockState(б.down()).isOf(д.порода())) continue;
                this.стволы.add(б.asLong());
            }
            this.найдено.add(д);
            return true;
        }
    }
}

