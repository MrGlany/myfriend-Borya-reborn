package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import net.minecraft.world.chunk.ChunkSection;

/** One sliced, reusable scan per idle task. Does not keep live chunks across ticks. */
final class NearbySurvey {
    static final int RADIUS=12, HEIGHT=6, CELL_BUDGET=1024, REFRESH=40;
    private final List<Sights.Thing> blocks = new ArrayList<>();
    // A dense farm must not crowd every other point of interest out of the scan.
    private final List<Sights.Thing> crops = new ArrayList<>();
    private int cropCount;
    private final List<List<Sights.Приметное>> high = samples(), low = samples();
    private final int[] highCount = new int[Sights.Примета.values().length], lowCount=highCount.clone();
    private BlockPos center;
    private World world;
    private int cx,cz,sy,offset,nextRefresh, lastTick=Integer.MIN_VALUE;
    private boolean active;
    private List<Sights.Thing> readyBlocks=List.of();
    private List<Sights.Приметное> readyHigh=List.of(),readyLow=List.of();

    private static List<List<Sights.Приметное>> samples() {
        var result=new ArrayList<List<Sights.Приметное>>();
        for(var kind:Sights.Примета.values()) result.add(new ArrayList<>());
        return result;
    }

    void clear() {
        world=null; center=null; active=false; nextRefresh=0; lastTick=Integer.MIN_VALUE;
        readyBlocks=List.of();readyHigh=List.of();readyLow=List.of();
        resetWorking();
    }

    private void resetWorking() {
        blocks.clear(); crops.clear(); cropCount=0; high.forEach(List::clear);low.forEach(List::clear);
        java.util.Arrays.fill(highCount,0);java.util.Arrays.fill(lowCount,0);
    }

    void tick(Entity who, int age, Random random) {
        if(lastTick==age && world==who.getWorld()) return;
        lastTick=age;
        BlockPos now=who.getBlockPos();
        if(world!=who.getWorld() || center!=null && now.getManhattanDistance(center)>6) {
            clear();lastTick=age;world=who.getWorld();
        }
        if(!active) {
            if(center!=null && age<nextRefresh && now.getManhattanDistance(center)<=2) return;
            resetWorking();
            center=now.toImmutable();world=who.getWorld();
            cx=(center.getX()-RADIUS)>>4;cz=(center.getZ()-RADIUS)>>4;
            sy=Math.max(world.getBottomY(),center.getY()-HEIGHT)>>4;
            offset=0;active=true;
        }
        int minX=center.getX()-RADIUS,maxX=center.getX()+RADIUS,minZ=center.getZ()-RADIUS,maxZ=center.getZ()+RADIUS;
        int minY=Math.max(world.getBottomY(),center.getY()-HEIGHT),maxY=Math.min(world.getTopY()-1,center.getY()+HEIGHT);
        int work=0;
        long start=System.nanoTime();
        while(cx<=maxX>>4 && work<CELL_BUDGET) {
            WorldChunk chunk=world.getChunkManager().getWorldChunk(cx,cz);
            int index=chunk==null?-1:chunk.sectionCoordToIndex(sy);
            ChunkSection section=index<0 || index>=chunk.getSectionArray().length?null:chunk.getSection(index);
            if(section==null||section.isEmpty()||offset==0&&!section.hasAny(s->Sights.примета(s)!=null)) {
                advanceSection(minZ,minY,maxZ,maxY);continue;
            }
            // Scan the intersection, not unused parts of edge sections.
            int x0=Math.max(minX,cx<<4),x1=Math.min(maxX,(cx<<4)+15);
            int y0=Math.max(minY,sy<<4),y1=Math.min(maxY,(sy<<4)+15);
            int z0=Math.max(minZ,cz<<4),z1=Math.min(maxZ,(cz<<4)+15);
            int w=x1-x0+1,d=z1-z0+1,volume=w*d*(y1-y0+1);
            if(offset>=volume){advanceSection(minZ,minY,maxZ,maxY);continue;}
            int i=offset++,x=x0+(i/d)%w,y=y0+i/(w*d),z=z0+i%d;
            BlockState state=section.getBlockState(x&15,y&15,z&15);
            Sights.Примета kind=Sights.примета(state);
            if(state.getBlock() instanceof net.minecraft.block.CropBlock) {
                if(Math.abs(y-center.getY())<=4) {
                    ++cropCount;
                    int slot=crops.size()<32?crops.size():random.nextInt(cropCount);
                    if(slot<32) {
                        var crop=new Sights.Thing(state.getBlock().getName().getString(),new BlockPos(x,y,z),null);
                        if(slot==crops.size()) crops.add(crop); else crops.set(slot,crop);
                    }
                }
            } else if(kind!=null) {
                int k=kind.ordinal();
                sample(high.get(k),++highCount[k],kind,x,y,z,random);
                if(Math.abs(y-center.getY())<=3) sample(low.get(k),++lowCount[k],kind,x,y,z,random);
                if(Math.abs(y-center.getY())<=4 && blocks.size()<256 && Sights.curious(state))
                    blocks.add(new Sights.Thing(state.getBlock().getName().getString(),new BlockPos(x,y,z),null));
            }
            work++;
            if((work&63)==0&&System.nanoTime()-start>=2_000_000L) break;
        }
        if(cx>maxX>>4) {
            readyHigh=flatten(high);readyLow=flatten(low);
            var observations=new ArrayList<Sights.Thing>(crops);
            observations.addAll(blocks);readyBlocks=List.copyOf(observations);
            active=false;nextRefresh=age+REFRESH;
        }
    }

