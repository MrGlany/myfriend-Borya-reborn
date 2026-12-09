package net.donila.friend.client.okno;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PreviewOrbitTest {
    @Test void draggingAndReleaseNeverSnapToActor() {
        var orbit = new PreviewOrbit();
        orbit.update(20, 30, 0);
        orbit.grab();
        orbit.update(120, 55, 0.1f);
        assertEquals(20, orbit.yaw(), 0.001);
        orbit.drag(0.5, 0.25);
        assertEquals(140, orbit.yaw(), 0.001);
        assertEquals(60, orbit.pitch(), 0.001);
        orbit.release();
        for (int i=0;i<30;i++) orbit.update(-160, 30, 0.1f);
        assertEquals(140, orbit.yaw(), 0.001);
        assertEquals(60, orbit.pitch(), 0.001);
        orbit.grab();
        orbit.drag(1, 2);
        assertEquals(20, orbit.yaw(), 0.001);
        assertEquals(80, orbit.pitch(), 0.001);
        orbit.reset();
        orbit.update(-75, 55, 0);
        assertEquals(-75, orbit.yaw(), 0.001);
        assertEquals(55, orbit.pitch(), 0.001);
    }

    @Test void foregroundCutPreservesFloorAndBackground() {
        assertTrue(PreviewOrbit.cuts(0,0,2,0,0,4.2,-1,1.15));
        assertTrue(PreviewOrbit.cuts(0.9,-0.5,0.5,0,0,4.2,-1,1.15));
        assertFalse(PreviewOrbit.cuts(0,-1.1,2,0,0,4.2,-1,1.15));
        assertFalse(PreviewOrbit.cuts(0,0,4.3,0,0,4.2,-1,1.15));
        assertFalse(PreviewOrbit.cuts(2,0,2,0,0,4.2,-1,1.15));
        assertFalse(PreviewOrbit.cuts(0,0,-0.5,0,0,4.2,-1,1.15));
    }
}
