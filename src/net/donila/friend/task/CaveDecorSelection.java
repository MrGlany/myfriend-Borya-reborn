package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Searches a completed survey incrementally; hidden nearby candidates never starve farther ones. */
final class CaveDecorSelection {
    static final int CHECKS_PER_TICK = 16;
    static final int TARGETS = 4;
    private final BlockPos center;
    private final List<BlockPos> candidates;
    private final List<BlockPos> visible = new ArrayList<>(TARGETS);
    private int cursor;

    CaveDecorSelection(BlockPos center, Vec3d eye, List<BlockPos> candidates) {
        this.center = center.toImmutable();
        this.candidates = new ArrayList<>(candidates);
        this.candidates.sort(Comparator.comparingDouble(p -> Vec3d.ofCenter(p).squaredDistanceTo(eye)));
    }

    boolean matches(BlockPos current) {
        return center.getSquaredDistance(current) <= 36.0;
    }

    boolean done() {
        return cursor >= candidates.size() || visible.size() >= TARGETS;
    }

    int advance(Predicate<BlockPos> valid) {
        visible.removeIf(valid.negate());
        int count = 0;
        while (!done() && count < CHECKS_PER_TICK) {
            BlockPos p = candidates.get(cursor++);
            count++;
            if (valid.test(p)) visible.add(p);
        }
        return count;
    }

    List<BlockPos> visible() {
        return List.copyOf(visible);
    }
}
