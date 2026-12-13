package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Bounded physical approach shared by gardening and animal husbandry. */
final class FarmApproach {
    private static final double REACH_SQ = 9.0;
    private static final double PLACE_REACH_SQ = 4.5 * 4.5;
    private static final int TIMEOUT = 240;
    private final int timeout;
    private static final float BODY_TURN_STEP = 12.0f;
    private static final float HEAD_TURN_STEP = 18.0f;
    private static final float ACTION_ANGLE = 12.0f;
    private static final int MAX_APPROACHES = 6;
    private final Посылка route = new Посылка();
    private int started;
    private int nextPlan;
    private int aimTicks;
    private int settleVariation;
    private Vec3d gaze;
    private final java.util.Set<BlockPos> attempted = new java.util.HashSet<>();
    private boolean impossible;
    private BlockPos treeBase;
    private int treeHeight;
    private Pillar treePillar;
    private ServerWorld pillarWorld;
    private BlockPos treeProject;
    private boolean blueprintDescending;
    private boolean blueprintLanding;

    FarmApproach() { this(TIMEOUT); }
    FarmApproach(int timeout) { this.timeout = timeout; }

    static boolean reachable(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit) {
        return reachable(who,world,target,allowedHit,REACH_SQ);
    }

    private static boolean reachable(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit,double reachSq) {
        return who.isAlive() && who.getWorld() == world && !who.isTouchingWater()
                && WorldAccess.available(world, BlockPos.ofFloored(target))
                && visible(who, world, who.getEyePos(), target, allowedHit,reachSq);
    }

    private static boolean visible(BoryaEntity who, ServerWorld world, Vec3d eye, Vec3d target, BlockPos allowedHit,double reachSq) {
        if (eye.squaredDistanceTo(target) > reachSq) return false;
        var hit = world.raycast(new RaycastContext(eye, target, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, who));
        return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(allowedHit);
    }

    void begin(BoryaEntity who) {
        stop(who);
        started = who.age;
        nextPlan = who.age;
        attempted.clear();
        impossible = false;
    }

    boolean expired(BoryaEntity who) {
        return impossible || who.age - started >= timeout;
    }

    boolean ready(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit,
                  Vec3d second, BlockPos secondHit) {
        return ready(who, world, target, allowedHit, second, secondHit, null, 6,REACH_SQ);
    }

    /** Stand outside a volume that will be filled or lose its supporting block. */
    boolean readyOutside(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit, Box avoid) {
        return readyOutside(who,world,target,allowedHit,avoid,6);
    }

    boolean readyOutside(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit, Box avoid, int settleTicks) {
        return ready(who, world, target, allowedHit, null, null, avoid, settleTicks,REACH_SQ);
    }

    /** Woodcutting has the normal player reach and may use a real raised work spot.
     * Do not choose a floating vine as a standing platform. */
    boolean readyTree(BoryaEntity who,ServerWorld world,BlockPos log,BlockPos projectCenter) {
        treeProject=projectCenter;
        if(treePillar!=null&&treeBase==null) {
            if(!who.isOnGround())return false;
            if(!treePillar.treeTop(who,world)){impossible=true;return false;}
            int height=treePillarHeight(who,world,log,projectCenter);
            if(height<0){impossible=true;return false;}
            if(height>treePillar.блоки.size()) {
                if(!treePillar.extendTree(who,world,height)){impossible=true;return false;}
                treeBase=treePillar.низ;
            }
        }
        if(treeBase!=null) {
            if(treePillar==null) {
                if(!who.isOnGround()||!who.getBlockPos().equals(treeBase)) {
                    if(!route.идёт(who)&&who.age-nextPlan>=0) {
                        attempted.add(treeBase);treeBase=null;nextPlan=who.age;
                    }
                    return false;
                }
                if(route.идёт(who))who.stop();
                route.сброс();
                treePillar=Pillar.forTree(who,world,treeBase,treeHeight,projectCenter);
                pillarWorld=world;
                if(treePillar==null){treeBase=null;impossible=true;return false;}
                net.donila.friend.McFriend.LOGGER.info("Боря: стройка — поднимаюсь столбом {} блоков у {}",treeHeight,treeBase.toShortString());
            }
            if(!treePillar.готов()) {
                if(!treePillar.строить(who,world)){impossible=true;treeBase=null;}
                return false;
            }
            if(!who.isOnGround())return false;
            treeBase=null;
        }
        if(treePillar!=null && (!treePillar.treeTop(who,world)
                ||!treeVisible(who,world,who.getEyePos(),Vec3d.ofCenter(log),log))) {impossible=true;return false;}
        return ready(who,world,Vec3d.ofCenter(log),log,null,null,new Box(log).stretch(0,1,0),6,PLACE_REACH_SQ,true);
    }

