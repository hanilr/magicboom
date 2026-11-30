package com.magicboom.client;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClientWizardStateTest {
    @AfterEach
    void reset() {
        ClientWizardState.reset();
    }

    @Test
    void fillIsTheShareOfTheNextLevel() {
        ClientWizardState.update(3, 0, 200);
        assertEquals(0.0F, ClientWizardState.xpFill());
        ClientWizardState.update(3, 100, 200);
        assertEquals(0.5F, ClientWizardState.xpFill());
        ClientWizardState.update(3, 200, 200);
        assertEquals(1.0F, ClientWizardState.xpFill());
    }

    @Test
    void theCapShowsAFullLine() {
        ClientWizardState.update(20, 0, 0);
        assertEquals(1.0F, ClientWizardState.xpFill());
    }

    @Test
    void nothingIsShownBeforeTheServerSpeaks() {
        assertEquals(0, ClientWizardState.level());
    }
}
