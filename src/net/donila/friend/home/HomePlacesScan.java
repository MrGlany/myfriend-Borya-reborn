package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.move.Terrain;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Bounded room standing-position scan, advanced on the server thread. */
public final class HomePlacesScan {
    static final int LIMIT = 16384, SEED_SLICE = 512, VISIT_SLICE = 128;
    private static final long SOFT_BUDGET = 2_000_000L;
    private final Zones.Зона зона;
    private final double рост;
    private final int x0,x1,z0,z1,верхНог;
    private int sx,sy,sz,seeded,processed;
    private boolean initialized, seedDone, done, дырявая;
    private final LongOpenHashSet ничьи = new LongOpenHashSet(), смотрели = new LongOpenHashSet();
    private final LongArrayFIFOQueue очередь = new LongArrayFIFOQueue();
    private final ArrayList<BlockPos> места = new ArrayList<>(), проходы = new ArrayList<>();
    private final BlockPos.Mutable голова = new BlockPos.Mutable();
    private List<BlockPos> result;

    public HomePlacesScan(Zones.Зона zone, double height) {
        зона=zone; рост=height;
        x0=(int)Math.floor(HomeGuess.мин(zone.x()));x1=(int)Math.ceil(HomeGuess.макс(zone.x()))-1;
        z0=(int)Math.floor(HomeGuess.мин(zone.z()));z1=(int)Math.ceil(HomeGuess.макс(zone.z()))-1;
        верхНог=Math.max(zone.верх()-2,zone.низ());
        sx=x0;sy=zone.низ();sz=z0;
    }

    public boolean advance(ServerWorld level) {
        if(done)return true;
        if(!initialized) {
            double x=0,z=0;
            for(int i=0;i<зона.x().length;i++){x+=зона.x()[i]/зона.x().length;z+=зона.z()[i]/зона.z().length;}
            BlockPos center=BlockPos.ofFloored(x,зона.низ(),z);
            дырявая=level.getChunkManager().getWorldChunk(center.getX()>>4,center.getZ()>>4)!=null && Structures.естьЧасть(level,center);
            initialized=true;
        }
        long start=System.nanoTime();
        if(!seedDone) {
            for(int n=0;n<SEED_SLICE && seeded<LIMIT && sy<=верхНог && x0<=x1 && z0<=z1;n++) {
                int x=sx,y=sy,z=sz;seeded++;
                if(++sz>z1){sz=z0;if(++sx>x1){sx=x0;sy++;}}
                if(HomeGuess.внутри(зона,x+0.5,z+0.5)) {
                    long key=BlockPos.asLong(x,y,z);
                    if(смотрели.add(key))очередь.enqueue(key);
                }
                if(System.nanoTime()-start>=SOFT_BUDGET)break;
            }
            seedDone=seeded>=LIMIT||sy>верхНог||x0>x1||z0>z1;
            return false;
        }
        for(int n=0;n<VISIT_SLICE && !очередь.isEmpty() && processed<LIMIT;n++) {
            processed++;
            visit(level,очередь.dequeueLong());
            if(System.nanoTime()-start>=SOFT_BUDGET)break;
        }
        if(очередь.isEmpty()||processed>=LIMIT){result=List.copyOf(finish());done=true;}
        return done;
    }

    public List<BlockPos> result() {
        if(!done)throw new IllegalStateException("Room scan incomplete");
        return result;
    }

    private void visit(ServerWorld level,long к) {
            int x = BlockPos.unpackLongX(к);
            int y = BlockPos.unpackLongY(к);
            int z = BlockPos.unpackLongZ(к);
            if (level.getChunkManager().getWorldChunk(x >> 4, z >> 4) == null) return;
            голова.set(x, y + 1, z);
            if (!HomeGuess.форма(level, голова).isEmpty()) return;
            boolean подСводом = HomeGuess.свод(level, голова);
            int удары = HomeGuess.окружена(level, зона, голова, ничьи, дырявая && подСводом ? 1 : 0);
            if (удары < 0 && !подСводом) return;
            for (Direction вбок : Direction.Type.HORIZONTAL) {
                int nz;
                int nx = x + вбок.getOffsetX();
                if (!HomeGuess.рядом(зона, (double)nx + 0.5, (double)(nz = z + вбок.getOffsetZ()) + 0.5, 5)) continue;
                for (int ny = Math.max(зона.низ(), y - 1); ny <= Math.min(верхНог, y + 1); ++ny) {
                    long сосед = BlockPos.asLong((int)nx, (int)ny, (int)nz);
                    if (смотрели.size() >= LIMIT || !смотрели.add(сосед)) continue;
                    очередь.enqueue(сосед);
                }
            }
            BlockPos ноги = new BlockPos(x, y, z);
            BlockState state = HomeGuess.блок(level, ноги);
            if (!HomeGuess.встать(level, ноги) || Terrain.wet(state) || !Terrain.standable(level, ноги, рост, state)) return;
            (удары < 0 ? проходы : места).add(ноги);
    }

    private List<BlockPos> finish() {
        if (места.isEmpty() || проходы.isEmpty()) {
            return места;
        }
        int мx0 = Integer.MAX_VALUE;
        int мx1 = Integer.MIN_VALUE;
        int мy0 = Integer.MAX_VALUE;
        int мy1 = Integer.MIN_VALUE;
        int мz0 = Integer.MAX_VALUE;
        int мz1 = Integer.MIN_VALUE;
        for (BlockPos p : места) {
            мx0 = Math.min(мx0, p.getX());
            мx1 = Math.max(мx1, p.getX());
            мy0 = Math.min(мy0, p.getY());
            мy1 = Math.max(мy1, p.getY());
            мz0 = Math.min(мz0, p.getZ());
            мz1 = Math.max(мz1, p.getZ());
        }
        for (BlockPos p : проходы) {
            if (p.getX() < мx0 || p.getX() > мx1 || p.getY() < мy0 || p.getY() > мy1 || p.getZ() < мz0 || p.getZ() > мz1) continue;
            места.add(p);
        }
        return места;
    }
}