    boolean hasTreePillar(){return treePillar!=null;}

    /** Find a work height on the same confirmed column. Do not descend for
     * another log that can be cut here or reached by a few more jumps. */
    int treePillarHeight(BoryaEntity who,ServerWorld world,BlockPos log,BlockPos projectCenter) {
        if(treePillar==null||pillarWorld!=world||!treePillar.treeTop(who,world))return -1;
        int now=treePillar.блоки.size();
        double eyeHeight=who.getEyeY()-who.getY();
        for(int height=now;height<=Math.min(12,now+Pillar.treeStock(who));height++){
            BlockPos feet=treePillar.низ.up(height);
            if(height>now&&!ConstructionMaterialSearch.treeWorkCell(who,world,projectCenter,feet.up(2)))break;
            if(height>now&&!ConstructionMaterialSearch.treeWorkCell(who,world,projectCenter,feet.up()))break;
            if(height>now&&!ConstructionMaterialSearch.treeWorkCell(who,world,projectCenter,feet))break;
            Vec3d standing=Vec3d.ofBottomCenter(feet);
            if(who.getBoundingBox().offset(standing.x-who.getX(),standing.y-who.getY(),standing.z-who.getZ())
                    .intersects(new Box(log).stretch(0,1,0)))continue;
            if(treeVisible(who,world,standing.add(0,eyeHeight,0),Vec3d.ofCenter(log),log))return height;
        }
        return -1;
    }

    /** Finish a real temporary column before leaving this tree or supply phase. */
    boolean finishTree(BoryaEntity who,ServerWorld world) {
        if(treePillar==null)return true;
        if(pillarWorld!=world){treePillar=null;pillarWorld=null;return true;}
        if(!treePillar.разобрать(who,world))return false;
        treePillar=null;pillarWorld=null;return true;
    }

    static boolean treeStanding(ServerWorld world,BlockPos feet,double height) {
        return dryStanding(world,feet,height)&&Terrain.supported(world,feet);
    }

    /** Natural canopy and trunk are not grounded work spots. A vine over a
     * real floor is OK; climbing routes remain available to other tasks. */
    static boolean treeGround(ServerWorld world,BlockPos feet,double height) {
        if(!treeStanding(world,feet,height))return false;
        var support=world.getBlockState(Terrain.support(world,feet));
        return !support.isIn(net.minecraft.registry.tag.BlockTags.LEAVES)
                &&!support.isIn(net.minecraft.registry.tag.BlockTags.LOGS)
                &&!Terrain.climbable(support);
    }

    private boolean treeWorkStanding(BoryaEntity who,ServerWorld world) {
        return who.isOnGround()&&(treePillar!=null?treePillar.treeTop(who,world)
                :treeGround(world,who.getBlockPos(),who.getHeight()));
    }

    /** A bounded clear column for the existing physical Pillar worker. */
    static BlockPos treeColumnBase(BoryaEntity who,ServerWorld world,BlockPos feet,BlockPos log,BlockPos projectCenter) {
        if(Math.abs(feet.getX()-log.getX())>2||Math.abs(feet.getZ()-log.getZ())>2
                ||feet.getX()==log.getX()&&feet.getZ()==log.getZ())return null;
        int depth=0;
        for(BlockPos cell=feet;depth<=12;cell=cell.down(),depth++) {
            if(!WorldAccess.available(world,cell)||!WorldAccess.available(world,cell.up())
                    ||!WorldAccess.available(world,cell.down()))return null;
            if(!ConstructionMaterialSearch.treeWorkCell(who,world,projectCenter,cell)
                    ||!ConstructionMaterialSearch.treeWorkCell(who,world,projectCenter,cell.up())
                    ||!ConstructionMaterialSearch.treeWorkCell(who,world,projectCenter,cell.up(2)))return null;
            if(treeStanding(world,cell,who.getHeight()))return depth>0&&treeGround(world,cell,who.getHeight())&&Pillar.treeStock(who)>=depth?cell.toImmutable():null;
        }
        return null;
    }

