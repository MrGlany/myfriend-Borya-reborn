import net.donila.friend.move.RouteProgress;
import net.donila.friend.move.MovementOwnership;
import net.donila.friend.move.NavigationProfile;
import net.donila.friend.move.NavigationCorridor;

public final class RouteProgressTest {
    public static void main(String[] args) {
        stationaryOwnerAndCat();
        movingOwnerDoesNotHideStall();
        meaningfulMotionPreventsFalseStall();
        oscillationIsNotProgress();
        resetClearsOldHistory();
        longDetour();
        routeAdvance();
        profiles();
        corridor();
        ownership();
        requestsAndRetargets();
        staleCompletion();
        System.out.println("Navigation: 12 scenarios passed");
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

    private static void longDetour() {
        RouteProgress p = new RouteProgress();
        for (int tick = 0; tick <= 1400; tick += 20) {
            p.observe(tick, -tick * 0.1, 0, 0, 200, 0, 0);
            p.routeAdvanced(tick);
            check(!p.shouldRecover(tick), "moving detour must not teleport");
        }
        p.observe(2000, -140, 0, 0, 200, 0, 0);
        check(p.shouldRecover(2000), "stationary on a route must recover");
    }

    private static void routeAdvance() {
        RouteProgress p = new RouteProgress();
        p.observe(0, 0, 0, 0, 200, 0, 0);
        p.observe(220, -2, 0, 0, 200, 0, 0);
        p.routeAdvanced(220);
        check(!p.shouldRetry(300), "recent movement and route progress");
    }

    private static void profiles() {
        check(NavigationProfile.parse(null) == NavigationProfile.BALANCED, "default");
        check(NavigationProfile.parse(" maximum ") == NavigationProfile.MAXIMUM, "parse");
        check(NavigationProfile.MAXIMUM.workers(1) == 1, "low CPU");
        check(NavigationProfile.MAXIMUM.workers(8) == 4, "maximum cap");
        check(NavigationProfile.ECONOMIC.workers(64) == 1, "economic cap");
        check(NavigationProfile.MAXIMUM.captureBudgetNanos(true) < NavigationProfile.MAXIMUM.captureBudgetNanos(false), "lag budget");
        check(NavigationProfile.BALANCED.captureColumns(true) < NavigationProfile.BALANCED.captureColumns(false), "lag capture count");
    }

    private static void corridor() {
        var path = NavigationCorridor.plan(0, 0, 1000000, -1000000, 4, 3);
        check(path.size() == 3 && path.get(0).equals(new NavigationCorridor.Cell(5, -5))
                && path.get(2).equals(new NavigationCorridor.Cell(7, -7)), "bounded diagonal");
        check(NavigationCorridor.plan(-4, 2, -2, 2, 4, 3).isEmpty(), "inside own loading");
        check(NavigationCorridor.plan(0, 0, 1000, 0, 4, 999).size() == 3, "hard cap");
        check(NavigationCorridor.plan(0, 0, 5, 0, 4, 3).size() == 1, "short corridor");
    }

    private static void ownership() {
        Object old = new Object(), next = new Object();
        check(MovementOwnership.mayChange(old, old, false, true), "own cleanup");
        check(!MovementOwnership.mayChange(old, next, false, true), "new task protected");
        check(!MovementOwnership.mayChange(old, null, false, true), "external route protected");
        check(!MovementOwnership.mayChange(old, null, true, true), "explicit/emergency route protected");
        check(MovementOwnership.mayChange(null, next, true, true), "normal movement update");
    }

    private static void requestsAndRetargets() {
        Object old = new Object(), next = new Object();
        check(!MovementOwnership.mayRequest(null, old, old, false, false, true), "external caller must not steal active task route");
        check(!MovementOwnership.mayRequest(old, null, old, false, true, true), "autonomous caller must not replace explicit order");
        check(MovementOwnership.mayRequest(null, old, old, true, false, true), "explicit order may replace autonomous route");
        check(MovementOwnership.mayRequest(old, old, old, false, false, true), "own request");
        check(MovementOwnership.mayRequest(next, old, next, false, false, true), "active successor may replace a retired route with a new trip");
        check(MovementOwnership.mayRequest(next, null, next, false, false, false), "new task after cleanup");
        check(!MovementOwnership.mayRetarget(old, next, false), "retarget cannot steal another task route");
        check(!MovementOwnership.mayRetarget(null, null, true), "retarget cannot replace an explicit order");
        check(MovementOwnership.mayRetarget(old, old, false), "own retarget");
    }

    private static void staleCompletion() {
        check(MovementOwnership.sameRevision(8L, 8L), "current completion");
        check(!MovementOwnership.sameRevision(8L, 9L), "cancelled search cannot be applied");
        check(!MovementOwnership.sameRevision(8L, 10L), "same destination on a newer request is still a new trip");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
