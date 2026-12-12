package net.donila.friend.client.skills;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FightSceneMotionTest {
    @Test void nodesAppearInTheirOriginalColumnAndRowOrder() {
        for (int col = 1; col <= 5; col++) {
            for (int row = 0; row < 4; row++) {
                double start = FightSceneMotion.nodeStart(col, row);
                assertEquals(0, FightSceneMotion.nodeProgress(start - 1, col, row));
                assertEquals(0.5, FightSceneMotion.nodeProgress(start + 300, col, row));
                assertEquals(1, FightSceneMotion.nodeProgress(start + 600, col, row));
                assertEquals(1, FightSceneMotion.nodeProgress(Double.POSITIVE_INFINITY, col, row));
                if (col < 5) assertTrue(start < FightSceneMotion.nodeStart(col + 1, row));
                if (row < 3) assertTrue(start < FightSceneMotion.nodeStart(col, row + 1));
            }
        }
    }

    @Test void embersAreBoundedAndDoNotEnterAdjacentBays() {
        for (int col = 1; col <= 5; col++) {
            int left = 10 + (col - 1) * 70;
            for (int i = 0; i < 4; i++) {
                for (long now = 0; now < 4800; now += 17) {
                    var ember = FightSceneMotion.ember(col, i, now);
                    assertTrue(ember.x() >= left + 6 && ember.x() <= left + 61);
                    assertTrue(ember.y() >= 60 && ember.y() <= 229);
                    assertTrue(ember.alpha() >= 0 && ember.alpha() <= 135);
                    assertEquals(ember, FightSceneMotion.ember(col, i, now + 2400));
                }
            }
        }
    }
}
