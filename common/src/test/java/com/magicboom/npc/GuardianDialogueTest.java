package com.magicboom.npc;

import com.magicboom.npc.GuardianDialogue.Stage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuardianDialogueTest {
    @Test
    void newcomerIsGreetedAndOffered() {
        assertEquals(Stage.GREETING, GuardianDialogue.open(false));
        GuardianDialogue.Outcome greeting = GuardianDialogue.choose(Stage.GREETING, GuardianDialogue.CONTINUE).orElseThrow();
        assertFalse(greeting.teach());
        assertEquals(Optional.of(Stage.OFFER), greeting.next());
        assertEquals(List.of(GuardianDialogue.LEARN, GuardianDialogue.LEAVE), GuardianDialogue.options(Stage.OFFER));
    }

    @Test
    void learningTeachesAndThanks() {
        GuardianDialogue.Outcome learn = GuardianDialogue.choose(Stage.OFFER, GuardianDialogue.LEARN).orElseThrow();
        assertTrue(learn.teach());
        assertEquals(Optional.of(Stage.TAUGHT), learn.next());
    }

    @Test
    void knowerHearsTheReturnLine() {
        assertEquals(Stage.RETURN, GuardianDialogue.open(true));
        assertEquals(List.of(GuardianDialogue.LEAVE), GuardianDialogue.options(Stage.RETURN));
    }

    @Test
    void leavingOrUnofferedOptionsDoNothing() {
        GuardianDialogue.Outcome leave = GuardianDialogue.choose(Stage.OFFER, GuardianDialogue.LEAVE).orElseThrow();
        assertFalse(leave.teach());
        assertTrue(leave.next().isEmpty());
        assertTrue(GuardianDialogue.choose(Stage.GREETING, GuardianDialogue.LEARN).isEmpty());
        assertTrue(GuardianDialogue.choose(Stage.TAUGHT, GuardianDialogue.LEARN).isEmpty());
    }
}
