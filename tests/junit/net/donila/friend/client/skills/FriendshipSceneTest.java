package net.donila.friend.client.skills;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FriendshipSceneTest {
    @Test void visibleHeartBoundsAreCenteredAtEveryHoverScale() {
        for (int size = 1; size <= 40; size++) {
            for (float center : new float[]{45, 108, 157, 325}) {
                float origin = FriendshipScene.spriteOrigin(center, size);
                float left = origin + 2f * size / 32f;
                float right = origin + 29f * size / 32f;
                assertEquals(center, (left + right) / 2f, 0.0001f);
            }
        }
    }

    @Test void eachTierHasItsOwnGrowingBouquetWithinTheCard() {
        for (int col = 1; col <= FriendshipScene.COLUMNS; col++) {
            assertEquals(45 + (col - 1) * 70, FriendshipScene.center(col));
            var flowers = FriendshipScene.bouquet(col);
            assertEquals(col, flowers.size());
            for (int i = 0; i < flowers.size(); i++) {
                var flower = flowers.get(i);
                assertTrue(Math.abs(flower.x()) + 8 + 1 <= 29);
                assertTrue(flower.y() - 8 >= FriendshipScene.CARD_TOP);
                assertTrue(flower.y() + 8 <= FriendshipScene.CARD_BOTTOM);
                assertEquals(0.0, FriendshipScene.flowerReveal(col, i, 0));
                assertEquals(1.0, FriendshipScene.flowerReveal(col, i, 1));
                assertEquals(0.5, FriendshipScene.flowerReveal(col, i, (i + 0.5) / col), 0.001);
            }
        }
    }

    @Test void lockedCardsAndOtherTiersDoNotAnimateAsPurchased() {
        var animation = new BranchAnimation();
        animation.start(1000);
        animation.purchased(5, 2000);
        assertEquals(0.0, animation.reveal(5, true, 2000));
        assertEquals(0.0, animation.reveal(5, false, 2350));
        assertEquals(0.5, animation.reveal(5, true, 2350), 0.001);
        assertEquals(1.0, animation.reveal(5, true, 2700));
        assertEquals(1.0, animation.reveal(4, true, 2350));
        assertEquals(0.0, FriendshipScene.flowerReveal(5, 0, Double.NaN));
    }

    @Test void pulseAndAmbientMotesStayBoundedAcrossCycles() {
        for (int col = 1; col <= 5; col++) {
            boolean beat = false;
            for (long t = 0; t < 9000; t += 13) {
                double pulse = FriendshipScene.pulse(col, t);
                assertTrue(pulse >= 1 && pulse <= 1.111);
                assertEquals(pulse, FriendshipScene.pulse(col, t + 1800), 0.0001);
                beat |= pulse > 1.08;
                for (int i = 0; i < 2; i++) {
                    var mote = FriendshipScene.mote(col, i, t);
                    assertTrue(Math.abs(mote.x()) <= 23);
                    assertTrue(mote.y() >= 152 && mote.y() <= 206);
                    assertTrue(mote.alpha() >= 0 && mote.alpha() <= 155);
                }
            }
            assertTrue(beat);
        }
    }
}
