package net.donila.friend.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RequestQuantityTest {
    @Test void manualInputOnlyAcceptsBoundedIntegers() {
        assertTrue(RequestQuantity.digits(""));
        assertTrue(RequestQuantity.digits("128"));
        assertFalse(RequestQuantity.digits("2a"));
        assertFalse(RequestQuantity.digits("-1"));
        assertFalse(RequestQuantity.digits("1000"));
        assertEquals(1,RequestQuantity.valid("1"));
        assertEquals(128,RequestQuantity.valid("128"));
        assertEquals(20,RequestQuantity.valid("020"));
        for(String invalid:new String[]{"","0","129","999","abc","-1","1000"})
            assertEquals(-1,RequestQuantity.valid(invalid));
    }

    @Test void quickButtonsAreRelativeAndRespectBounds() {
        assertEquals(36,RequestQuantity.adjust("20",16));
        assertEquals(52,RequestQuantity.adjust("20",32));
        assertEquals(84,RequestQuantity.adjust("20",64));
        assertEquals(4,RequestQuantity.adjust("20",-16));
        assertEquals(32,RequestQuantity.adjust("96",-64));
        assertEquals(64,RequestQuantity.adjust("96",-32));
        assertEquals(128,RequestQuantity.adjust("100",64));
        assertEquals(1,RequestQuantity.adjust("20",-64));
        assertEquals(16,RequestQuantity.adjust("",16));
        assertEquals(128,RequestQuantity.adjust("999",-64));
        assertEquals(21,RequestQuantity.adjust("20",1));
        assertEquals(19,RequestQuantity.adjust("20",-1));
    }
}
