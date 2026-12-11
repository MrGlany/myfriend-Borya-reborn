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
    private Vec3d exit, capturedExit;
    private UUID owner;
    private long expires, nextAttempt;
    private boolean confirmed, contactLogged, blockedLogged;
    private BlockPos approach;
    private boolean threshold;
    private boolean afraid, fearSpoken;
    private ServerWorld arrivalWorld;
    private BlockPos arrivalPortal, arrivalStep;
    private long arrivalUntil;
    record PortalLanding(BlockPos portal, BlockPos step) {}
    private static final int TIMEOUT = 600;
    // Confirmed owner crossings must outlive a long approach and short survival interruptions.
    private static final int CONFIRMED_TIMEOUT = 2400;
    private static final double CAPTURE_RANGE_SQUARED = 64.0 * 64.0;
    private static final net.minecraft.server.world.ChunkTicketType<UUID> PORTAL_TICKET =
        net.minecraft.server.world.ChunkTicketType.create("mcfriend_portal_journey", java.util.Comparator.<UUID>naturalOrder(), CONFIRMED_TIMEOUT);
    private UUID ticketId;
    private net.minecraft.util.math.ChunkPos sourceTicket, destinationTicket;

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
    private static boolean following(BoryaEntity who) {
        return who.isAlive() && !who.погиб() && who.switched("ходить за мной") && who.хозяин() != null;
    }
    private static boolean eligible(BoryaEntity who) {
        return following(who) && !who.вОбмороке() && !who.isSleeping()
            && !who.ordered() && !who.fleeing()
            && !who.isOnFire() && !who.isInLava() && !who.hasVehicle() && !who.hasPassengers()
            && who.нораОткрыть().isEmpty() && !who.кровать().несёт() && who.стройки().первый() == null
            && !who.заказДобычи().активен() && !who.свояШахта().вПоходе();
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
        if (arrivalWorld != null || confirmed || !(who.getWorld() instanceof ServerWorld world) || !eligible(who)) return;
        if (!world.getRegistryKey().equals(World.OVERWORLD) && !world.getRegistryKey().equals(World.NETHER)) return;
        var player=world.getServer().getPlayerManager().getPlayer(who.хозяин());
        if(player==null || player.getWorld()!=world || player.isSpectator() || !player.isAlive() || who.squaredDistanceTo(player)>CAPTURE_RANGE_SQUARED) return;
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
                b -> player.getUuid().equals(b.хозяин()) && following(b) && b.squaredDistanceTo(player) <= CAPTURE_RANGE_SQUARED)) {
            NetherJourney j = who.другойМир().netherJourney();
            BlockPos p=bottom(source,portal);
            if(j.source!=source || !p.equals(j.portal)) j.clear();
            j.source = source; j.destination = target.world(); j.portal = p;
            j.exit = target.pos(); j.capturedExit=target.pos(); j.owner = player.getUuid(); j.expires = source.getTime()+TIMEOUT;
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
        expires = source.getTime()+CONFIRMED_TIMEOUT;
        // Hold just the two actual portal neighbourhoods, not the owner's later position.
        ticketId=who.getUuid();
        sourceTicket=new net.minecraft.util.math.ChunkPos(portal);
        destinationTicket=new net.minecraft.util.math.ChunkPos(BlockPos.ofFloored(exit));
        source.getChunkManager().addTicket(PORTAL_TICKET,sourceTicket,2,ticketId);
        destination.getChunkManager().addTicket(PORTAL_TICKET,destinationTicket,2,ticketId);
        McFriend.LOGGER.info("Боря: владелец прошёл через портал, жду входа в {} у {}",to.getRegistryKey().getValue(),exit);
        who.другойМир().cancelLegacyReturn(who);
    }
    public boolean active(BoryaEntity who) {
        if (arrivalWorld != null) {
            var player=who.хозяин()==null?null:arrivalWorld.getServer().getPlayerManager().getPlayer(who.хозяин());
            if (who.getWorld()==arrivalWorld && arrivalWorld.getTime()<=arrivalUntil && eligible(who)
                    && player!=null && player.getWorld()==arrivalWorld && player.isAlive() && !player.isSpectator()) return true;
            clear();
            return false;
        }
        if (source == null) return false;
        var player = source.getServer().getPlayerManager().getPlayer(owner);
        if (who.getWorld() != source || source.getTime() > expires || !following(who)
                || !owner.equals(who.хозяин()) || player == null || !player.isAlive() || player.isSpectator()
                || (confirmed ? player.getWorld()!=destination : player.getWorld()!=source || touchingPortal(source,player)==null)
                || (!confirmed && !loaded(source,portal))
                || (loaded(source,portal) && !source.getBlockState(portal).isOf(Blocks.NETHER_PORTAL))) {
            clear(); return false;
        }
        return true;
    }
    public boolean pendingCrossing(BoryaEntity who) {
        return confirmed && active(who);
    }

    public void clear() {
        if(ticketId!=null) {
            if(source!=null && sourceTicket!=null) source.getChunkManager().removeTicket(PORTAL_TICKET,sourceTicket,2,ticketId);
            if(destination!=null && destinationTicket!=null) destination.getChunkManager().removeTicket(PORTAL_TICKET,destinationTicket,2,ticketId);
        }
        ticketId=null; sourceTicket=null; destinationTicket=null;
        source = null; destination = null; portal = null; exit = null; capturedExit=null; owner = null;
        confirmed = false; authorized = null; nextAttempt = 0; contactLogged=false; blockedLogged=false;
        approach=null; threshold=false; afraid=false; fearSpoken=false;
        arrivalWorld=null; arrivalPortal=null; arrivalStep=null; arrivalUntil=0;
    }
    public boolean authorizes(TeleportTarget target) { return authorized != null && authorized == target; }
    public boolean authorizesWorld(World world) { return authorized != null && authorized.world() == world; }
    public boolean enteringNether() { return authorized != null && authorized.world().getRegistryKey().equals(World.NETHER); }

    /**
     * Only the deliberate portal phase may stand on a live portal's floor.
     * The walker still checks real body collisions, liquids, and all other hazards.
     * Do not change Terrain.standable: ordinary routes must avoid portals.
     */
    public boolean protectsPortalFooting(BoryaEntity who) {
        if (!active(who) || (arrivalWorld==null && afraid)) return false;
        ServerWorld world=arrivalWorld!=null?arrivalWorld:source;
        BlockPos frame=arrivalWorld!=null?arrivalPortal:portal;
        return frameContact(world,frame,who)!=null;
    }

    public void tick(BoryaEntity who) {
        if (!active(who) || !eligible(who) || who.выбирается()) return;
        if (arrivalWorld != null) {
            leavePortal(who);
            return;
        }
        if(!loaded(source,portal)) return;
        Vec3d centre=Vec3d.ofBottomCenter(portal);
        BlockPos contact=frameContact(source,portal,who);
        boolean inside=contact!=null;
        if(approach==null || !safe(source,approach,who.getWidth(),who.getHeight(),who,Heat.of(source))) {
            approach=approachCell(source,portal,who);
        }
        // The walker can finish a route one block below the frame, or overshoot
        // onto the threshold. Neither is a reason to route back out of the portal.
        boolean near=nearThreshold(who.getPos(),centre)
                && visible(source,who,who.getEyePos(),centre.add(0,1.3,0));
        boolean atApproach=approach!=null && who.getPos().subtract(Vec3d.ofBottomCenter(approach)).horizontalLengthSquared()<0.49
                && Math.abs(who.getY()-approach.getY())<=1.4
                && visible(source,who,who.getEyePos(),centre.add(0,1.3,0));
        if(!inside && !near && !atApproach) {
            threshold=false;
            if(source.getTime()>=nextAttempt) {
                nextAttempt=source.getTime()+40;
                if(approach!=null) who.WalkTo(approach);
            }
            return;
        }
        if(!threshold) {
            who.stop();
            threshold=true;
            nextAttempt=0;
            McFriend.LOGGER.info("Боря: порог портала {}",portal.toShortString());
        }
        if(afraid) {
            who.ходом(0,0,0);
            if(!fearSpoken) fearSpoken=net.donila.friend.talk.Remark.сказать(who,McFriend.id("nether_portal_fear"),null);
            return;
        }
        if(!inside) {
            if(portalFloorSafe(source,portal,who)) stepTowards(who,centre);
            return;
        }
        who.ходом(0,0,0);
        if(!contactLogged) {
            contactLogged=true;
            McFriend.LOGGER.info("Боря: внутри портала {}, переход владельца подтверждён: {}",contact.toShortString(),confirmed);
        }
        if(!confirmed || source.getTime()<nextAttempt) return;
        nextAttempt=source.getTime()+10;
        var player=source.getServer().getPlayerManager().getPlayer(owner);
        if(player==null) return;
        // The destination is anchored to the player's confirmed portal arrival,
        // never the player's later movement. Prefer the actual portal interior.
        PortalLanding landing=portalLanding(destination,exit,who);
        if(landing==null && capturedExit!=null && !capturedExit.equals(exit))
            landing=portalLanding(destination,capturedExit,who);
        if(landing==null) {
            if(!blockedLogged) {
                blockedLogged=true;
                McFriend.LOGGER.info("Боря: портал назначения пока без безопасной свободной клетки и выхода, жду у рамки");
            }
            return;
        }
        blockedLogged=false;
        McFriend.LOGGER.info("Боря: переношусь из {} в {} через {}",source.getRegistryKey().getValue(),
                destination.getRegistryKey().getValue(),landing.portal().toShortString());
        who.stop();
        authorized = new TeleportTarget(destination, Vec3d.ofBottomCenter(landing.portal()), Vec3d.ZERO,
                player.getYaw(), 0, TeleportTarget.NO_OP);
        try {
            Entity result = who.teleportTo(authorized);
            if (result instanceof BoryaEntity arrived && arrived.getWorld() == destination) {
                arrived.resetPortalCooldown();
                arrived.другойМир().netherJourney().beginExit(destination,landing);
                arrived.portalArrived();
                McFriend.LOGGER.info("Боря: прошёл через портал в {} — выход {}, UUID {} -> {}, старый удалён {}, новый удалён {}",
                        destination.getRegistryKey().getValue(),landing.step().toShortString(),
                        who.getUuid(),arrived.getUuid(),who.isRemoved(),arrived.isRemoved());
            } else {
                McFriend.LOGGER.warn("Боря: перенос через портал не вернул сущность в нужном измерении");
            }
        } finally { clear(); }
    }

    static boolean nearThreshold(Vec3d pos,Vec3d target) {
        return pos.subtract(target).horizontalLengthSquared()<=2.25 && Math.abs(pos.y-target.y)<=1.4;
    }

    /**
     * Vanilla portal collision is block contact, not a 0.25-block centre target.
     * Accept either column of the same continuous frame, including wide portals,
     * but not a nearby unrelated frame or a body passing above the portal floor.
     */
    static BlockPos frameContact(ServerWorld world, BlockPos frame, BoryaEntity who) {
        if(frame==null || !loaded(world,frame) || !world.getBlockState(frame).isOf(Blocks.NETHER_PORTAL)
                || who.isInLava() || who.isOnFire() || Math.abs(who.getY()-frame.getY())>0.15) return null;
        var axis=world.getBlockState(frame).get(net.minecraft.state.property.Properties.HORIZONTAL_AXIS);
        Box body=who.getBoundingBox().contract(0.01);
        if(!world.isSpaceEmpty(who,body)) return null;
        for(BlockPos p : BlockPos.iterate(BlockPos.ofFloored(body.minX,frame.getY(),body.minZ),
                BlockPos.ofFloored(body.maxX,frame.getY(),body.maxZ))) {
            if(!body.intersects(new Box(p)) || !portalFloorSafe(world,p,who)) continue;
            if(axis==Direction.Axis.X ? p.getZ()!=frame.getZ() : p.getX()!=frame.getX()) continue;
            int delta=axis==Direction.Axis.X?p.getX()-frame.getX():p.getZ()-frame.getZ();
            if(Math.abs(delta)>20) continue;
            boolean connected=true;
            for(int i=0;i<=Math.abs(delta);i++) {
                BlockPos q=frame.offset(axis,i*Integer.signum(delta));
                if(!loaded(world,q) || !world.getBlockState(q).isOf(Blocks.NETHER_PORTAL)
                        || world.getBlockState(q).get(net.minecraft.state.property.Properties.HORIZONTAL_AXIS)!=axis) {
                    connected=false; break;
                }
            }
            if(connected) return p.toImmutable();
        }
        return null;
    }

    private static void stepTowards(BoryaEntity who,Vec3d target) {
        who.getMoveControl().moveTo(target.x,target.y,target.z,0.8);
        // The portal floor may be a full block above the surrounding ground.
        if(who.isOnGround() && target.y-who.getY()>who.getStepHeight()) who.getJumpControl().setActive();
    }

    private void beginExit(ServerWorld world, PortalLanding landing) {
        arrivalWorld=world; arrivalPortal=landing.portal(); arrivalStep=landing.step();
        arrivalUntil=world.getTime()+100;
    }

    private void leavePortal(BoryaEntity who) {
        if(touchingPortal(arrivalWorld,who)==null
                && who.getPos().squaredDistanceTo(Vec3d.ofBottomCenter(arrivalStep))<1.0) {
            who.stop(); clear(); return;
        }
        if(!safe(arrivalWorld,arrivalStep,who.getWidth(),who.getHeight(),who,Heat.of(arrivalWorld))) {
            BlockPos alternate=exitCell(arrivalWorld,arrivalPortal,who,who.getPos());
            if(alternate==null) { who.ходом(0,0,0); return; }
            arrivalStep=alternate;
        }
        who.resetPortalCooldown();
        stepTowards(who,Vec3d.ofBottomCenter(arrivalStep));
    }

    static PortalLanding portalLanding(ServerWorld world,Vec3d origin,BoryaEntity who) {
        BlockPos base=BlockPos.ofFloored(origin);
        BlockPos best=null,step=null;
        double score=Double.MAX_VALUE;
        // No chunk loads, and no search around the player after they walk away.
        for(int dx=-4;dx<=4;dx++) for(int dz=-4;dz<=4;dz++) for(int dy=-2;dy<=2;dy++) {
            BlockPos p=base.add(dx,dy,dz);
            if(!loaded(world,p)||!world.getBlockState(p).isOf(Blocks.NETHER_PORTAL)) continue;
            p=bottom(world,p);
            double distance=Vec3d.ofBottomCenter(p).squaredDistanceTo(origin);
            if(distance>=score || !portalFloorSafe(world,p,who)) continue;
            Box body=bodyAt(p,who.getWidth(),who.getHeight());
            if(!world.getOtherEntities(who,body,e->e.isAlive()&&!e.isSpectator()).isEmpty()) continue;
            BlockPos out=exitCell(world,p,who,origin);
            if(out==null) continue;
            best=p;step=out;score=distance;
        }
        return best==null?null:new PortalLanding(best,step);
    }

    private static BlockPos exitCell(ServerWorld world,BlockPos portal,BoryaEntity who,Vec3d preference) {
        if(!loaded(world,portal)||!world.getBlockState(portal).isOf(Blocks.NETHER_PORTAL)) return null;
        var axis=world.getBlockState(portal).get(net.minecraft.state.property.Properties.HORIZONTAL_AXIS);
        BlockPos best=null; double score=Double.MAX_VALUE;
        Heat heat=Heat.of(world);
        for(Direction side:Direction.Type.HORIZONTAL) {
            if(side.getAxis()==axis) continue;
            for(int dy=0;dy>=-1;dy--) {
                BlockPos p=portal.offset(side).up(dy);
                if(!safe(world,p,who.getWidth(),who.getHeight(),who,heat)) continue;
                // Check the swept body at portal-floor height before stepping down.
                Box crossing=bodyAt(portal,who.getWidth(),who.getHeight()).stretch(
                        side.getOffsetX(),0,side.getOffsetZ());
                if(!world.isSpaceEmpty(null,crossing)) continue;
                double d=Vec3d.ofBottomCenter(p).squaredDistanceTo(preference);
                if(d<score) {best=p;score=d;}
            }
        }
        return best;
    }

    private static Box bodyAt(BlockPos p,double width,double height) {
        double x=p.getX()+0.5,z=p.getZ()+0.5,r=width/2;
        return new Box(x-r,p.getY(),z-r,x+r,p.getY()+height,z+r);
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
        if(!world.getBlockState(p).isOf(Blocks.NETHER_PORTAL)) return false;
        // A hazardous opposite side must not veto an otherwise safe exit.
        for(int dy=0;dy<Math.ceil(who.getHeight());dy++) {
            BlockPos q=p.up(dy);
            if(!loaded(world,q)||!world.getFluidState(q).isEmpty()||Terrain.burning(world,q)) return false;
        }
        return world.isSpaceEmpty(null,bodyAt(p,who.getWidth(),who.getHeight()));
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
