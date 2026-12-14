package net.donila.friend.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class CatnipPoseTest {
    @Test void feetNeverPassBelowGroundDuringSeat() {
        for(float t=1;t<=140;t+=0.1f) {
            float angle=CatnipPose.leg(t);
            float bottom=12+CatnipPose.hipDrop(angle)+12*(float)Math.cos(angle)+2*Math.abs((float)Math.sin(angle));
            // The tiny initial rotation has an unshifted maximum of 0.17 model pixels.
            assertTrue(bottom<=24.18f,"floor at "+t+": "+bottom);
            assertTrue(Float.isFinite(CatnipPose.bodyPitch(t)));
        }
        assertEquals(0,CatnipPose.sit(1));
        assertEquals(0,CatnipPose.sit(140));
    }
    @Test void seatedFeetSpreadOutwardInsteadOfCrossing() {
        // ModelPart applies Ry * Rx when roll is zero.
        // Vanilla leg pivots: right X=-1.9, left X=+1.9; leg length=12.
        for (float t=1;t<=140;t+=0.1f) {
            double forward=12*Math.sin(CatnipPose.leg(t));
            double rightYaw=CatnipPose.rightLegYaw(t), leftYaw=CatnipPose.leftLegYaw(t);
            double rightX=-1.9+forward*Math.sin(rightYaw);
            double leftX=1.9+forward*Math.sin(leftYaw);
            assertTrue(rightX<=-1.9+1e-6 && leftX>=1.9-1e-6,"feet turn inward at "+t);
            if (CatnipPose.sit(t)>=0.99f) {
                // Include the inflated trousers (4.5 pixels wide and deep).
                double rightHalf=2.25*(Math.abs(Math.cos(rightYaw))+Math.abs(Math.cos(CatnipPose.leg(t))*Math.sin(rightYaw)));
                double leftHalf=2.25*(Math.abs(Math.cos(leftYaw))+Math.abs(Math.cos(CatnipPose.leg(t))*Math.sin(leftYaw)));
                assertTrue(leftX-leftHalf>rightX+rightHalf+1.0,"seated feet overlap");
            }
        }
        assertEquals(0f,CatnipPose.rightLegYaw(1),1e-6f);
        assertEquals(0f,CatnipPose.leftLegYaw(140),1e-6f);
    }
    @Test void leafCenterStaysBelowEyeLineDuringChewing() {
        // Rotation order of ModelPart: Rz * Ry * Rx. Compare to the head's
        // lower/front eye boundary in the same model coordinates.
        for(float t=60;t<94;t+=0.25f) {
            double p=CatnipPose.leftPitch(t),y=CatnipPose.leftYaw(t),z=CatnipPose.leftRoll(t);
            double a=CatnipPose.GRIP_Y*Math.cos(p)-CatnipPose.GRIP_Z*Math.sin(p);
            double b=CatnipPose.GRIP_Y*Math.sin(p)+CatnipPose.GRIP_Z*Math.cos(p);
            double x=b*Math.sin(y);
            double leafY=2.5*Math.cos(CatnipPose.bodyPitch(t))+a*Math.cos(z)+x*Math.sin(z);
            assertTrue(leafY>-1.0,"leaf too high at "+t+" "+leafY);
            assertTrue(CatnipPose.LEAF_SCALE<=0.30f);
        }
    }
    @Test void clockInterpolatesSparseTrackingWithoutJumpingBack() {
        var clock=new CatnipScene.VisualClock();
        float last=0;
        for(int tick=1;tick<=140;tick++) {
            int server=1+4*((tick-1)/4);
            clock.advance(server);
            float a=clock.sample(server,0),b=clock.sample(server,0.5f),c=clock.sample(server,1);
            assertTrue(a>=last-0.001f && b>=a && c>=b);
            assertTrue(c-a<=1.36f && c<=server+4.01f);
            last=c;
        }
        clock.advance(0);
        assertEquals(0,clock.sample(0,0.5f));
    }
}
