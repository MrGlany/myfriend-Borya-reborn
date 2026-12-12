package net.donila.friend.client.skills;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FightSceneMotionTest {
    @Test void nodesAppearInTheirOriginalColumnAndRowOrder() {
        for(int col=1;col<=5;col++) for(int row=0;row<4;row++) {
            double start=FightSceneMotion.nodeStart(col,row);
            assertEquals(0.0,FightSceneMotion.nodeProgress(start-1,col,row));
            assertEquals(.5,FightSceneMotion.nodeProgress(start+300,col,row));
            assertEquals(1.0,FightSceneMotion.nodeProgress(start+600,col,row));
            if(col<5) assertTrue(start<FightSceneMotion.nodeStart(col+1,row));
            if(row<3) assertTrue(start<FightSceneMotion.nodeStart(col,row+1));
        }
    }

    @Test void sceneAndOriginalTreeFitEvenAtSmallFramebufferSizes() {
        assertTrue(FightSceneMotion.SCENE_TOP>235);
        assertTrue(FightSceneMotion.GROUND+14<=FightSceneMotion.HEIGHT-9);
        for(int[] resolution:new int[][]{{640,360},{1280,720},{1920,1080},{2560,1440}}) {
            double scale=FightSceneMotion.pixelScale(resolution[0],resolution[1]);
            assertTrue(scale*FightSceneMotion.WIDTH<=resolution[0]);
            assertTrue(scale*FightSceneMotion.HEIGHT<=resolution[1]);
        }
        for(int col=1;col<=5;col++) {
            int cx=FightSceneMotion.center(col);
            assertTrue(cx-34>=9 && cx+34<=361);
        }
    }

    @Test void equipmentAppearsOnlyForItsActualPurchasedNode() {
        for(int row=0;row<4;row++) {
            assertEquals(0.0,FightSceneMotion.visibility(0,row,row,1,1));
            assertEquals(0.0,FightSceneMotion.visibility(1<<row,row,row,0,1));
            assertEquals(.5,FightSceneMotion.visibility(1<<row,row,row,
                    FightSceneMotion.purchaseProgress(350),1),.001);
            assertEquals(1.0,FightSceneMotion.visibility(1<<row,row,row,
                    FightSceneMotion.purchaseProgress(700),1));
            assertEquals(1.0,FightSceneMotion.visibility(1<<row,row,(row+1)%4,0,1));
        }
    }

    @Test void movementAndDustAreBoundedWithinEachTrainingScene() {
        for(int col=1;col<=5;col++) {
            boolean moved=false;
            for(long t=0;t<5600;t+=17) {
                double strike=FightSceneMotion.strike(col,t);
                assertTrue(strike>=0 && strike<=1);
                assertEquals(strike,FightSceneMotion.strike(col,t+2800),.0001);
                moved|=strike>.9;
                for(int i=0;i<3;i++) {
                    var dust=FightSceneMotion.dust(col,i,t);
                    assertTrue(Math.abs(dust.x()-FightSceneMotion.center(col))<=29);
                    assertTrue(dust.y()>=FightSceneMotion.GROUND-20 && dust.y()<FightSceneMotion.GROUND);
                    assertTrue(dust.alpha()>=0 && dust.alpha()<=140);
                    assertTrue(Math.abs(FightSceneMotion.flagWave(col,i,t))<=2);
                }
            }
            assertTrue(moved);
        }
    }
}
