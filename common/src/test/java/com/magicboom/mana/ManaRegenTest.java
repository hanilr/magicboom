package com.magicboom.mana;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManaRegenTest {
    private static final double EPSILON = 1.0E-9;

    @Test
    void regeneratesOneManaPerSecond() {
        ManaRegen regen = new ManaRegen(1.0, 0.2);
        ManaPool pool = ManaPool.empty(10.0);
        for (int tick = 0; tick < ManaRegen.TICKS_PER_SECOND; tick++) {
            pool = regen.tick(pool);
        }
        assertEquals(1.0, pool.current(), EPSILON);
    }

    @Test
    void regenerationStopsAtMaximum() {
        ManaRegen regen = new ManaRegen(1.0, 0.2);
        ManaPool pool = new ManaPool(9.9, 10.0);
        for (int tick = 0; tick < ManaRegen.TICKS_PER_SECOND; tick++) {
            pool = regen.tick(pool);
        }
        assertEquals(10.0, pool.current(), EPSILON);
    }

    @Test
    void fullPoolDoesNotChange() {
        ManaRegen regen = new ManaRegen(1.0, 0.2);
        assertEquals(10.0, regen.tick(ManaPool.full(10.0)).current(), EPSILON);
    }

    @Test
    void overchargeDrainsBackToMaximum() {
        ManaRegen regen = new ManaRegen(1.0, 0.2);
        ManaPool pool = new ManaPool(12.0, 10.0);
        // Two mana of overcharge drains at 0.2 per second, so ten seconds plus a tick of slack.
        for (int tick = 0; tick < 10 * ManaRegen.TICKS_PER_SECOND + 5; tick++) {
            pool = regen.tick(pool);
        }
        assertEquals(10.0, pool.current(), EPSILON);
    }

    @Test
    void overchargeDoesNotRegenerate() {
        ManaRegen regen = new ManaRegen(1.0, 0.2);
        ManaPool pool = new ManaPool(11.0, 10.0);
        assertTrue(regen.tick(pool).current() < pool.current());
    }

    @Test
    void negativeRatesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ManaRegen(-1.0, 0.2));
        assertThrows(IllegalArgumentException.class, () -> new ManaRegen(1.0, -0.2));
    }
}
