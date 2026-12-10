package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.move.Breaking;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.net.WorldAccess;
import net.donila.friend.home.Placed;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/** Shared mining animation, progress and checked block commit for path and escape digging. */
final class WalkerDigging {
    private static final int SWING_TICKS = 6;
    private static final double IMPOSSIBLE = 1_000_000.0;
    private final List<BlockPos> required = new ArrayList<>(4);
    private BlockPos target;
    private BlockState state;
    private double progress;
    private int sinceSwing;

    enum Step { WORKING, READY, IMPOSSIBLE }

    boolean hasRequired() { return target != null || !required.isEmpty(); }
    BlockPos selectRequired(WalkerEntity who, Move move) {
        required.clear();
        Moves.broken(who.getWorld(), move.from(), move.to(), who.getHeight(), who.getWidth(), move.kind(), required);
        BlockPos top = null;
        for (BlockPos cell : required) if (top == null || cell.getY() > top.getY()) top = cell;
        return top;
    }

    boolean select(WalkerEntity who, BlockPos cell, BlockState expected) {
        if (cell.equals(target) && expected.equals(state)) return false;
        resetProgress(who);
        target = cell.toImmutable();
        state = expected;
        return true;
    }

    static boolean canAttempt(WalkerEntity who, BlockPos pos, BlockState state) {
        return who.getWorld() instanceof ServerWorld world && WorldAccess.ordinaryBlock(state) && !state.isAir()
                && !Placed.of(world).есть(pos) && WorldAccess.available(world,pos)
                && !net.donila.friend.move.Terrain.penWorkProtected(world, pos)
                && state.equals(world.getBlockState(pos)) && WorldAccess.autonomous(who,world,pos,WorldAccess.Action.BREAK);
    }

    static boolean possible(double ticks) { return Double.isFinite(ticks) && ticks < IMPOSSIBLE; }

    Step advance(WalkerEntity who) {
        if (target == null || state == null) return Step.IMPOSSIBLE;
        Vec3d center = Vec3d.ofCenter(target);
        who.getNavigation().stop();
        who.setVelocity(who.getVelocity().multiply(0.6, 1, 0.6));
        if (!who.глядетьГлазами(center, true)) who.getLookControl().lookAt(center.x, center.y, center.z);
        double ticks = Breaking.ticks(who.getWorld(), target, state, who);
        if (!possible(ticks)) return Step.IMPOSSIBLE;
        if (++sinceSwing >= SWING_TICKS) {
            sinceSwing = 0;
            who.swingHand(Hand.MAIN_HAND);
            var sound = state.getSoundGroup();
            who.getWorld().playSound(null, target, sound.getHitSound(), SoundCategory.BLOCKS,
                    (sound.getVolume() + 1.0f) / 8.0f, sound.getPitch() * 0.5f);
            if (who.getWorld() instanceof ServerWorld world) {
                Vec3d toEye = who.getEyePos().subtract(center);
                Direction face = Direction.getFacing(toEye.x, toEye.y, toEye.z);
                world.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, state),
                        center.x + face.getOffsetX() * 0.55, center.y + face.getOffsetY() * 0.55,
                        center.z + face.getOffsetZ() * 0.55, 6, 0.12, 0.12, 0.12, 0.02);
            }
        }
        progress += 1.0 / Math.max(ticks, 1.0);
        who.getWorld().setBlockBreakingInfo(who.getId(), target, Math.min(9, (int)(progress * 10.0)));
        return progress >= 1.0 ? Step.READY : Step.WORKING;
    }

    boolean commit(WalkerEntity who) {
        if (target == null || state == null || progress < 1.0 || !(who.getWorld() instanceof ServerWorld world)
                || state.hasBlockEntity() || Placed.of(world).есть(target)
                || net.donila.friend.move.Terrain.penWorkProtected(world, target)
                || !WorldAccess.breakExpected(who, world, target, state, true)) return false;
        if (state.getHardness(world, target) > 0) who.getMainHandStack().damage(1, who, EquipmentSlot.MAINHAND);
        return true;
    }

    void reset(WalkerEntity who) {
        required.clear();
        resetProgress(who);
    }

    private void resetProgress(WalkerEntity who) {
        if (target != null) who.getWorld().setBlockBreakingInfo(who.getId(), target, -1);
        target = null;
        state = null;
        progress = 0;
        sinceSwing = 0;
    }
}
