
package com.noisebarrier;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BarrierSegmentTest {

    @Test
    void storesCorrectValues() {
        BarrierSegment barrier =
                new BarrierSegment("B1", 0, 0, 3, 4, 5);

        assertEquals("B1", barrier.getId());
        assertEquals(5.0, barrier.getLength(), 0.000001);
        assertEquals(5.0, barrier.getCost());
    }

    @Test
    void rejectsZeroLengthBarrier() {
        assertThrows(IllegalArgumentException.class, () ->
                new BarrierSegment("B1", 2, 3, 2, 3, 5));
    }

    @Test
    void rejectsInvalidCost() {
        assertThrows(IllegalArgumentException.class, () ->
                new BarrierSegment("B1", 0, 0, 10, 0, -5));
    }

    @Test
    void rejectsBlankId() {
        assertThrows(IllegalArgumentException.class, () ->
                new BarrierSegment("", 0, 0, 10, 0, 10));
    }
}
