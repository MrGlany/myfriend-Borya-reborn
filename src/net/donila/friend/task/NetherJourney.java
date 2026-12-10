package net.donila.friend.task;

import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.ModEntities;
import net.donila.friend.McFriend;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;

/** The portal phase of the existing Follow task. No separate scheduler or blind teleport. */
public final class NetherJourney {
    private ServerWorld source, destination;
    private BlockPos portal;
    private Vec3d exit;
    private UUID owner;
    private long expires, nextAttempt;
    private boolean confirmed;
    private BlockPos approach;
    private boolean threshold;
    private boolean afraid, fearSpoken;
    private static final int TIMEOUT = 600;

    private TeleportTarget authorized;

    static boolean pair(World from, World to) {
        return from.getRegistryKey().equals(World.OVERWORLD) && to.getRegistryKey().equals(World.NETHER)
            || from.getRegistryKey().equals(World.NETHER) && to.getRegistryKey().equals(World.OVERWORLD);
    }
    public static boolean allowedTask(Task task) {
        return task instanceof Follow || task instanceof Fallen || task instanceof Faint
            || task instanceof Fight || task instanceof Foe || task instanceof Тушится
            || task instanceof Поесть || task instanceof ПроситКусочек || task instanceof Pickup
            || task instanceof Вернуть || task instanceof Получил || task instanceof ДержитЦенное
            || task instanceof ДержитРыбу || task instanceof NothingToDo || task instanceof Оффлайн
            || task instanceof Ashore || task instanceof Boom || task instanceof Grumble
            || task instanceof Fear || task instanceof Tell || task instanceof ЗаПодарком || task instanceof Инструмент;
    }
    private static boolean eligible(BoryaEntity who) {
        return who.isAlive() && !who.погиб() && !who.вОбмороке() && !who.isSleeping()
            && !who.ordered() && !who.fleeing() && !who.выбирается()
            && !who.isOnFire() && !who.isInLava() && !who.hasVehicle() && !who.hasPassengers()
            && who.нораОткрыть().isEmpty() && !who.кровать().несёт() && who.стройки().первый() == null
            && !who.заказДобычи().активен() && !who.свояШахта().вПоходе()
            && who.switched("ходить за мной") && who.хозяин() != null;
    }
    public static boolean mayEnter(BoryaEntity who) {
        return who.getWorld().getRegistryKey().equals(World.NETHER)
                || net.donila.friend.skills.BoryaSkills.netherTravel(who.хозяин());
    }

