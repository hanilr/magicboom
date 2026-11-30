package com.magicboom.spell.effect;

import com.magicboom.client.GlideMotion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlideRulesTest {
    @Test
    void glideEndsOnlyWhenItShould() {
        assertFalse(GlideEffect.shouldEnd(false, false, false, false, false), "in the air it goes on");
        assertFalse(GlideEffect.shouldEnd(true, true, false, false, false), "the ground grace keeps it");
        assertTrue(GlideEffect.shouldEnd(true, false, false, false, false), "landing ends it");
        assertTrue(GlideEffect.shouldEnd(false, true, true, false, false), "water ends it even in the grace");
        assertTrue(GlideEffect.shouldEnd(false, false, false, true, false), "flying ends it");
        assertTrue(GlideEffect.shouldEnd(false, false, false, false, true), "riding ends it");
    }

    @Test
    void gliderKeepsNinetyNinePercentOfTheirSpeed() {
        assertEquals(GlideMotion.RETAIN, 0.91 * GlideMotion.correction(), 1.0E-9);
    }
}
