package net.donila.friend.home;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Finds the original first 4096 marked blocks in Y/X/Z order without walking empty volume. */
public final class HomeMarkedBlocksScan {
    private static final int LIMIT=4096, SLICE=512;
    private static final Comparator<BlockPos> ORDER=Comparator.comparingInt(BlockPos::getY).thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ);
    private final Zones.Зона zone;
    private final int minX,maxX,minZ,maxZ;
    private int cx,cz,index;
    private long[] snapshot;
    private final PriorityQueue<BlockPos> selected=new PriorityQueue<>(ORDER.reversed());
    private boolean done;

    public HomeMarkedBlocksScan(Zones.Зона zone) {
        this.zone=zone;
        minX=(int)Math.floor(HomeGuess.мин(zone.x()));maxX=(int)Math.ceil(HomeGuess.макс(zone.x()))-1;
        minZ=(int)Math.floor(HomeGuess.мин(zone.z()));maxZ=(int)Math.ceil(HomeGuess.макс(zone.z()))-1;
        cx=minX>>4;cz=minZ>>4;
    }

    public boolean advance(ServerWorld world) {
        if(done)return true;
        if(cx>maxX>>4||minX>maxX||minZ>maxZ){done=true;return true;}
        Placed marks=Placed.of(world);
        if(snapshot==null){snapshot=marks.snapshotChunk(cx,cz);index=0;}
        int limit=Math.min(snapshot.length,index+SLICE);
        for(;index<limit;index++) {
            BlockPos p=BlockPos.fromLong(snapshot[index]);
            if(p.getY()<zone.низ()||p.getY()>=zone.верх()||p.getX()<minX||p.getX()>maxX||p.getZ()<minZ||p.getZ()>maxZ
                    ||!HomeGuess.внутри(zone,p.getX()+0.5,p.getZ()+0.5)||!marks.есть(p))continue;
            if(selected.size()<LIMIT)selected.add(p);
            else if(ORDER.compare(p,selected.peek())<0){selected.poll();selected.add(p);}
        }
        if(index>=snapshot.length){snapshot=null;if(++cz>maxZ>>4){cz=minZ>>4;cx++;}}
        done=cx>maxX>>4;
        return done;
    }

    public List<BlockPos> result() {
        if(!done)throw new IllegalStateException("Building mark scan incomplete");
        List<BlockPos> result=new ArrayList<>(selected);result.sort(ORDER);return List.copyOf(result);
    }
}
