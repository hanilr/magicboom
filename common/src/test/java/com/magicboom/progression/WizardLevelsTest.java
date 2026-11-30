package com.magicboom.progression;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WizardLevelsTest {
    private static final List<WizardLevels.Row> TABLE = WizardLevels.DEFAULT_TABLE;

    @Test
    void defaultTableMatchesTheBalanceDoc() {
        assertEquals(20, TABLE.size());
        assertEquals(new WizardLevels.Row(100, 0, 1.0), TABLE.get(0));
        assertEquals(new WizardLevels.Row(150, 1, 1.0), TABLE.get(1));
        assertEquals(new WizardLevels.Row(250, 2, 0.8), TABLE.get(3));
        assertEquals(new WizardLevels.Row(550, 5, 0.2), TABLE.get(9));
        assertEquals(10, TABLE.get(19).maxManaBonus());
        assertEquals(0.2, TABLE.get(19).mistypeDamage());
        for (int level = 1; level < 20; level++) {
            assertEquals(100 + 50 * (level - 1), TABLE.get(level - 1).xpToNext(), "level " + level);
        }
    }

    @Test
    void xpBelowTheThresholdStays() {
        assertEquals(new WizardLevels.Result(1, 99, 0), WizardLevels.add(1, 0, 99, TABLE));
    }

    @Test
    void reachingTheThresholdLevelsUp() {
        assertEquals(new WizardLevels.Result(2, 0, 1), WizardLevels.add(1, 0, 100, TABLE));
    }

    @Test
    void aLargeGrantCrossesSeveralLevels() {
        // 100 + 150 + 200 + 250 + 300 = 1000
        assertEquals(new WizardLevels.Result(6, 0, 5), WizardLevels.add(1, 0, 1000, TABLE));
    }

    @Test
    void xpStopsAtTheCap() {
        assertEquals(new WizardLevels.Result(20, 0, 1), WizardLevels.add(19, 0, 5000, TABLE));
        assertEquals(new WizardLevels.Result(20, 0, 0), WizardLevels.add(20, 0, 50, TABLE));
    }

    @Test
    void rowIsClampedToTheTable() {
        assertEquals(TABLE.get(0), WizardLevels.row(0, TABLE));
        assertEquals(TABLE.get(19), WizardLevels.row(25, TABLE));
    }
}
