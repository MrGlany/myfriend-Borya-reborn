package net.donila.friend.move;

/** Cleanup of a retired task must not cancel an order or another task's route. */
public final class MovementOwnership {
    private MovementOwnership() {}
    public static boolean mayChange(Object ending, Object routeOwner, boolean protectedMovement, boolean hasGoal) {
        return ending == null || (!protectedMovement && (!hasGoal || routeOwner == null || routeOwner == ending));
    }
}
