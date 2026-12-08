package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.net.WorldAccess;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Bounded physical approach shared by gardening and animal husbandry. */
final class FarmApproach {
    private static final double REACH_SQ = 9.0;
    private static final int TIMEOUT = 240;
    private static final int MAX_APPROACHES = 6;
    private final Посылка route = new Посылка();
    private int started;
    private int nextPlan;
    private int aimTicks;
    private Vec3d gaze;
    private final java.util.Set<BlockPos> attempted = new java.util.HashSet<>();
    private boolean impossible;

    static boolean reachable(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit) {
        return who.isAlive() && who.getWorld() == world
                && WorldAccess.available(world, BlockPos.ofFloored(target))
                && visible(who, world, who.getEyePos(), target, allowedHit);
    }

    private static boolean visible(BoryaEntity who, ServerWorld world, Vec3d eye, Vec3d target, BlockPos allowedHit) {
        if (eye.squaredDistanceTo(target) > REACH_SQ) return false;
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
        return impossible || who.age - started >= TIMEOUT;
    }

    boolean ready(BoryaEntity who, ServerWorld world, Vec3d target, BlockPos allowedHit,
                  Vec3d second, BlockPos secondHit) {
        if (reachable(who, world, target, allowedHit)
                && (second == null || reachable(who, world, second, secondHit))) {
            if (route.идёт(who)) who.stop();
            route.сброс();
            gaze = target;
            Gaze.глазами(who, target);
            return ++aimTicks >= 6;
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
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos feet = origin.add(dx, dy, dz);
                if (!WorldAccess.available(world, feet) || !WorldAccess.available(world, feet.down())
                        || !Terrain.standable(world, feet, who.getHeight())) continue;
                if (attempted.contains(feet)) continue;
                Vec3d standing = standingPosition(world, feet);
                double cost = who.getPos().squaredDistanceTo(standing);
                if (cost < 0.25) continue; // Already here and actual eye cannot reach: do not request a zero-step route.
                Vec3d eye = standing.add(0, eyeHeight, 0);
                if (!visible(who, world, eye, target, allowedHit)
                        || second != null && !visible(who, world, eye, second, secondHit)) continue;
                if (world.getBlockState(feet).getBlock() instanceof FarmlandBlock
                        || world.getBlockState(feet.down()).getBlock() instanceof FarmlandBlock) cost += 6.0;
                if (cost < score) { best = feet; score = cost; }
            }
        }
        if (best == null) {
            impossible = true;
            return false;
        }
        attempted.add(best.toImmutable());
        route.к(who, best, standingPosition(world, best), 1.0);
        return false;
    }

    static Vec3d standingPosition(ServerWorld world, BlockPos feet) {
        return new Vec3d(feet.getX()+0.5, Terrain.footHeight(world, feet), feet.getZ()+0.5);
    }

    void stop(BoryaEntity who) {
        if (route.идёт(who)) who.stop();
        route.сброс();
        Gaze.отпустить(who, gaze);
        gaze = null;
        aimTicks = 0;
    }
}
