package com.magicboom.wand;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WandDurabilityTest {
    @Test
    void reachingTheThresholdCostsOnePoint() {
        WandState state = new WandState(3, 3, 0, 5, 1);
        for (int i = 0; i < 4; i++) {
            state = WandDurability.afterFailure(state, () -> 9);
        }
        assertEquals(new WandState(3, 3, 4, 5, 1), state);
        state = WandDurability.afterFailure(state, () -> 9);
        assertEquals(new WandState(2, 3, 0, 5, 1), state);
    }

    @Test
    void thresholdIsRolledOnceOnTheFirstFailure() {
        AtomicInteger rolls = new AtomicInteger();
        WandState state = WandState.full(3);
        for (int i = 0; i < 6; i++) {
            state = WandDurability.afterFailure(state, () -> {
                rolls.incrementAndGet();
                return 4;
            });
        }
        assertEquals(1, rolls.get());
        assertEquals(new WandState(2, 3, 2, 4, 0), state);
    }

    @Test
    void aBrokenWandStaysAtZero() {
        WandState state = new WandState(0, 3, 0, 1, 0);
        assertEquals(new WandState(0, 3, 0, 1, 0), WandDurability.afterFailure(state, () -> 1));
    }

    @Test
    void onlyAvoidableRefusalsWearTheWand() {
        for (com.magicboom.spell.cast.CastResult result : com.magicboom.spell.cast.CastResult.values()) {
            boolean expected = switch (result) {
                case NOT_LEARNED, ON_COOLDOWN, NO_MANA, NO_TARGET -> true;
                default -> false;
            };
            org.junit.jupiter.api.Assertions.assertEquals(expected, WandDurability.wears(result), result.name());
        }
    }
}
