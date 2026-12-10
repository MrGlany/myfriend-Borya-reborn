package net.donila.friend.client.okno;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class PreviewSessionTest {
    @Test void framesRemainBoundToOpeningAndCompanion() {
        Object handler = new Object(), player = new Object(), world = new Object(), conn = new Object();
        var session = new PreviewSession(handler,player,world,conn);
        assertTrue(session.live(handler,player,world,conn));
        assertFalse(session.frame(8));
        assertTrue(session.state(8));
        assertTrue(session.frame(8));
        assertFalse(session.state(9));
        assertFalse(session.frame(9));
        assertFalse(session.live(new Object(),player,world,conn));
        assertFalse(session.live(handler,new Object(),world,conn));
        assertFalse(session.live(handler,player,new Object(),conn));
        assertFalse(session.live(handler,player,world,new Object()));
        session.close();
        assertFalse(session.live(handler,player,world,conn));
        assertFalse(session.hasEntity());
        assertFalse(session.state(8));
        assertFalse(session.frame(8));
    }
}