    // Place through the open top of a cell, rather than looking through its side wall.
    // Vanilla-like block interaction range; other farm actions retain their short reach.
    private static boolean treeVisible(BoryaEntity who,ServerWorld world,Vec3d eye,Vec3d target,BlockPos log) {
        if(eye.squaredDistanceTo(target)>PLACE_REACH_SQ)return false;
        var hit=world.raycast(new RaycastContext(eye,target,RaycastContext.ShapeType.OUTLINE,RaycastContext.FluidHandling.NONE,who));
        if(hit.getType()==HitResult.Type.MISS||hit.getBlockPos().equals(log))return true;
        BlockPos pos=hit.getBlockPos();
        if(!WorldAccess.available(world,pos)||eye.squaredDistanceTo(Vec3d.ofCenter(pos))>PLACE_REACH_SQ
                ||net.donila.friend.home.Placed.of(world).есть(pos))return false;
        var state=world.getBlockState(pos);
        return (state.isOf(net.minecraft.block.Blocks.VINE)||state.isIn(net.minecraft.registry.tag.BlockTags.LEAVES))
                &&WorldAccess.autonomous(who,world,pos,WorldAccess.Action.BREAK);
    }

    private static Vec3d placementPoint(BoryaEntity who,ServerWorld world,BlockPos pos) {
        Vec3d center=Vec3d.ofCenter(pos);
        Vec3d top=center.add(0,0.49,0);
        if(reachable(who,world,top,pos,PLACE_REACH_SQ)) return top;
        if(reachable(who,world,center,pos,PLACE_REACH_SQ)) return center;
        for(var dir:net.minecraft.util.math.Direction.Type.HORIZONTAL) {
            Vec3d side=center.add(dir.getOffsetX()*0.49,0,dir.getOffsetZ()*0.49);
            if(reachable(who,world,side,pos,PLACE_REACH_SQ)) return side;
        }
        return world.getBlockState(pos.up()).isAir()?top:center;
    }

    static boolean reachablePlacement(BoryaEntity who,ServerWorld world,BlockPos pos) {
        return reachable(who,world,placementPoint(who,world,pos),pos,PLACE_REACH_SQ);
    }

    boolean readyPlacement(BoryaEntity who,ServerWorld world,BlockPos pos,int settleTicks) {
        return ready(who,world,placementPoint(who,world,pos),pos,null,null,new Box(pos),settleTicks,PLACE_REACH_SQ);
    }

