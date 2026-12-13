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
                assertTrue(p.y(id)>=90&&p.y(id)<=192);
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
    @Test void onlyRealToolLevelsLinkAndOtherSkillsStayIndependent(){
        assertTrue(BoryaPages.TOOLS.linked("и4","и5"));
        assertFalse(BoryaPages.TOOLS.linked("и5","защита"));
        assertFalse(BoryaPages.TOOLS.linked("защита","сила"));
        assertFalse(BoryaPages.NETHER.linked("nether_travel","nether_reserved_1_1"));
    }
}
