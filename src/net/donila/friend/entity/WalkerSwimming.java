package net.donila.friend.entity;

import net.donila.friend.move.Move;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.EntityPose;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Swimming presentation and fluid sampling, independent of route ownership and emergency decisions. */
final class WalkerSwimming {
    private int lastStroke = -1000;
    private boolean afloatBefore;
    private float pitch;

    void update(WalkerEntity who, Move next, boolean planning) {
        boolean deep = deepWater(who);
        if (deep && (next != null || planning || who.getVelocity().horizontalLengthSquared() > 9.0E-4)) lastStroke = who.age;
        boolean afloat = deep && who.age-lastStroke<=20;
        if (afloat != who.isSwimming()) who.setSwimming(afloat);
        EntityPose pose = afloat ? EntityPose.SWIMMING : who.присесть() ? EntityPose.CROUCHING : EntityPose.STANDING;
        if (who.getPose()!=pose) who.setPose(pose);
        if (!afloat) {
            if (afloatBefore) who.setPitch(0);
            afloatBefore=false;
            return;
        }
        if (!afloatBefore) pitch=0;
        afloatBefore=true;
        float desired=0;
        if(next!=null) {
            double dx=next.to().getX()-next.from().getX(), dy=next.to().getY()-next.from().getY(), dz=next.to().getZ()-next.from().getZ();
            double flat=Math.hypot(dx,dz);
            desired=flat<0.01 && Math.abs(dy)<0.01 ? pitch : (float)-Math.toDegrees(Math.atan2(dy,flat));
        }
        pitch+=(desired-pitch)*0.25f;
        who.setPitch(pitch);
    }

    static boolean deepWater(WalkerEntity who) {
        if(!who.isTouchingWater())return false;
        BlockPos at=who.getBlockPos();
        if(!Terrain.wet(who.getWorld(),at))at=at.down();
        return Terrain.wet(who.getWorld(),at)&&Terrain.wet(who.getWorld(),at.down());
    }

    static double footDepth(WalkerEntity who) {
        int низ;
        int y;
        Box тело = who.getBoundingBox();
        int x = MathHelper.floor(who.getX());
        int z = MathHelper.floor(who.getZ());
        BlockPos.Mutable к = new BlockPos.Mutable();
        double верх = Double.NEGATIVE_INFINITY;
        for (y = низ = MathHelper.floor(тело.minY); y <= MathHelper.floor(тело.maxY); ++y) {
            к.set(x, y, z);
            FluidState вода = who.getWorld().getFluidState(к);
            if (!вода.isIn(FluidTags.WATER)) continue;
            верх = Math.max(верх, (double)((float)y + вода.getHeight(who.getWorld(), к)));
        }
        if (верх == Double.NEGATIVE_INFINITY) {
            return 0.0;
        }
        for (y = низ; y >= низ - 2; --y) {
            к.set(x, y, z);
            if (who.getWorld().getFluidState(к).isIn(FluidTags.WATER)) continue;
            return y == низ ? Math.max(0.0, верх - ((double)низ + 1.0)) : верх - ((double)y + 1.0);
        }
        return 2.0;
    }

    static Vec3d current(WalkerEntity who) {
        Box тело = who.getBoundingBox().contract(0.001);
        Vec3d сумма = Vec3d.ZERO;
        int клеток = 0;
        double глубина = 0.0;
        BlockPos.Mutable к = new BlockPos.Mutable();
        for (int x = MathHelper.floor(тело.minX); x < MathHelper.ceil(тело.maxX); ++x) {
            for (int y = MathHelper.floor(тело.minY); y < MathHelper.ceil(тело.maxY); ++y) {
                for (int z = MathHelper.floor(тело.minZ); z < MathHelper.ceil(тело.maxZ); ++z) {
                    double верх;
                    к.set(x, y, z);
                    FluidState вода = who.getWorld().getFluidState(к);
                    if (!вода.isIn(FluidTags.WATER) || (верх = (double)((float)y + вода.getHeight(who.getWorld(), к))) < тело.minY) continue;
                    глубина = Math.max(верх - тело.minY, глубина);
                    Vec3d течёт = вода.getVelocity(who.getWorld(), к);
                    сумма = сумма.add(глубина < 0.4 ? течёт.multiply(глубина) : течёт);
                    ++клеток;
                }
            }
        }
        if (клеток == 0 || сумма.length() <= 0.0) {
            return Vec3d.ZERO;
        }
        return сумма.multiply(1.0 / (double)клеток).normalize().multiply(0.014);
    }

}
