package com.magicboom.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RadialLayoutTest {
    @Test
    void upIsTheFirstSlot() {
        assertEquals(0, RadialLayout.segment(0, -40));
        assertEquals(0, RadialLayout.segment(20, -40));
    }

    @Test
    void lowerRightIsTheSecondSlot() {
        assertEquals(1, RadialLayout.segment(40, 30));
        assertEquals(1, RadialLayout.segment(40, 0));
    }

    @Test
    void lowerLeftIsTheThirdSlot() {
        assertEquals(2, RadialLayout.segment(-40, 30));
        assertEquals(2, RadialLayout.segment(-40, 0));
    }

    @Test
    void theCentreSelectsNothing() {
        assertEquals(-1, RadialLayout.segment(0, 0));
        assertEquals(-1, RadialLayout.segment(10, -10));
    }

    @Test
    void labelsSitInTheMiddleOfTheirSegment() {
        // Slot 0 straight up, slots 1 and 2 at 120 degrees either side.
        assertEquals(0, RadialLayout.labelX(0, 60));
        assertEquals(-60, RadialLayout.labelY(0, 60));
        assertEquals(52, RadialLayout.labelX(1, 60));
        assertEquals(30, RadialLayout.labelY(1, 60));
        assertEquals(-52, RadialLayout.labelX(2, 60));
    }
}
