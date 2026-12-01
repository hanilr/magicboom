package com.magicboom.quest;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MasterDialogueTest {
    @Test
    void firstMeetingGreetsThenShowsTheTrialOfEntry() {
        assertEquals(MasterDialogue.Stage.GREETING, MasterDialogue.open(QuestStage.NONE));
        MasterDialogue.Outcome next = MasterDialogue.choose(MasterDialogue.Stage.GREETING, false,
                MasterDialogue.CONTINUE, QuestStage.ENTRY).orElseThrow();
        assertEquals(Optional.of(MasterDialogue.Stage.ENTRY), next.next());
    }

    @Test
    void laterMeetingsShowTheCurrentTrial() {
        assertEquals(MasterDialogue.Stage.KNOWLEDGE, MasterDialogue.open(QuestStage.KNOWLEDGE));
        assertEquals(MasterDialogue.Stage.MASTERED, MasterDialogue.open(QuestStage.MASTERED));
    }

    @Test
    void turnInIsOnlyOfferedWhenReady() {
        assertEquals(List.of(MasterDialogue.LEAVE), MasterDialogue.options(MasterDialogue.Stage.ENTRY, false));
        assertEquals(List.of(MasterDialogue.TURN_IN, MasterDialogue.LEAVE), MasterDialogue.options(MasterDialogue.Stage.ENTRY, true));
        assertTrue(MasterDialogue.choose(MasterDialogue.Stage.ENTRY, false, MasterDialogue.TURN_IN, QuestStage.ENTRY).isEmpty());
    }

    @Test
    void turningInLeadsToThanksThenTheNextTrial() {
        MasterDialogue.Outcome turnIn = MasterDialogue.choose(MasterDialogue.Stage.ENTRY, true,
                MasterDialogue.TURN_IN, QuestStage.ENTRY).orElseThrow();
        assertTrue(turnIn.turnIn());
        assertEquals(Optional.of(MasterDialogue.Stage.TURNED_IN), turnIn.next());
        MasterDialogue.Outcome after = MasterDialogue.choose(MasterDialogue.Stage.TURNED_IN, false,
                MasterDialogue.CONTINUE, QuestStage.KNOWLEDGE).orElseThrow();
        assertEquals(Optional.of(MasterDialogue.Stage.KNOWLEDGE), after.next());
    }

    @Test
    void leaveCloses() {
        assertEquals(Optional.empty(), MasterDialogue.choose(MasterDialogue.Stage.MASTERED, false,
                MasterDialogue.LEAVE, QuestStage.MASTERED).orElseThrow().next());
    }
}
