package net.donila.friend.client.skills;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BoryaPagesTest {
    @Test void allRealSkillsAppearExactlyOnceAndOnlyToolsHaveLinks(){
        Set<String> seen=new HashSet<>();
        for(var p:BoryaPages.values()){
            for(String id:p.ids){
                assertTrue(seen.add(id),id);
                assertTrue(p.x(id)>=28&&p.x(id)<=342);
                assertTrue(p.y(id)-BoryaPages.NODE_RADIUS>=BoryaPages.BODY_TOP+2);
                assertTrue(p.labelTop(id)+BoryaPages.LABEL_HEIGHT<=BoryaPages.BODY_BOTTOM-6);
                assertEquals(1,p.reveal(id,600),.001);
                for(String b:p.ids){
                    assertEquals(p.tool(id)&&p.tool(b)&&p.ids.indexOf(b)==p.ids.indexOf(id)+1,p.linked(id,b));
                    if(!b.equals(id))assertTrue(Math.hypot(p.x(b)-p.x(id),p.y(b)-p.y(id))>=49,"medallions overlap: "+id+" / "+b);
                }
            }
            assertSame(p,BoryaPages.tab(BoryaPages.TAB_X+BoryaPages.TAB_W*p.ordinal()+40,60));
        }
        assertEquals(Set.of("и1","и2","и3","и4","и5","бой","шахта","добыча","фонарик","грядка","звери","удача","сила","быстро","долгожитель","рыбалка","дозор","защита","подарки","улов","nether_travel"),seen);
        assertNull(BoryaPages.tab(360,60));assertNull(BoryaPages.tab(45,71));
    }
    @Test void captionsAndHoverTargetsDoNotOverlapAndNetherNoticeIsSeparate(){
        for(var p:BoryaPages.values())for(String id:p.ids){
            int x=p.x(id),y=p.y(id),top=p.labelTop(id),half=p.labelWidth(id)/2;
            assertTrue(p.contains(id,x,y));
            assertTrue(p.contains(id,x,top+10));
            assertTrue(x-half>=10&&x+half<=360,id);
            assertTrue(top>y+BoryaPages.NODE_RADIUS,id);
            for(String other:p.ids){
                if(id.equals(other))continue;
                int ox=p.x(other),oy=p.y(other),ot=p.labelTop(other),oh=p.labelWidth(other)/2;
                assertTrue(Math.abs(x-ox)>=half+oh||top>=ot+BoryaPages.LABEL_HEIGHT||ot>=top+BoryaPages.LABEL_HEIGHT,
                        "caption overlap "+id+" / "+other);
                assertTrue(Math.abs(x-ox)>=half+BoryaPages.NODE_RADIUS||top>=oy+BoryaPages.NODE_RADIUS||top+BoryaPages.LABEL_HEIGHT<=oy-BoryaPages.NODE_RADIUS,
                        "caption intersects medallion "+id+" / "+other);
                assertFalse(p.contains(other,x,y),id);
                assertFalse(p.contains(other,x,top+10),id);
            }
        }
        var nether=BoryaPages.NETHER;
        assertTrue(nether.labelTop("nether_travel")+BoryaPages.LABEL_HEIGHT<=BoryaPages.NETHER_NOTICE_Y-2);
        assertFalse(nether.contains("nether_travel",60,94));
        assertFalse(nether.contains("nether_travel",310,94));
    }
    @Test void skillRowsUseTheMenuSpaceSymmetrically(){
        for(var p:BoryaPages.values()){
            for(int y:p.ids.stream().map(p::y).distinct().toList()){
                var row=p.ids.stream().filter(id->p.y(id)==y).toList();
                assertEquals(370,p.x(row.getFirst())+p.x(row.getLast()),p.name());
                for(int i=2;i<row.size();i++)
                    assertEquals(p.x(row.get(1))-p.x(row.get(0)),p.x(row.get(i))-p.x(row.get(i-1)));
            }
        }
        assertEquals(1,BoryaPages.NETHER.ids.size());
        assertEquals(BoryaPages.HOME.y("подарки"),BoryaPages.HOME.y("грядка"));
        assertEquals(BoryaPages.EXPLORE.y("дозор"),BoryaPages.EXPLORE.y("бой"));
        for(var p:BoryaPages.values()){
            assertTrue(p.sceneTop()>p.captionBottom(),p.name());
            assertTrue(p.sceneTop()<BoryaPages.BODY_BOTTOM-30,p.name());
            for(String id:p.ids)assertFalse(p.contains(id,p.x(id),p.sceneTop()),id);
        }
        assertTrue(BoryaPages.NETHER.sceneTop()>BoryaPages.NETHER_NOTICE_Y+11);
    }
    @Test void onlyRealToolLevelsLinkAndOtherSkillsStayIndependent(){
        assertTrue(BoryaPages.TOOLS.linked("и4","и5"));
        assertFalse(BoryaPages.TOOLS.linked("и5","защита"));
        assertFalse(BoryaPages.TOOLS.linked("защита","сила"));
        assertFalse(BoryaPages.NETHER.linked("nether_travel","nether_reserved_1_1"));
    }
}
