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

    @Test
    void glideCarriesMomentumButNeverAddsToIt() {
        // Launched at 1.2: vanilla drag left 1.092, the glide eases it back up to what it carries.
        assertEquals(1.188, GlideMotion.easedSpeed(1.092, 1.188), 1.0E-9);
        // Steering input cannot push past the carried speed.
        assertEquals(0.3, GlideMotion.easedSpeed(0.29, 0.3), 1.0E-9);
        // Once the carried speed has run down, vanilla's own speed is kept, not lowered.
        assertEquals(0.25, GlideMotion.easedSpeed(0.25, 0.1), 1.0E-9);
    }

    @Test
    void holdingForwardDoesNotBuildUpSpeed() {
        // Simulate vanilla air movement with sprint input 0.026 and drag 0.91, from standing still.
        double speed = 0.0;
        double carried = 0.0;
        for (int tick = 0; tick < 400; tick++) {
            speed = (speed + 0.026) * 0.91;
            carried *= GlideMotion.RETAIN;
            speed = GlideMotion.easedSpeed(speed, carried);
        }
        // Vanilla's top air speed is about 0.263; the glide must not exceed it without momentum.
        assertTrue(speed < 0.27, "speed built up to " + speed);
    }
}
