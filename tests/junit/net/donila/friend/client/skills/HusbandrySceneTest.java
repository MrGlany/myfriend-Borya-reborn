package net.donila.friend.client.skills;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class HusbandrySceneTest {
    @Test void pensRemainInsideTheExistingFiveNodeWindow() {
        for(int col=1;col<=5;col++) {
            int x=HusbandryScene.center(col);
            assertTrue(x-32>=9 && x+32<=361);
            assertEquals(2,HusbandryScene.residents(col).size());
            for(var a:HusbandryScene.residents(col)) {
                assertTrue(a.x()-16-2>=-29 && a.x()+16+2<=37);
                assertTrue(a.feet()<=HusbandryScene.FLOOR);
                assertTrue(a.feet()-29>=138);
            }
        }
        assertTrue(HusbandryScene.FLOOR+7<HusbandryScene.CAPTION);
        assertTrue(HusbandryScene.CAPTION+10<239);
    }

    @Test void residentsRevealOnlyAfterTheirOwnSkillIsAcquired() {
        var animation=new BranchAnimation();
        animation.start(0);
        for(int col=1;col<=5;col++) {
            assertEquals(0,HusbandryScene.residentReveal(animation.reveal(col,false,1000),0));
            assertEquals(0,HusbandryScene.residentReveal(animation.reveal(col,false,1000),1));
            animation.purchased(col,1000);
            assertEquals(0,HusbandryScene.residentReveal(animation.reveal(col,true,1000),0));
            assertEquals(1,HusbandryScene.residentReveal(animation.reveal(col,true,1700),1));
            assertTrue(HusbandryScene.residentReveal(.5,0)>HusbandryScene.residentReveal(.5,1));
        }
    }

    @Test void movementAndHeartsAreBoundedAndRepeat() {
        for(int col=1;col<=5;col++) {
            boolean fed=false, moved=false;
            for(long t=0;t<5600;t+=17) {
                fed|=HusbandryScene.feeding(col,t);
                for(int i=0;i<2;i++) {
                    var m=HusbandryScene.motion(col,i,t);
                    assertTrue(Math.abs(m.step())<=2);
                    assertTrue(m.head()>=0 && m.head()<=2);
                    assertTrue(Math.abs(m.tail())<=1);
                    moved|=m.step()!=0;
                    var h=HusbandryScene.heart(col,i,t);
                    assertTrue(h.x()>=0 && h.x()<=24 && h.y()>=154 && h.y()<=168);
                    assertTrue(h.alpha()>=0 && h.alpha()<=220);
                }
            }
            assertTrue(fed && moved);
        }
    }
}
