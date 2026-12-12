package net.donila.friend.client.skills;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BranchAnimationTest {
    @Test void entranceIsBoundedAndStaggered() {
        var a = new BranchAnimation();
        assertFalse(a.ready(0));
        a.start(1000);
        assertEquals(0.86f, a.windowScale(1000), 0.001f);
        assertEquals(0f, a.nodeScale(1, 1000));
        assertTrue(a.nodeScale(1, 1350) > a.nodeScale(5, 1350));
        assertFalse(a.ready(1839));
        assertTrue(a.ready(1840));
        for (int i = 1; i <= 5; i++) assertEquals(1f, a.nodeScale(i, 1840));
        a.start(2000);
        assertTrue(a.ready(2000), "rendering must not restart the entrance");
        assertEquals(1f, a.windowScale(2000));
    }

    @Test void purchaseRevealsOnlyTheConfirmedOwnedScene() {
        var a = new BranchAnimation();
        a.start(0);
        assertEquals(0.0, a.reveal(2, false, 1000));
        assertEquals(1.0, a.reveal(3, true, 1000));
        a.purchased(2, 1000);
        assertEquals(0.0, a.reveal(2, true, 1000));
        assertEquals(0.5, a.reveal(2, true, 1350), 0.001);
        assertEquals(0.0, a.reveal(2, false, 1350));
        assertEquals(1.0, a.reveal(2, true, 1700));
        assertEquals(1.0, a.reveal(3, true, 1350));
    }
}
