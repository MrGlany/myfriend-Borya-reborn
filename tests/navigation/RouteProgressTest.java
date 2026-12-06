import net.donila.friend.move.RouteProgress;

public final class RouteProgressTest {
    public static void main(String[] args) {
        stationaryOwnerAndCat();
        movingOwnerDoesNotHideStall();
        meaningfulMotionPreventsFalseStall();
        oscillationIsNotProgress();
        resetClearsOldHistory();
        System.out.println("RouteProgress: 5 scenarios passed");
    }

    private static void stationaryOwnerAndCat() {
        RouteProgress p = new RouteProgress();
        p.observe(100, 0, 0, 0, 74, 0, 0);
        check(!p.shouldRetry(339), "retry before 12 s");
        check(p.shouldRetry(340), "stationary retry");
        check(!p.shouldRecover(699), "recovery before 30 s");
        check(p.shouldRecover(700), "stationary recovery");
    }

    private static void movingOwnerDoesNotHideStall() {
        RouteProgress p = new RouteProgress();
        for (int tick = 0; tick <= 600; tick += 20) {
            p.observe(tick, 0, 0, 0, 74 + tick, 0, 0);
        }
        check(p.shouldRecover(600), "moving owner must not reset stationary timer");
    }

    private static void meaningfulMotionPreventsFalseStall() {
        RouteProgress p = new RouteProgress();
        for (int tick = 0; tick <= 1500; tick += 20) {
            p.observe(tick, tick * 0.1, 0, 0, 200, 0, 0);
            check(!p.shouldRetry(tick), "walking cat was marked stuck");
        }
    }

    private static void oscillationIsNotProgress() {
        RouteProgress p = new RouteProgress();
        for (int tick = 0; tick <= 1240; tick += 20) {
            p.observe(tick, (tick / 20) % 2 == 0 ? 0 : 2, 0, 0, 74, 0, 0);
        }
        check(p.shouldRecover(1240), "oscillation should trigger recovery");
    }

    private static void resetClearsOldHistory() {
        RouteProgress p = new RouteProgress();
        p.observe(0, 0, 0, 0, 74, 0, 0);
        check(p.shouldRecover(600), "expected recovery");
        p.reset();
        p.observe(700, 70, 0, 0, 74, 0, 0);
        check(!p.shouldRetry(700), "reset retained old timer");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
