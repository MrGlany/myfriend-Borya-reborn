package net.donila.friend.debug;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ReplayChangesTest {
    private final Map<String,String> world = new HashMap<>(Map.of("a","stone","b","dirt"));
    private final ReplayChanges.Access<String,String> access = new ReplayChanges.Access<>() {
        public String read(String key) { return world.get(key); }
        public boolean write(String key,String expected,String next) { return world.replace(key,expected,next); }
    };
    @Test void rewindAndStopRestoreActualOriginal() {
        var replay = new ReplayChanges<String,String>();
        assertTrue(replay.apply(access,"a","stone","log"));
        assertTrue(replay.apply(access,"a","log","air"));
        assertTrue(replay.apply(access,"a","air","log"));
        assertEquals(0,replay.restore(access));
        assertEquals("stone",world.get("a"));
    }
    @Test void externalEditsSurviveRewindAndStop() {
        var replay = new ReplayChanges<String,String>();
        assertTrue(replay.apply(access,"a","stone","air"));
        assertTrue(replay.apply(access,"b","dirt","air"));
        world.put("a","chest");
        assertFalse(replay.apply(access,"a","air","stone"));
        assertEquals(1,replay.restore(access));
        assertEquals("chest",world.get("a"));
        assertEquals("dirt",world.get("b"));
    }
    @Test void unavailableOrMismatchedCellIsNotWritten() {
        var replay = new ReplayChanges<String,String>();
        assertFalse(replay.apply(access,"missing","air","stone"));
        assertFalse(replay.apply(access,"a","dirt","air"));
        assertEquals("stone",world.get("a"));
        assertEquals(0,replay.restore(access));
    }
}
