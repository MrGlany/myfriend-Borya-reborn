import org.junit.jupiter.api.Test;

/** Runs exactly the same scenarios as the dependency-free CLI suite. */
final class NavigationJUnitTest {
    @Test void stationary() { RouteProgressTest.stationaryOwnerAndCat(); }
    @Test void movingOwner() { RouteProgressTest.movingOwnerDoesNotHideStall(); }
    @Test void meaningfulMotion() { RouteProgressTest.meaningfulMotionPreventsFalseStall(); }
    @Test void oscillation() { RouteProgressTest.oscillationIsNotProgress(); }
    @Test void reset() { RouteProgressTest.resetClearsOldHistory(); }
    @Test void detour() { RouteProgressTest.longDetour(); }
    @Test void routeAdvance() { RouteProgressTest.routeAdvance(); }
    @Test void profiles() { RouteProgressTest.profiles(); }
    @Test void corridor() { RouteProgressTest.corridor(); }
    @Test void ownership() { RouteProgressTest.ownership(); }
    @Test void requests() { RouteProgressTest.requestsAndRetargets(); }
    @Test void staleCompletion() { RouteProgressTest.staleCompletion(); }
}
