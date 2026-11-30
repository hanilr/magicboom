package com.magicboom.client;

import com.magicboom.MagicBoom;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookTextTest {
    // Every multiplier in docs/books.md keeps at least one decimal, as in "0.8x" and "2.0x".
    @ParameterizedTest
    @CsvSource({"0.5, 0.5", "0.8, 0.8", "1.0, 1.0", "1.25, 1.25", "2.0, 2.0", "1.333, 1.33"})
    void multipliersKeepOneOrTwoDecimals(double value, String expected) {
        assertEquals(expected, BookText.multiplier(value));
    }

    @ParameterizedTest
    @CsvSource({"20, 1", "240, 12", "30, 1.5", "0, 0", "25, 1.25"})
    void cooldownTicksBecomeSeconds(int ticks, String expected) {
        assertEquals(expected, BookText.seconds(ticks));
    }

    @Test
    void descriptionKeyFollowsTheSpellId() {
        assertEquals("spell.magicboom.bolt.desc", BookText.descriptionKey(MagicBoom.id("bolt")));
    }
}
