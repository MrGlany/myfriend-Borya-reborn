package net.donila.friend.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SwingPoseTest {
    @Test void boundedPhaseAndSmoothEndpoints() {
        assertEquals(0f,SwingPose.phase(Float.NaN));
        assertEquals(0f,SwingPose.phase(-.1f));
        assertEquals(1f,SwingPose.phase(1.05f));
        assertEquals(.45f,SwingPose.phase(.45f));
        assertEquals(0f,SwingPose.weight(0));
        assertEquals(0f,SwingPose.weight(1));
        assertEquals(1f,SwingPose.weight(.5f));
        assertTrue(SwingPose.weight(.02f)>0 && SwingPose.weight(.02f)<1);
        assertTrue(SwingPose.weight(.98f)>0 && SwingPose.weight(.98f)<1);
    }
    @Test void mirrorDoesNotSwapTorsoOrHead() {
        assertEquals("leftArm",SwingPose.mirrorBone("rightArm"));
        assertEquals("rightArm",SwingPose.mirrorBone("leftArm"));
        assertEquals("leftLeg",SwingPose.mirrorBone("rightLeg"));
        assertEquals("head",SwingPose.mirrorBone("head"));
        assertEquals("body",SwingPose.mirrorBone("body"));
    }
}
