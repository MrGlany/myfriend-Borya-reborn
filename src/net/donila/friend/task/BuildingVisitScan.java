package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.HomeMarkedBlocksScan;
import net.donila.friend.home.HomePlacesScan;
import net.donila.friend.home.Zones;
import net.minecraft.block.DoorBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Plans Tell's building visit across ticks. Outside candidate distance is tested by local index. */
final class BuildingVisitScan {
    private final ServerWorld world;
    private final Zones.Зона zone;
    private final HomePlacesScan roomScan;
    private final HomeMarkedBlocksScan marks;
    private List<BlockPos> room,blocks;
    private final LongOpenHashSet walls=new LongOpenHashSet(),visited=new LongOpenHashSet();
    private int index,neighbor;
    private double sumX,sumZ,bestDistance=Double.MAX_VALUE,bestFrom=Double.MAX_VALUE;
    private BlockPos best;
    private boolean done;

    BuildingVisitScan(ServerWorld world,Zones.Зона zone,double height) {
        this.world=world;this.zone=zone;
        roomScan=new HomePlacesScan(zone,height);marks=new HomeMarkedBlocksScan(zone);
    }
    boolean valid(BoryaEntity who,Zones.Зона current) {
        return who.getWorld()==world && zone.sameGeometry(current);
    }
    boolean advance(BoryaEntity who,BlockPos player) {
        if(done)return true;
        if(room==null){if(roomScan.advance(world))room=roomScan.result();return false;}
        if(blocks==null){if(marks.advance(world))blocks=marks.result();return false;}
        if(!room.isEmpty()||blocks.isEmpty()){done=true;return true;}
        if(index<blocks.size()) {
            int end=Math.min(blocks.size(),index+256);
            for(;index<end;index++) {
                BlockPos p=blocks.get(index);
                sumX+=p.getX()+0.5;sumZ+=p.getZ()+0.5;
                var chunk=world.getChunkManager().getWorldChunk(p.getX()>>4,p.getZ()>>4);
                if(chunk==null)continue;
                var state=chunk.getBlockState(p);
                if(HomeGuess.мебель(state)||state.getBlock() instanceof DoorBlock||state.getLuminance()>0)continue;
                var shape=state.getCollisionShape(world,p);
                if(!shape.isEmpty()&&shape.getMax(Direction.Axis.Y)>0.5)walls.add(p.asLong());
            }
            return false;
        }
        var columns=Spots.of(world);
        double cx=sumX/blocks.size(),cz=sumZ/blocks.size();
        int total=blocks.size()*49;
        long start=System.nanoTime();
        for(int n=0;n<256&&neighbor<total;n++,neighbor++){
            BlockPos mark=blocks.get(neighbor/49);
            int i=neighbor%49,x=mark.getX()+i/7-3,z=mark.getZ()+i%7-3;
            if(!visited.add(BlockPos.asLong(x,0,z))||!columns.loaded(x,z))continue;
            BlockPos feet=Spots.ground(world,x,z,zone.низ(),3,1,who.getHeight());
            if(feet==null||feet.equals(player)||nearWall(feet))continue;
            double dx=x+0.5-cx,dz=z+0.5-cz,distance=dx*dx+dz*dz,from=feet.getSquaredDistance(who.getBlockPos());
            if(distance<bestDistance-1E-6||distance<bestDistance+1E-6&&(from<bestFrom
                    ||from==bestFrom&&best!=null&&(x<best.getX()||x==best.getX()&&z<best.getZ()))) {
                best=feet;bestDistance=distance;bestFrom=from;
            }
            if(System.nanoTime()-start>=2_000_000L){neighbor++;break;}
        }
        done=neighbor>=total;
        return done;
    }

    private boolean nearWall(BlockPos feet) {
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(int dy=0;dy<=1;dy++)
            if(walls.contains(BlockPos.asLong(feet.getX()+dx,feet.getY()+dy,feet.getZ()+dz)))return true;
        return false;
    }

    List<BlockPos> room(){return room;}
    List<BlockPos> blocks(){return blocks;}
    BlockPos outside(){return best;}
}
