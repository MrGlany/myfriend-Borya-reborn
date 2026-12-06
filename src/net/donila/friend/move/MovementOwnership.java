package net.donila.friend.move;

/** Cleanup of a retired task must not cancel an order or another task's route. */
public final class MovementOwnership {
    private MovementOwnership() {}
    /** Autonomous callers may not replace an explicit order or a different active task. */
    public static boolean mayRequest(Object requester, Object routeOwner, Object currentTask,
                                     boolean explicit, boolean ordered, boolean hasGoal) {
        if (explicit) return true;
        if (ordered) return false;
        if (requester != null && requester != currentTask && requester != routeOwner) return false;
        return !hasGoal || routeOwner == null || requester == routeOwner
                || requester != null && requester == currentTask && routeOwner != currentTask;
    }

    public static boolean mayRetarget(Object requester, Object routeOwner, boolean protectedMovement) {
        return !protectedMovement && requester == routeOwner;
    }

    public static boolean sameRevision(long requested, long current) {
        return requested == current;
    }

    public static boolean mayChange(Object ending, Object routeOwner, boolean protectedMovement, boolean hasGoal) {
        return ending == null || (!protectedMovement && (!hasGoal || routeOwner == ending));
    }
}
