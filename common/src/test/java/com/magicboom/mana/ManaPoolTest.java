package com.magicboom.mana;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ManaPoolTest {
    @Test
    void spendDeductsMana() {
        assertEquals(6.0, ManaPool.full(10.0).spend(4.0).current());
    }

    @Test
    void cannotSpendMoreThanAvailable() {
        ManaPool pool = ManaPool.empty(10.0);
        assertFalse(pool.canSpend(0.5));
        assertThrows(IllegalArgumentException.class, () -> pool.spend(0.5));
    }

    @Test
    void restoreStopsAtMaximum() {
        assertEquals(10.0, ManaPool.empty(10.0).restore(25.0).current());
    }

    @Test
    void overchargeAboveMaximumIsKept() {
        assertEquals(12.0, new ManaPool(12.0, 10.0).current());
    }

    @Test
    void shrinkingTheMaximumPullsCurrentDown() {
        assertEquals(6.0, new ManaPool(9.0, 10.0).withMax(6.0).current());
    }

    @Test
    void changingTheMaximumKeepsOvercharge() {
        ManaPool pool = new ManaPool(14.0, 10.0).withMax(12.0);
        assertEquals(14.0, pool.current());
        assertEquals(12.0, pool.max());
    }

    @Test
    void loweringTheMaximumNeverCreatesOvercharge() {
        assertEquals(8.0, ManaPool.full(10.0).withMax(8.0).current());
    }

    @Test
    void withCurrentClampsAtZero() {
        assertEquals(0.0, new ManaPool(5.0, 10.0).withCurrent(-3.0).current());
    }

    @Test
    void negativeValuesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ManaPool(-1.0, 10.0));
        assertThrows(IllegalArgumentException.class, () -> new ManaPool(0.0, -1.0));
    }
}