    private void advanceSection(int minZ,int minY,int maxZ,int maxY) {
        offset=0;
        if(++sy>maxY>>4){sy=minY>>4;if(++cz>maxZ>>4){cz=minZ>>4;cx++;}}
    }

    private static void sample(List<Sights.Приметное> list,int count,Sights.Примета kind,int x,int y,int z,Random random) {
        int index=list.size()<12?list.size():random.nextInt(count);
        if(index>=12)return;
        var item=new Sights.Приметное(kind,new BlockPos(x,y,z));
        if(index==list.size())list.add(item);else list.set(index,item);
    }

    private static List<Sights.Приметное> flatten(List<List<Sights.Приметное>> lists) {
        var result=new ArrayList<Sights.Приметное>();
        lists.forEach(result::addAll);return List.copyOf(result);
    }

    private static BlockState state(World world, BlockPos at) {
        WorldChunk chunk=world.getChunkManager().getWorldChunk(at.getX()>>4,at.getZ()>>4);
        return chunk==null?null:chunk.getBlockState(at);
    }

    List<Sights.Приметное> landmarks(Entity who, boolean narrow) {
        if(world!=who.getWorld())return List.of();
        var result=new ArrayList<Sights.Приметное>();
        for(var p:narrow?readyLow:readyHigh) {
            BlockPos at=p.где(); BlockState s=state(world,at);
            if(s!=null && Sights.примета(s)==p.вид() && inRange(who,at,narrow?3:HEIGHT))result.add(p);
        }
        return result;
    }

    List<Sights.Thing> things(Entity who) {
        World level=who.getWorld();
        var result=new ArrayList<Sights.Thing>();
        var entities=level.getEntitiesByClass(MobEntity.class,new Box(who.getBlockPos()).expand(RADIUS,4,RADIUS),
                mob->Sights.живое(mob)&&!net.donila.friend.talk.Lines.издалека(mob));
        entities.sort(java.util.Comparator.comparingDouble(who::squaredDistanceTo));
        for(MobEntity mob:entities) {
            if(result.size()>=256)break;
            result.add(new Sights.Thing(mob.getType().getName().getString(),null,mob));
        }
        if(world!=level)return result;
        for(var p:readyBlocks) {
            if(result.size()>=256)break;
            BlockState s=state(level,p.cell());
            if(s!=null&&Sights.curious(s)&&inRange(who,p.cell(),4))
                result.add(new Sights.Thing(s.getBlock().getName().getString(),p.cell(),null));
        }
        return result;
    }

    private static boolean inRange(Entity who,BlockPos at,int height) {
        BlockPos center=who.getBlockPos();
        return Math.abs(at.getX()-center.getX())<=RADIUS && Math.abs(at.getZ()-center.getZ())<=RADIUS
                && Math.abs(at.getY()-center.getY())<=height;
    }
}
