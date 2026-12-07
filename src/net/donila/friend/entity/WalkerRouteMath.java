package net.donila.friend.entity;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.move.Move;
import net.donila.friend.move.Route;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;

/** Pure route geometry and reporting; no entity or world mutation. */
final class WalkerRouteMath {
    private WalkerRouteMath() {}
    static boolean tricky(Move move) {
        if (move == null) {
            return false;
        }
        return switch (move.kind()) {
            case Move.Kind.JUMP, Move.Kind.DROP -> false;
            case Move.Kind.ASCEND, Move.Kind.DIG, Move.Kind.BRIDGE, Move.Kind.PILLAR, Move.Kind.STEP_OUT, Move.Kind.DRY_SHAFT -> true;
            default -> !move.breaks().isEmpty();
        };
    }

    static boolean leaps(Move move) {
        return move != null && (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP);
    }

    static Direction towards(BlockPos from, BlockPos to) {
        for (Direction side : Direction.values()) {
            if (!from.offset(side).equals(to)) continue;
            return side;
        }
        return null;
    }

    static Direction beside(BlockPos from, BlockPos to) {
        for (Direction side : Direction.Type.HORIZONTAL) {
            BlockPos step = from.offset(side);
            if (step.getX() != to.getX() || step.getZ() != to.getZ()) continue;
            return side;
        }
        return null;
    }

    static boolean спускПешком(Move move) {
        return (move.kind() == Move.Kind.DESCEND || move.kind() == Move.Kind.DIG) && move.to().getY() < move.from().getY();
    }

    static double turn(Move one, Move two) {
        double ax = one.to().getX() - one.from().getX();
        double az = one.to().getZ() - one.from().getZ();
        double bx = two.to().getX() - two.from().getX();
        double bz = two.to().getZ() - two.from().getZ();
        double a = Math.sqrt(ax * ax + az * az);
        double b = Math.sqrt(bx * bx + bz * bz);
        if (a < 1.0E-6 || b < 1.0E-6) {
            return 0.0;
        }
        double cos = MathHelper.clamp((double)((ax * bx + az * bz) / (a * b)), (double)-1.0, (double)1.0);
        return Math.toDegrees(Math.acos(cos));
    }

    static List<Integer> kinds(Route route) {
        ArrayList<Integer> out = new ArrayList<Integer>(route.size());
        for (Move move : route.moves()) {
            out.add(move.kind().ordinal());
        }
        return out;
    }

}
