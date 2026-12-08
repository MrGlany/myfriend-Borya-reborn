package net.donila.friend.skills;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class SkillNumbersTest {
    @Test void exactThresholdsAndExtremeTime() {
        for(int i=1;i<=10000;i+=137) {
            long t=SkillNumbers.threshold(i);
            assertEquals(i,SkillNumbers.earned(t));
            assertEquals(i-1,SkillNumbers.earned(t-1));
        }
        int max=SkillNumbers.earned(Long.MAX_VALUE);
        assertTrue((long)max*(max+1L)<=Long.MAX_VALUE/3000);
        assertTrue((max+1L)*(max+2L)>Long.MAX_VALUE/3000);
        assertEquals(Long.MAX_VALUE,SkillNumbers.threshold(Integer.MAX_VALUE));
    }
    @Test void saturatedAwards() {
        assertEquals(Integer.MAX_VALUE,SkillNumbers.add(Integer.MAX_VALUE-1,10));
        assertEquals(7,SkillNumbers.add(7,-2));
        assertEquals(Long.MAX_VALUE,SkillNumbers.addLong(Long.MAX_VALUE-1,10));
    }
}
