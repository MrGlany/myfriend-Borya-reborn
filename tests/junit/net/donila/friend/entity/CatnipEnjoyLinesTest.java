package net.donila.friend.entity;

import java.util.HashSet;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class CatnipEnjoyLinesTest {
    @Test void allVariantsPlayOncePerCycleWithoutBoundaryRepeats() {
        var lines = new CatnipEnjoyLines();
        var random = new Random(2048);
        String previous = null;
        for (int cycle = 0; cycle < 30; cycle++) {
            var seen = new HashSet<String>();
            for (int i = 0; i < CatnipEnjoyLines.COUNT; i++) {
                String line = lines.next(random::nextInt);
                assertNotEquals(previous, line);
                assertTrue(seen.add(line), "duplicate variant within cycle");
                previous = line;
            }
            for (int i = 0; i < 24; i++) assertTrue(seen.contains("mcfriend.catnip.enjoy." + i));
        }
    }

    @Test void companionsHaveIndependentPools() {
        var a = new CatnipEnjoyLines();
        var b = new CatnipEnjoyLines();
        String first = a.next(bound -> 0);
        assertNotEquals(first, a.next(bound -> 0));
        assertEquals(first, b.next(bound -> 0));
    }
}
