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
    @Test void duplicateTrackerIdsRejected() {
        boolean[] seen = new boolean[255];
        WindowPacketValidation.tracked(seen,254);
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.tracked(seen,254));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.tracked(seen,255));
    }
    @Test void nonFiniteCoordinatesAndAnglesRejected() {
        assertDoesNotThrow(() -> WindowPacketValidation.position(-30_000_000, 320, 30_000_000));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.position(Double.NaN,0,0));
        assertThrows(IllegalArgumentException.class, () -> WindowPacketValidation.angles(Float.POSITIVE_INFINITY));
    }
}
