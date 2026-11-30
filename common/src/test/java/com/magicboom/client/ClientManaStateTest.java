package com.magicboom.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientManaStateTest {
    private static final long SPENT_AT = 10_000L;

    @BeforeEach
    void reset() {
        ClientManaState.reset();
    }

    @Test
    void hiddenBeforeAnySpend() {
        assertEquals(0.0F, ClientManaState.alpha(SPENT_AT));
    }

    // Visible for 3 s after the last spend (docs/systems.md section 3), then a 0.5 s fade.
    @ParameterizedTest
    @CsvSource({"0, 1.0", "2999, 1.0", "3250, 0.5", "3500, 0.0", "4000, 0.0"})
    void fadesOutThreeSecondsAfterTheLastSpend(long afterMillis, float expectedAlpha) {
        ClientManaState.markSpent(SPENT_AT);
        assertEquals(expectedAlpha, ClientManaState.alpha(SPENT_AT + afterMillis), 1e-6F);
    }

    @Test
    void anotherSpendRestartsTheTimer() {
        ClientManaState.markSpent(SPENT_AT);
        ClientManaState.markSpent(SPENT_AT + 2000);
        assertEquals(1.0F, ClientManaState.alpha(SPENT_AT + 4000));
    }

    @ParameterizedTest
    @CsvSource({"5, 10, 0.5, 0.0", "12, 10, 1.0, 0.2", "0, 0, 0.0, 0.0", "10, 10, 1.0, 0.0"})
    void fillAndOvercharge(double current, double max, double fill, double overcharge) {
        ClientManaState.update(current, max);
        assertEquals(fill, ClientManaState.fill(), 1e-9);
        assertEquals(overcharge, ClientManaState.overchargeFill(), 1e-9);
    }
}
