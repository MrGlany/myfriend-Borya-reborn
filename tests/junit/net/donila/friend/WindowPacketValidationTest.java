package net.donila.friend;

import net.donila.friend.okno.WindowPacketValidation;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class WindowPacketValidationTest {
    @Test void countsAreBoundedBeforeAllocation() {
        assertEquals(48, WindowPacketValidation.count(48,48,"entities"));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.count(-1,48,"entities"));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.count(Integer.MAX_VALUE,48,"entities"));
    }
    @Test void cumulativeSectionCacheIsBounded() {
        assertTrue(WindowPacketValidation.canCacheSection(74,false));
        assertFalse(WindowPacketValidation.canCacheSection(75,false));
        assertTrue(WindowPacketValidation.canCacheSection(75,true));
    }
    @Test void duplicateTrackerIdsRejected() {
        boolean[] seen = new boolean[255];
        WindowPacketValidation.tracked(seen,254);
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.tracked(seen,254));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.tracked(seen,255));
    }
    @Test void lightAndEntityIdentityValidated() {
        assertDoesNotThrow(() -> WindowPacketValidation.light(new byte[2048]));
        assertDoesNotThrow(() -> WindowPacketValidation.light(new byte[]{15}));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.light(new byte[]{16}));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.light(new byte[2]));
        var ids = new java.util.HashSet<Integer>();
        WindowPacketValidation.unique(ids, 7);
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.unique(ids,7));
    }
    @Test void nonFiniteCoordinatesAndAnglesRejected() {
        assertDoesNotThrow(() -> WindowPacketValidation.position(-30_000_000, 320, 30_000_000));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.position(Double.NaN,0,0));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.angles(Float.POSITIVE_INFINITY));
    }
}
