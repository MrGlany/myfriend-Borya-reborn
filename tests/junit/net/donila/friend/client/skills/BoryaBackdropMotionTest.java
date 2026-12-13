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

    @Test void sceneMotionIsBoundedAndContinuousAtLoopSeams(){
        assertEquals(BoryaBackdropMotion.CART_MIN,BoryaBackdropMotion.cartX(0));
        assertEquals(BoryaBackdropMotion.CART_MAX,BoryaBackdropMotion.cartX(4500));
        assertEquals(BoryaBackdropMotion.cartX(0),BoryaBackdropMotion.cartX(9000));
        assertEquals(BoryaBackdropMotion.sheepX(0),BoryaBackdropMotion.sheepX(6800));
        for(long now=0;now<27000;now+=17){
            int cart=BoryaBackdropMotion.cartX(now),sheep=BoryaBackdropMotion.sheepX(now);
            assertTrue(cart>=24&&cart+26<=360);
            assertTrue(sheep-13>=10&&sheep+15<=145);
            assertTrue(BoryaBackdropMotion.fishX(now)>=292&&BoryaBackdropMotion.fishX(now)<=310);
            assertTrue(BoryaBackdropMotion.fishY(now)>=184&&BoryaBackdropMotion.fishY(now)<=204);
            assertTrue(BoryaBackdropMotion.fishJump(now)>=0&&BoryaBackdropMotion.fishJump(now)<=1);
        }
        assertEquals(0,BoryaBackdropMotion.fishJump(1100),.001);
        assertEquals(1,BoryaBackdropMotion.fishJump(525),.001);
        assertEquals(0x00123456,BoryaBackdropMotion.color(0x123456,0));
        assertEquals(0xFF123456,BoryaBackdropMotion.color(0x123456,1));
    }

    @Test void workshopDisplaysOnlyHighestUnlockedAxeAndKeepsEffectsInScene(){
        var values=new java.util.HashMap<String,Double>();
        java.util.function.ToDoubleFunction<String> skill=id->values.getOrDefault(id,0.0);
        assertEquals(0,BoryaBackdropMotion.axeTier(skill));
        for(int i=1;i<=5;i++){
            values.put("и"+i,.1);
            assertEquals(i,BoryaBackdropMotion.axeTier(skill));
            values.put("и"+i,1.0);
            assertEquals(i,BoryaBackdropMotion.axeTier(skill));
        }
        values.clear();
        assertEquals(0,BoryaBackdropMotion.axeTier(skill));
        for(long now=0;now<3600;now+=33)for(int col=0;col<BoryaBackdropMotion.FIRE_W;col++){
            assertEquals(0,BoryaBackdropMotion.fireHeight(now,col,0));
            assertTrue(BoryaBackdropMotion.fireHeight(now,col,.5)<=BoryaBackdropMotion.fireHeight(now,col,1));
        }
        int caption=BoryaPages.TOOLS.captionBottom();
        assertTrue(BoryaBackdropMotion.AXE_BASE-12>=caption);
        assertTrue(BoryaBackdropMotion.ARMOR_BASE-34>=caption);
        assertTrue(BoryaBackdropMotion.ARMOR_BASE+2<BoryaPages.BODY_BOTTOM);
        assertTrue(BoryaBackdropMotion.ARMOR_X+11<BoryaPages.BODY_RIGHT);
    }
    @Test void fireplaceFlameStaysCenteredAndConnectedToTheHearth(){
        assertEquals(2*BoryaBackdropMotion.FIRE_OPEN_X+BoryaBackdropMotion.FIRE_OPEN_W,
                2*BoryaBackdropMotion.FIRE_X+BoryaBackdropMotion.FIRE_W);
        assertTrue(BoryaBackdropMotion.FIRE_BASE<BoryaBackdropMotion.FIRE_OPEN_Y+BoryaBackdropMotion.FIRE_OPEN_H);
        boolean varies=false;
        for(long now=0;now<7200;now+=23)for(int col=0;col<BoryaBackdropMotion.FIRE_W;col++){
            int h=BoryaBackdropMotion.fireHeight(now,col,1);
            assertTrue(h>=2);
            assertTrue(BoryaBackdropMotion.FIRE_BASE-h>BoryaBackdropMotion.FIRE_OPEN_Y);
            assertEquals(h,BoryaBackdropMotion.fireHeight(now+3600,col,1));
            varies|=h!=BoryaBackdropMotion.fireHeight(0,col,1);
        }
        assertTrue(varies);
    }
    @Test void paintedSceneryContainsNoDetachedOreDotsAndHasCenteredHearth() throws java.io.IOException {
        try(var in=getClass().getResourceAsStream("/assets/mcfriend/textures/gui/skills/borya/explore.png")){
            assertNotNull(in);
            var im=javax.imageio.ImageIO.read(in);
            assertEquals(374,im.getWidth());assertEquals(253,im.getHeight());
            for(int y=165;y<218;y++)for(int x=70;x<335;x++){
                int rgb=im.getRGB(x,y)&0xffffff;
                assertTrue(rgb!=0x8B9C9C&&rgb!=0x719A91,"detached ore speck "+x+","+y);
            }
        }
        try(var in=getClass().getResourceAsStream("/assets/mcfriend/textures/gui/skills/borya/tools.png")){
            assertNotNull(in);
            var im=javax.imageio.ImageIO.read(in);
            for(int y=195;y<221;y++){
                assertEquals(im.getRGB(149,y),im.getRGB(181,y),"asymmetric hearth jamb");
            }
        }
    }
}
