package net.donila.friend.client.skills;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BoryaBackdropMotionTest {
    @Test void portalAndCropsOnlyAnimateAfterConfirmedOwnership(){
        assertEquals(0,BoryaBackdropMotion.reveal(false,100L,2000));
        assertEquals(0,BoryaBackdropMotion.reveal(true,100L,99));
        assertEquals(0,BoryaBackdropMotion.reveal(true,100L,100));
        assertEquals(.5,BoryaBackdropMotion.reveal(true,100L,625),.001);
        assertEquals(1,BoryaBackdropMotion.reveal(true,100L,1150));
        assertEquals(1,BoryaBackdropMotion.reveal(true,null,100));
        assertEquals(0,BoryaBackdropMotion.reveal(false,null,100));
    }
    @Test void portalParticlesStayInTheApertureAndRipplesInThePond(){
        for(long now=0;now<16000;now+=37){
            for(int i=0;i<20;i++){
                int x=BoryaBackdropMotion.portalX(now,i),y=BoryaBackdropMotion.portalY(now,i);
                assertTrue(x>=BoryaBackdropMotion.PORTAL_X&&x+2<=BoryaBackdropMotion.PORTAL_X+BoryaBackdropMotion.PORTAL_W);
                assertTrue(y>=BoryaBackdropMotion.PORTAL_Y&&y+2<=BoryaBackdropMotion.PORTAL_Y+BoryaBackdropMotion.PORTAL_H);
                double pulse=BoryaBackdropMotion.pulse(now,x,y);
                assertTrue(pulse>=0&&pulse<=1);
            }
            for(int i=0;i<7;i++){
                int x=BoryaBackdropMotion.rippleX(now,i),y=BoryaBackdropMotion.rippleY(i);
                assertTrue(x>=250&&x+7<=326);
                assertTrue(y>=190&&y<=208);
            }
        }
        assertTrue(BoryaBackdropMotion.PORTAL_Y>BoryaPages.NETHER.sceneTop());
        assertTrue(190>BoryaPages.HOME.sceneTop());
    }
}
