package net.donila.friend.debug;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class ReplayInputTest {
    @Test void boundedLinesAndCrLf() throws IOException {
        try (var in = new ReplayInput(new StringReader("a\r\nb\nlast"), 100, 8, 3)) {
            assertEquals("a", in.readLine());
            assertEquals("b", in.readLine());
            assertEquals("last", in.readLine());
            assertNull(in.readLine());
        }
        try (var in = new ReplayInput(new StringReader("123456"), 100, 5, 3)) {
            assertThrows(IOException.class, in::readLine);
        }
    }

    @Test void decodedSizeAndLineCountAreBounded() throws IOException {
        try (var in = new ReplayInput(new StringReader("abc\ndef"), 5, 8, 3)) {
            assertEquals("abc", in.readLine());
            assertThrows(IOException.class, in::readLine);
        }
        try (var in = new ReplayInput(new StringReader("a\nb"), 100, 8, 1)) {
            assertEquals("a", in.readLine());
            assertThrows(IOException.class, in::readLine);
        }
    }

    @Test void frameGapsAndDuplicatesCannotExpandUnboundedly() {
        assertEquals(0, ReplayInput.frameIndex(-1, 0, 100));
        assertEquals(4, ReplayInput.frameIndex(100, 2, 104));
        assertThrows(IllegalArgumentException.class, () -> ReplayInput.frameIndex(100, 2, 101));
        assertThrows(IllegalArgumentException.class, () -> ReplayInput.frameIndex(100, 2, 99));
        assertThrows(IllegalArgumentException.class, () -> ReplayInput.frameIndex(100, 2, 900000));
        assertThrows(IllegalArgumentException.class, () -> ReplayInput.frameIndex(-1, 0, Integer.MAX_VALUE));
    }

    @Test void nonFiniteAndOutOfWorldValuesRejected() {
        assertEquals(-123.25, ReplayInput.coordinate("-123.25"));
        assertEquals(1.25f, ReplayInput.finiteFloat("1.25"));
        assertThrows(IllegalArgumentException.class, () -> ReplayInput.coordinate("NaN"));
        assertThrows(IllegalArgumentException.class, () -> ReplayInput.coordinate("Infinity"));
        assertThrows(IllegalArgumentException.class, () -> ReplayInput.coordinate("30000001"));
        assertThrows(IllegalArgumentException.class, () -> ReplayInput.finiteFloat("NaN"));
    }

    @Test void simultaneousTraceFilesNeverOverwrite(@TempDir Path directory) throws IOException {
        var a = TraceFiles.open(directory, "same-second", "first\n");
        var b = TraceFiles.open(directory, "same-second", "second\n");
        try (var aw = a.writer(); var bw = b.writer()) {
            assertNotEquals(a.path(), b.path());
            aw.write("A");
            bw.write("B");
        }
        assertEquals("first\nA", Files.readString(a.path()));
        assertEquals("second\nB", Files.readString(b.path()));
    }
}
