package com.magicboom.client;

import com.magicboom.network.CastSpellPayload;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CastInputTest {
    @Test
    void lettersAreAccepted() {
        assertTrue(CastInput.accepts("Pessulus"));
        assertTrue(CastInput.accepts("lux"));
    }

    @Test
    void emptyTextIsAcceptedWhileTyping() {
        assertTrue(CastInput.accepts(""));
    }

    @Test
    void anythingElseIsFiltered() {
        // The grave accent is the default cast key; it must never land in the box.
        assertFalse(CastInput.accepts("`"));
        assertFalse(CastInput.accepts("Lux 2"));
        assertFalse(CastInput.accepts("Lüx"));
        assertFalse(CastInput.accepts("Lux!"));
    }

    @Test
    void lengthIsCappedAtThePayloadLimit() {
        assertTrue(CastInput.accepts("a".repeat(CastSpellPayload.MAX_LENGTH)));
        assertFalse(CastInput.accepts("a".repeat(CastSpellPayload.MAX_LENGTH + 1)));
    }

    @Test
    void onlyNonEmptyTextIsSent() {
        assertFalse(CastInput.shouldSend(""));
        assertTrue(CastInput.shouldSend("Lux"));
    }
}
