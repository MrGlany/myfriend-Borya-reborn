package net.donila.friend.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ClientSessionTest {
    @Test void queuedWorkNeverCrossesPlayerWorldOrConnection() {
        Object player=new Object(),world=new Object(),conn=new Object();
        var session=new ClientSession(player,world,conn);
        assertTrue(session.live(player,world,conn));
        assertFalse(session.live(new Object(),world,conn));
        assertFalse(session.live(player,new Object(),conn));
        assertFalse(session.live(player,world,new Object()));
        assertFalse(session.live(null,world,conn));
        assertFalse(new ClientSession(null,null,null).live(null,null,null));
    }
}