    /** Read actual contact, not a random lit portal somewhere nearby. */
    private static BlockPos touchingPortal(ServerWorld world, Entity entity) {
        Box box = entity.getBoundingBox();
        for (BlockPos p : BlockPos.iterate(BlockPos.ofFloored(box.minX,box.minY,box.minZ),
                BlockPos.ofFloored(box.maxX,box.maxY,box.maxZ))) {
            if (loaded(world,p) && world.getBlockState(p).isOf(Blocks.NETHER_PORTAL) && box.intersects(new Box(p)))
                return bottom(world,p);
        }
        return null;
    }
    private static BlockPos bottom(ServerWorld world, BlockPos p) {
        p=p.toImmutable();
        for(int i=0;i<21 && loaded(world,p.down()) && world.getBlockState(p.down()).isOf(Blocks.NETHER_PORTAL);i++) p=p.down();
        return p;
    }
    public void prepare(BoryaEntity who) {
        if (confirmed || !(who.getWorld() instanceof ServerWorld world) || !eligible(who)) return;
        if (!world.getRegistryKey().equals(World.OVERWORLD) && !world.getRegistryKey().equals(World.NETHER)) return;
        var player=world.getServer().getPlayerManager().getPlayer(who.хозяин());
        if(player==null || player.getWorld()!=world || player.isSpectator() || !player.isAlive() || who.squaredDistanceTo(player)>1024) return;
        BlockPos p=touchingPortal(world,player);
        if(p==null) return;
        if(source!=world || !p.equals(portal)) { clear(); source=world; portal=p; owner=player.getUuid(); }
        expires=world.getTime()+TIMEOUT;
        afraid=!mayEnter(who);
    }
    public static void capture(ServerWorld source, ServerPlayerEntity player, BlockPos portal, TeleportTarget target) {
        if (!pair(source,target.world()) || !source.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)
                || player.isSpectator() || !player.isAlive()) return;
        for (BoryaEntity who : source.getEntitiesByType(ModEntities.BORYA,
                b -> player.getUuid().equals(b.хозяин()) && eligible(b) && b.squaredDistanceTo(player) <= 1024)) {
            NetherJourney j = who.другойМир().netherJourney();
            BlockPos p=bottom(source,portal);
            if(j.source!=source || !p.equals(j.portal)) j.clear();
            j.source = source; j.destination = target.world(); j.portal = p;
            j.exit = target.pos(); j.owner = player.getUuid(); j.expires = source.getTime()+TIMEOUT;
            j.nextAttempt = 0; j.confirmed = false; j.afraid=!mayEnter(who);
        }
    }
    public void confirm(BoryaEntity who, ServerPlayerEntity player, ServerWorld from, ServerWorld to) {
        if (source == null) return;
        if (who.getWorld() != source || from != source || to != destination || !player.getUuid().equals(owner)
                || exit == null) { clear(); return; }
        if (afraid || !mayEnter(who)) {
            player.sendMessage(net.minecraft.text.Text.translatable("mcfriend.nether.afraid").formatted(net.minecraft.util.Formatting.GOLD),false);
            who.flip("ходить за мной",false);
            if(who.tasks().current() instanceof Follow) who.tasks().прервать(who,"боится портала");
            clear();
            return;
        }
        // Use the actual arrival position, including vanilla/mod portal adjustment.
        exit=player.getPos();
        confirmed = true;
        who.другойМир().cancelLegacyReturn(who);
    }
    public boolean active(BoryaEntity who) {
        if (source == null) return false;
        var player = source.getServer().getPlayerManager().getPlayer(owner);
        if (who.getWorld() != source || source.getTime() > expires || !eligible(who)
                || !owner.equals(who.хозяин()) || player == null || !player.isAlive() || player.isSpectator()
                || (confirmed ? player.getWorld()!=destination : player.getWorld()!=source || touchingPortal(source,player)==null)
                || !loaded(source,portal)
                || !source.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) {
            clear(); return false;
        }
        return true;
    }
    public void clear() {
        source = null; destination = null; portal = null; exit = null; owner = null;
        confirmed = false; authorized = null; nextAttempt = 0;
        approach=null; threshold=false; afraid=false; fearSpoken=false;
    }
    public boolean authorizes(TeleportTarget target) { return authorized != null && authorized == target; }
    public boolean authorizesWorld(World world) { return authorized != null && authorized.world() == world; }
    public boolean enteringNether() { return authorized != null && authorized.world().getRegistryKey().equals(World.NETHER); }

    public void tick(BoryaEntity who) {
        if (!active(who)) return;
        Vec3d centre=Vec3d.ofBottomCenter(portal);
        if(approach==null || !safe(source,approach,who.getWidth(),who.getHeight(),who,Heat.of(source))) {
            // Search dry threshold cells at the portal's foot, not its upper centre.
            approach=approachCell(source,portal,who);
        }
        boolean inside=touchingPortal(source,who)!=null && who.getPos().subtract(centre).horizontalLengthSquared()<0.36
                && Math.abs(who.getY()-centre.y)<0.8;
        if(!inside && (approach==null || who.getPos().squaredDistanceTo(Vec3d.ofBottomCenter(approach))>1.0)) {
            threshold=false;
            if(source.getTime()>=nextAttempt) {
                nextAttempt=source.getTime()+40;
                if(approach!=null) who.WalkTo(approach);
            }
            return;
        }
        if(!threshold) { who.stop(); threshold=true; }
        if(afraid) {
            if(!fearSpoken) fearSpoken=net.donila.friend.talk.Remark.сказать(who,McFriend.id("nether_portal_fear"),null);
            return;
        }
        // Portal blocks are excluded from normal pathfinding. Walk the last block
        // using ordinary collision-aware movement instead of requesting the same route.
        if(!inside) {
            if(portalFloorSafe(source,portal,who)) {
                who.getMoveControl().moveTo(centre.x,centre.y,centre.z,0.7);
            }
            return;
        }
        if(!confirmed || source.getTime()<nextAttempt) return;
        nextAttempt=source.getTime()+10;
        var player=source.getServer().getPlayerManager().getPlayer(owner);
        if(player==null) return;
        // Remain tied to the actual portal exit, never chase a remote player via teleport.
        BlockPos feet=landing(destination,exit,who.getWidth(),who.getHeight(),who,4,0.0);
        if(feet==null) return;
        who.stop();
        authorized = new TeleportTarget(destination, Vec3d.ofBottomCenter(feet), Vec3d.ZERO,
                player.getYaw(), 0, TeleportTarget.NO_OP);
        try {
            Entity result = who.teleportTo(authorized);
            if (result instanceof BoryaEntity arrived && arrived.getWorld() == destination) {
                arrived.portalArrived();
                McFriend.LOGGER.info("Боря: прошёл через портал в {}", destination.getRegistryKey().getValue());
            }
        } finally { clear(); }
    }

    private static BlockPos approachCell(ServerWorld world, BlockPos portal, BoryaEntity who) {
        BlockPos best=null;
        double score=Double.MAX_VALUE;
        Heat heat=Heat.of(world);
        Vec3d centre=Vec3d.ofBottomCenter(portal).add(0,0.9,0);
        // A frame built on top of the ground has its interior one block higher.
        for(Direction side:Direction.Type.HORIZONTAL) for(int dy=-1;dy<=1;dy++) {
            BlockPos p=portal.offset(side).up(dy);
            if(!safe(world,p,who.getWidth(),who.getHeight(),who,heat)
                    || !visible(world,who,Vec3d.ofBottomCenter(p).add(0,1.4,0),centre)) continue;
            double distance=who.getPos().squaredDistanceTo(Vec3d.ofBottomCenter(p))+Math.abs(dy)*0.5;
            if(distance<score) {score=distance;best=p;}
        }
        return best;
    }
    private static boolean portalFloorSafe(ServerWorld world, BlockPos p, BoryaEntity who) {
        if(!loaded(world,p) || !loaded(world,p.down()) || !loaded(world,p.up())) return false;
        if(!world.getBlockState(p.down()).isSideSolidFullSquare(world,p.down(),Direction.UP)
                || world.getBlockState(p.down()).isOf(Blocks.MAGMA_BLOCK)) return false;
        if(!world.getFluidState(p).isEmpty() || !world.getFluidState(p.up()).isEmpty()) return false;
        for(Direction side:Direction.Type.HORIZONTAL) {
            BlockPos q=p.offset(side);
            if(!loaded(world,q)||!loaded(world,q.down())||Terrain.burning(world,q)||Terrain.burning(world,q.down())) return false;
        }
        Vec3d centre=Vec3d.ofBottomCenter(p);
        return world.isSpaceEmpty(who,who.getBoundingBox().offset(centre.subtract(who.getPos())));
    }
    private static boolean visible(ServerWorld world, Entity viewer, Vec3d from, Vec3d to) {
        return world.raycast(new RaycastContext(from,to,RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE,viewer)).getType()==HitResult.Type.MISS;
    }

    private static boolean loaded(ServerWorld world, BlockPos p) {
        return world.isInBuildLimit(p) && world.getWorldBorder().contains(p)
            && world.isChunkLoaded(p.getX() >> 4,p.getZ() >> 4);
    }
    public static boolean safe(ServerWorld world, BlockPos feet, double width, double height, Entity except, Heat heat) {
        if (!loaded(world,feet) || !loaded(world,feet.down()) || !loaded(world,feet.up())) return false;
        if (!world.getBlockState(feet.down()).isSideSolidFullSquare(world,feet.down(),Direction.UP)) return false;
        if (world.getBlockState(feet.down()).isOf(Blocks.MAGMA_BLOCK)) return false;
        if (!Terrain.standable(world,feet,height) || heat.body(feet)<3) return false;
        for (int dy=-1; dy<=Math.ceil(height); dy++) {
            BlockPos p=feet.up(dy);
            if (!loaded(world,p) || !world.getFluidState(p).isEmpty()) return false;
            var state=world.getBlockState(p);
            if (state.isOf(Blocks.FIRE)||state.isOf(Blocks.SOUL_FIRE)||state.isOf(Blocks.CAMPFIRE)
                    ||state.isOf(Blocks.SOUL_CAMPFIRE)||state.isOf(Blocks.MAGMA_BLOCK)||state.isOf(Blocks.CACTUS)
                    ||state.isOf(Blocks.NETHER_PORTAL)||state.isOf(Blocks.END_PORTAL)
                    ||state.isOf(Blocks.POWDER_SNOW)||state.isOf(Blocks.POINTED_DRIPSTONE)) return false;
        }
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos p=feet.offset(side);
            if (!loaded(world,p) || !loaded(world,p.down())) return false;
            if (Terrain.burning(world,p)||Terrain.burning(world,p.down())) return false;
        }
        double x=feet.getX()+0.5,z=feet.getZ()+0.5,r=width/2;
        Box body=new Box(x-r,feet.getY(),z-r,x+r,feet.getY()+height,z+r);
        return world.isSpaceEmpty(null,body) && world.getOtherEntities(except,body,e->e.isAlive()&&!e.isSpectator()).isEmpty();
    }
    public static BlockPos landing(ServerWorld world, Vec3d centre, double width, double height, Entity except, int radius, double min) {
        return landing(world,centre,width,height,except,radius,min,p -> true);
    }
    private static BlockPos landing(ServerWorld world, Vec3d centre, double width, double height, Entity except, int radius, double min, Predicate<BlockPos> filter) {
        Heat heat=Heat.of(world);
        BlockPos origin=BlockPos.ofFloored(centre), best=null;
        double score=Double.MAX_VALUE;
        for(int dx=-radius;dx<=radius;dx++) for(int dz=-radius;dz<=radius;dz++) for(int dy=-2;dy<=2;dy++) {
            BlockPos p=origin.add(dx,dy,dz);
            double distance=Vec3d.ofBottomCenter(p).squaredDistanceTo(centre);
            if(distance<min*min || distance>radius*radius || distance>=score) continue;
            if(!safe(world,p,width,height,except,heat) || !filter.test(p)) continue;
            score=distance; best=p;
        }
        return best;
    }
}