    /** Blueprint work uses the shared route, aim and physical pillar worker.
     * Never choose a high wall as a route destination from the floor. */
    boolean readyBlueprintPlacement(BoryaEntity who,ServerWorld world,BlockPos pos,
            net.donila.friend.build.Чертёж.Элемент element,net.donila.friend.build.Проект project,int settleTicks) {
        Box avoid=new Box(pos);
        if(element.состояние().getBlock() instanceof net.minecraft.block.DoorBlock)avoid=avoid.stretch(0,1,0);
        if(blueprintDescending||blueprintLanding) {
            finishBlueprint(who,world);
            return false;
        }
        if(treeBase!=null) {
            if(treePillar==null) {
                if(!who.isOnGround()||!who.getBlockPos().equals(treeBase)) {
                    if(!route.идёт(who)&&who.age-nextPlan>=0) {
                        attempted.add(treeBase);treeBase=null;nextPlan=who.age;
                    }
                    return false;
                }
                if(route.идёт(who))who.stop();
                route.сброс();
                treePillar=Pillar.forBlueprint(who,world,treeBase,treeHeight,project);
                pillarWorld=world;
                if(treePillar==null){attempted.add(treeBase);treeBase=null;return false;}
                net.donila.friend.McFriend.LOGGER.info("Боря: стройка — временная опора {} блоков у {}",treeHeight,treeBase.toShortString());
            }
            if(!treePillar.готов()) {
                if(!treePillar.строить(who,world)){attempted.add(treeBase);treeBase=null;blueprintDescending=true;}
                return false;
            }
            if(!who.isOnGround())return false;
            treeBase=null;
        }
        var aim=BlueprintWork.aim(who,world,who.getEyePos(),pos,element);
        boolean stable=who.isOnGround()&&(treePillar==null||treePillar.treeTop(who,world));
        if(stable&&!who.getBoundingBox().intersects(avoid)&&aim!=null) {
            if(route.идёт(who))who.stop();
            route.сброс();
            if(gaze==null||gaze.squaredDistanceTo(aim.point())>0.01) {
                aimTicks=0;settleVariation=who.getRandom().nextInt(4);
            }
            gaze=aim.point();
            Gaze.глазами(who,gaze);
            who.eyes().workAction(gaze,gaze.y<who.getY()+0.5);
            if(!faceAction(who,gaze)||!BlueprintWork.looking(who,world,aim)){aimTicks=0;return false;}
            return ++aimTicks>=settleTicks+settleVariation;
        }
        aimTicks=0;
        if(treePillar!=null) {
            if(treePillar.treeTop(who,world)) {
                int now=treePillar.блоки.size();
                double eyeHeight=who.getEyeY()-who.getY();
                for(int height=now+1;height<=6;height++){
                    Vec3d standing=Vec3d.ofBottomCenter(treePillar.низ.up(height));
                    if(who.getBoundingBox().offset(standing.x-who.getX(),standing.y-who.getY(),standing.z-who.getZ()).intersects(avoid))continue;
                    if(BlueprintWork.aim(who,world,standing.add(0,eyeHeight,0),pos,element)==null)continue;
                    if(treePillar.extendBlueprint(who,world,height,project)){
                        treeBase=treePillar.низ;
                        return false;
                    }
                    break;
                }
            }
            attempted.add(treePillar.низ);
            blueprintDescending=true;
            finishBlueprint(who,world);
            return false;
        }
        if(who.age-nextPlan<0||route.идёт(who)||expired(who))return false;
        if(attempted.size()>=MAX_APPROACHES){impossible=true;return false;}
        nextPlan=who.age+20;
        BlockPos best=null;double score=Double.MAX_VALUE;
        double eyeHeight=who.getEyeY()-who.getY();
        // Prefer normal walkable work cells, including below the target.
        for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)for(int dy=-5;dy<=1;dy++) {
            BlockPos feet=pos.add(dx,dy,dz);
            if(feet.getY()>who.getBlockY()+1||attempted.contains(feet)||!treeStanding(world,feet,who.getHeight()))continue;
            Vec3d standing=standingPosition(world,feet);
            double cost=who.getPos().squaredDistanceTo(standing);
            if(cost<0.25||cost>=score||who.getBoundingBox().offset(standing.x-who.getX(),standing.y-who.getY(),standing.z-who.getZ()).intersects(avoid))continue;
            if(BlueprintWork.aim(who,world,standing.add(0,eyeHeight,0),pos,element)==null)continue;
            best=feet;score=cost;
        }
        // Build a real column from a reachable low base outside the entire
        // footprint, including future roof cells. Never route into empty sky.
        if(best==null) {
            int stock=Math.min(6,Pillar.scaffoldStock(who)-1);
            for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)for(int dy=-6;dy<=0;dy++) {
                BlockPos base=pos.add(dx,dy,dz);
                if(base.getY()>who.getBlockY()+1||attempted.contains(base)||!treeGround(world,base,who.getHeight()))continue;
                for(int height=1;height<=stock;height++) {
                    if(!BlueprintWork.column(who,world,project,base,height))break;
                    Vec3d standing=Vec3d.ofBottomCenter(base.up(height));
                    double cost=who.getPos().squaredDistanceTo(Vec3d.ofBottomCenter(base))+4.0*height;
                    if(cost>=score||who.getBoundingBox().offset(standing.x-who.getX(),standing.y-who.getY(),standing.z-who.getZ()).intersects(avoid))continue;
                    if(BlueprintWork.aim(who,world,standing.add(0,eyeHeight,0),pos,element)==null)continue;
                    best=base;score=cost;treeHeight=height;
                }
            }
            if(best!=null) {
                treeBase=best;nextPlan=who.age+40;
                if(!who.getBlockPos().equals(best)||!who.isOnGround())route.exact(who,best,standingPosition(world,best),1.0);
                return false;
            }
        }
        if(best==null){impossible=true;return false;}
        attempted.add(best.toImmutable());
        who.eyes().clearWork(who.tasks().current());
        route.exact(who,best,standingPosition(world,best),1.0);
        return false;
    }

    boolean finishBlueprint(BoryaEntity who,ServerWorld world) {
        treeBase=null;
        if(treePillar!=null){
            blueprintDescending=true;
            if(!finishTree(who,world))return false;
            blueprintDescending=false;blueprintLanding=true;
        }
        if(blueprintLanding&&!who.isOnGround())return false;
        blueprintLanding=false;
        return true;
    }

    private boolean ready(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit,
                          Vec3d second, BlockPos secondHit, Box avoid, int settleTicks,double reachSq) {
        return ready(who,world,target,allowedHit,second,secondHit,avoid,settleTicks,reachSq,false);
    }

    private boolean ready(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit,
                          Vec3d second, BlockPos secondHit, Box avoid, int settleTicks,double reachSq,boolean tree) {
        if ((!tree||treeWorkStanding(who,world))
                && (avoid == null || !who.getBoundingBox().intersects(avoid))
                && (tree?treeVisible(who,world,who.getEyePos(),target,allowedHit):reachable(who, world, target, allowedHit,reachSq))
                && (second == null || reachable(who, world, second, secondHit,reachSq))) {
            if (route.идёт(who)) who.stop();
            route.сброс();
            if (gaze==null || gaze.squaredDistanceTo(target)>0.25) {
                aimTicks=0;
                settleVariation=who.getRandom().nextInt(4);
            }
            gaze = target;
            Gaze.глазами(who, target);
            who.eyes().workAction(target, second == null && allowedHit != null);
            if (!faceAction(who, target)) {
                aimTicks = 0;
                return false;
            }
            return ++aimTicks >= settleTicks + settleVariation;
        }
        aimTicks = 0;
        if (who.age - nextPlan < 0 || route.идёт(who) || expired(who)) return false;
        if (attempted.size() >= MAX_APPROACHES) {
            impossible = true;
            return false;
        }
        nextPlan = who.age + 20;
        Vec3d center = second == null ? target : target.add(second).multiply(0.5);
        BlockPos origin = BlockPos.ofFloored(center);
        BlockPos best = null;
        double score = Double.MAX_VALUE;
        double eyeHeight = who.getEyeY() - who.getY();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            for (int dy = tree?-5:-1; dy <= (tree?1:reachSq>REACH_SQ ? 4 : 1); dy++) {
                BlockPos feet = origin.add(dx, dy, dz);
                if (!WorldAccess.available(world, feet) || !WorldAccess.available(world, feet.down())
                        || !(tree?treeGround(world,feet,who.getHeight()):dryStanding(world, feet, who.getHeight()))) continue;
                if (attempted.contains(feet)) continue;
                Vec3d standing = standingPosition(world, feet);
                if (avoid != null && who.getBoundingBox().offset(standing.x-who.getX(),
                        standing.y-who.getY(), standing.z-who.getZ()).intersects(avoid)) continue;
                double cost = who.getPos().squaredDistanceTo(standing);
                if (cost < 0.25) continue; // Already here and actual eye cannot reach: do not request a zero-step route.
                Vec3d eye = standing.add(0, eyeHeight, 0);
                if (!(tree?treeVisible(who,world,eye,target,allowedHit):visible(who, world, eye, target, allowedHit,reachSq))
                        || second != null && !visible(who, world, eye, second, secondHit,reachSq)) continue;
                if (world.getBlockState(feet).getBlock() instanceof FarmlandBlock
                        || world.getBlockState(feet.down()).getBlock() instanceof FarmlandBlock) cost += 6.0;
                if (cost < score) { best = feet; score = cost; }
            }
        }
        if(best==null&&tree) {
            // No existing perch: walk to the grounded base, then use the
            // existing physical Pillar worker. Never route to empty sky.
            for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++)for(int dy=-4;dy<=-1;dy++) {
                BlockPos feet=origin.add(dx,dy,dz);
                BlockPos base=treeColumnBase(who,world,feet,origin,treeProject);
                if(base==null||attempted.contains(base))continue;
                Vec3d standing=standingPosition(world,feet);
                if(avoid!=null&&who.getBoundingBox().offset(standing.x-who.getX(),standing.y-who.getY(),standing.z-who.getZ()).intersects(avoid))continue;
                if(!treeVisible(who,world,standing.add(0,eyeHeight,0),target,allowedHit))continue;
                double cost=who.getPos().squaredDistanceTo(standing);
                if(cost<score){best=base;score=cost;treeHeight=feet.getY()-base.getY();}
            }
            if(best!=null) {
                treeBase=best;
                nextPlan=who.age+40;
                if(!who.getBlockPos().equals(best)||!who.isOnGround())
                    route.exact(who,best,standingPosition(world,best),1.0);
                return false;
            }
        }
        if (best == null) {
            impossible = true;
            return false;
        }
        attempted.add(best.toImmutable());
        // A new physical approach invalidates the previous work pose.
        who.eyes().clearWork(who.tasks().current());
        route.exact(who, best, standingPosition(world, best), 1.0);
        return false;
    }

    /** Turn the whole companion toward the physical action, not merely its pupils.
     * Each call advances at most one bounded step; the action waits for alignment. */
    static boolean faceAction(BoryaEntity who, Vec3d target) {
        double dx = target.x - who.getX();
        double dz = target.z - who.getZ();
        who.getLookControl().lookAt(target.x, target.y, target.z);
        float pitch = net.donila.friend.face.Eyes.workPitch(who.getEyePos(), target);
        who.setPitch(turnToward(who.getPitch(), pitch, HEAD_TURN_STEP));
        boolean pitchReady = Math.abs(pitch-who.getPitch()) <= ACTION_ANGLE;
        if (dx * dx + dz * dz < 1.0E-4) return pitchReady;
        float desired = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float body = turnToward(who.bodyYaw, desired, BODY_TURN_STEP);
        who.setBodyYaw(body);
        who.setYaw(body);
        who.setHeadYaw(turnToward(who.getHeadYaw(), desired, HEAD_TURN_STEP));
        return pitchReady && Math.abs(MathHelper.wrapDegrees(desired - who.bodyYaw)) <= ACTION_ANGLE
                && Math.abs(MathHelper.wrapDegrees(desired - who.getHeadYaw())) <= ACTION_ANGLE;
    }

    private static float turnToward(float current, float desired, float step) {
        return current + MathHelper.clamp(MathHelper.wrapDegrees(desired - current), -step, step);
    }

    static boolean dryStanding(ServerWorld world, BlockPos feet, double height) {
        return WorldAccess.available(world, feet) && WorldAccess.available(world, feet.up())
                && !Terrain.wet(world, feet) && !Terrain.wet(world, feet.up())
                && !Terrain.burning(world, feet) && Terrain.standable(world, feet, height);
    }

    static Vec3d standingPosition(ServerWorld world, BlockPos feet) {
        return new Vec3d(feet.getX()+0.5, Terrain.footHeight(world, feet), feet.getZ()+0.5);
    }

    void stop(BoryaEntity who) {
        treeBase=null;treeHeight=0;
        if(treePillar!=null)treePillar.suspendTreeJump();
        if (route.идёт(who)) who.stop();
        route.сброс();
        Gaze.отпустить(who, gaze);
        gaze = null;
        aimTicks = 0;
    }
}
