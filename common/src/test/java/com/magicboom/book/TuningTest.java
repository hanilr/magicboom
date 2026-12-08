package com.magicboom.book;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TuningTest {
    @Test
    void limitsAndManaFollowOnlyTheKnobsTheSpellHas() {
        Tuning low = new Tuning(1, 1, 1).limit(Tuning.POWER | Tuning.RANGE, 2.0);
        assertEquals(new Tuning(30, 50, 100), low);
        assertEquals(4, low.manaCost(10, Tuning.POWER | Tuning.RANGE));
        assertEquals(10, low.manaCost(10, 0));
    }
}
