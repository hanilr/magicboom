package com.magicboom.mana;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManaTrackerTest {
    private static final ManaRegen REGEN = new ManaRegen(1.0, 0.2);

    @Test
    void regeneratesOneManaPerSecond() {
        ManaTracker tracker = new ManaTracker(ManaPool.empty(10.0));
        for (int i = 0; i < ManaRegen.TICKS_PER_SECOND; i++) {
            tracker.tick(REGEN);
        }
        assertEquals(1.0, tracker.pool().current(), 1e-9);
    }

    @Test
    void spendFailsWithoutChangingThePool() {
        ManaTracker tracker = new ManaTracker(new ManaPool(0.5, 10.0));
        assertFalse(tracker.spend(1.0));
        assertEquals(0.5, tracker.pool().current());
    }

    @Test
    void spendDeductsMana() {
        ManaTracker tracker = new ManaTracker(ManaPool.full(10.0));
        assertTrue(tracker.spend(4.0));
        assertEquals(6.0, tracker.pool().current());
    }

    @Test
    void spendForcesASync() {
        ManaTracker tracker = new ManaTracker(ManaPool.full(10.0));
        tracker.markSynced(0);
        tracker.spend(1.0);
        assertTrue(tracker.needsSync(1));
    }

    @Test
    void smallDriftDoesNotSync() {
        ManaTracker tracker = new ManaTracker(ManaPool.empty(10.0));
        tracker.markSynced(0);
        tracker.tick(REGEN);
        assertFalse(tracker.needsSync(5));
    }

    @Test
    void driftSyncsAtMostEveryFiveTicks() {
        ManaTracker tracker = new ManaTracker(ManaPool.empty(10.0));
        tracker.markSynced(0);
        tracker.tick(REGEN);
        tracker.tick(REGEN);
        assertFalse(tracker.needsSync(2));
        assertTrue(tracker.needsSync(5));
    }

    @Test
    void maxChangeSyncs() {
        ManaTracker tracker = new ManaTracker(ManaPool.full(10.0));
        tracker.markSynced(0);
        tracker.set(tracker.pool().withMax(12.0));
        assertTrue(tracker.needsSync(1));
    }

    @Test
    void newTrackerNeedsAnInitialSync() {
        assertTrue(new ManaTracker(ManaPool.full(10.0)).needsSync(0));
    }

    @Test
    void anyChangeNeedsSave() {
        ManaTracker tracker = new ManaTracker(ManaPool.full(10.0));
        assertFalse(tracker.needsSave());
        tracker.spend(1.0);
        assertTrue(tracker.needsSave());
        tracker.markSaved();
        assertFalse(tracker.needsSave());
    }
}
