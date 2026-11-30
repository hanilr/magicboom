package com.magicboom.npc;

import com.magicboom.npc.KeeperDialogue.Action;
import com.magicboom.npc.KeeperDialogue.Outcome;
import com.magicboom.npc.KeeperDialogue.Portal;
import com.magicboom.npc.KeeperDialogue.View;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeeperDialogueTest {
    private static KeeperStage shown(Optional<View> view) {
        return view.orElseThrow().stage();
    }

    private static Outcome choose(KeeperStage shown, String option, KeeperStage stored, boolean joined, Portal portal, boolean materials) {
        return KeeperDialogue.choose(shown, option, stored, joined, portal, materials).orElseThrow();
    }

    @Test
    void newPlayerStartsAtTheFirstMeeting() {
        View view = KeeperDialogue.open(KeeperStage.FIRST_MEETING, false, Portal.NONE, false).orElseThrow();
        assertEquals(KeeperStage.FIRST_MEETING, view.stage());
        assertEquals(List.of(KeeperDialogue.CONTINUE), view.options());
    }

    @Test
    void introductionLeadsToTheOffer() {
        Outcome explanation = choose(KeeperStage.FIRST_MEETING, KeeperDialogue.CONTINUE, KeeperStage.FIRST_MEETING, false, Portal.NONE, false);
        assertEquals(KeeperStage.EXPLANATION, shown(explanation.next()));
        Outcome offer = choose(KeeperStage.EXPLANATION, KeeperDialogue.CONTINUE, KeeperStage.EXPLANATION, false, Portal.NONE, false);
        assertEquals(KeeperStage.JOIN_OFFER, shown(offer.next()));
        assertEquals(List.of(KeeperDialogue.JOIN, KeeperDialogue.REFUSE), offer.next().orElseThrow().options());
        assertEquals(KeeperStage.JOIN_OFFER, offer.stored());
    }

    @Test
    void reopeningResumesTheIntroduction() {
        assertEquals(KeeperStage.JOIN_OFFER, shown(KeeperDialogue.open(KeeperStage.JOIN_OFFER, false, Portal.NONE, false)));
        assertEquals(KeeperStage.EXPLANATION, shown(KeeperDialogue.open(KeeperStage.EXPLANATION, false, Portal.NONE, false)));
    }

    @Test
    void joiningTeachesLux() {
        Outcome outcome = choose(KeeperStage.JOIN_OFFER, KeeperDialogue.JOIN, KeeperStage.JOIN_OFFER, false, Portal.NONE, false);
        assertEquals(Action.TEACH_LUX, outcome.action());
        assertTrue(outcome.joined());
        assertEquals(KeeperStage.ACCEPT, outcome.stored());
        assertEquals(KeeperStage.ACCEPT, shown(outcome.next()));
    }

    @Test
    void refusingAsksForTheRefusal() {
        Outcome outcome = choose(KeeperStage.JOIN_OFFER, KeeperDialogue.REFUSE, KeeperStage.JOIN_OFFER, false, Portal.NONE, false);
        assertEquals(Action.REFUSE, outcome.action());
        assertFalse(outcome.joined());
        assertEquals(KeeperStage.REFUSE, shown(outcome.next()));
    }

    @Test
    void refusedPlayerGetsNoViewHereButStartsOverElsewhere() {
        assertTrue(KeeperDialogue.open(KeeperStage.REFUSE, false, Portal.BUILT, true).isEmpty());
        assertEquals(KeeperStage.FIRST_MEETING, shown(KeeperDialogue.open(KeeperStage.REFUSE, false, Portal.NONE, false)));
    }

    @Test
    void afterAcceptTheKeeperAsksForMaterials() {
        Outcome outcome = choose(KeeperStage.ACCEPT, KeeperDialogue.CONTINUE, KeeperStage.ACCEPT, true, Portal.NONE, false);
        assertEquals(KeeperStage.TAUGHT, shown(outcome.next()));
        assertEquals(KeeperStage.TAUGHT, outcome.stored());
        assertEquals(List.of(KeeperDialogue.GIVE, KeeperDialogue.LEAVE), outcome.next().orElseThrow().options());
    }

    @Test
    void acceptStageIsShownAgainWhenTheDialogueWasClosed() {
        assertEquals(KeeperStage.ACCEPT, shown(KeeperDialogue.open(KeeperStage.ACCEPT, true, Portal.NONE, false)));
    }

    @Test
    void partialMaterialsTakeNothing() {
        Outcome outcome = choose(KeeperStage.TAUGHT, KeeperDialogue.GIVE, KeeperStage.TAUGHT, true, Portal.NONE, false);
        assertEquals(Action.NONE, outcome.action());
        assertEquals(KeeperStage.MATERIALS_PARTIAL, shown(outcome.next()));
        assertEquals(KeeperStage.TAUGHT, outcome.stored());
    }

    @Test
    void fullMaterialsBuildThePortal() {
        Outcome outcome = choose(KeeperStage.TAUGHT, KeeperDialogue.GIVE, KeeperStage.TAUGHT, true, Portal.NONE, true);
        assertEquals(Action.TAKE_MATERIALS_AND_BUILD, outcome.action());
        assertEquals(KeeperStage.MATERIALS_DELIVERED, shown(outcome.next()));
        assertEquals(KeeperStage.PORTAL_BUILT, outcome.stored());
    }

    @Test
    void materialsAreNotTakenTwiceWhenThePortalStands() {
        Outcome outcome = choose(KeeperStage.TAUGHT, KeeperDialogue.GIVE, KeeperStage.TAUGHT, true, Portal.BUILT, true);
        assertEquals(Action.NONE, outcome.action());
        assertEquals(KeeperStage.PORTAL_BUILT, shown(outcome.next()));
    }

    @Test
    void joinedPlayerSeesThePortalState() {
        assertEquals(KeeperStage.TAUGHT, shown(KeeperDialogue.open(KeeperStage.TAUGHT, true, Portal.NONE, false)));
        assertEquals(KeeperStage.PORTAL_BUILT, shown(KeeperDialogue.open(KeeperStage.TAUGHT, true, Portal.BUILT, false)));
        assertEquals(KeeperStage.PORTAL_ACTIVATED, shown(KeeperDialogue.open(KeeperStage.PORTAL_BUILT, true, Portal.OPEN, false)));
        assertEquals(KeeperStage.RETURN, shown(KeeperDialogue.open(KeeperStage.PORTAL_ACTIVATED, true, Portal.OPEN, false)));
        assertEquals(KeeperStage.RETURN, shown(KeeperDialogue.open(KeeperStage.RETURN, true, Portal.OPEN, false)));
    }

    @Test
    void secondPlayerSkipsTheMaterialStagesWhenThePortalStands() {
        Outcome built = choose(KeeperStage.ACCEPT, KeeperDialogue.CONTINUE, KeeperStage.ACCEPT, true, Portal.BUILT, false);
        assertEquals(KeeperStage.PORTAL_BUILT, shown(built.next()));
        assertEquals(KeeperStage.PORTAL_BUILT, built.stored());
        Outcome open = choose(KeeperStage.ACCEPT, KeeperDialogue.CONTINUE, KeeperStage.ACCEPT, true, Portal.OPEN, false);
        assertEquals(KeeperStage.PORTAL_ACTIVATED, shown(open.next()));
        assertEquals(KeeperStage.PORTAL_ACTIVATED, open.stored());
    }

    @Test
    void viewingAPortalStageStoresIt() {
        assertEquals(KeeperStage.PORTAL_ACTIVATED, KeeperDialogue.storedAfterViewing(KeeperStage.TAUGHT, KeeperStage.PORTAL_ACTIVATED));
        assertEquals(KeeperStage.RETURN, KeeperDialogue.storedAfterViewing(KeeperStage.RETURN, KeeperStage.RETURN));
        assertEquals(KeeperStage.TAUGHT, KeeperDialogue.storedAfterViewing(KeeperStage.TAUGHT, KeeperStage.TAUGHT));
        // Another shrine's built portal does not undo an opened one.
        assertEquals(KeeperStage.PORTAL_ACTIVATED, KeeperDialogue.storedAfterViewing(KeeperStage.PORTAL_ACTIVATED, KeeperStage.PORTAL_BUILT));
        assertEquals(KeeperStage.RETURN, KeeperDialogue.storedAfterViewing(KeeperStage.RETURN, KeeperStage.PORTAL_ACTIVATED));
    }

    @Test
    void optionNotOfferedIsIgnored() {
        assertTrue(KeeperDialogue.choose(KeeperStage.FIRST_MEETING, KeeperDialogue.JOIN, KeeperStage.FIRST_MEETING, false, Portal.NONE, false).isEmpty());
        assertTrue(KeeperDialogue.choose(KeeperStage.TAUGHT, "dance", KeeperStage.TAUGHT, true, Portal.NONE, true).isEmpty());
    }

    @Test
    void leaveClosesWithoutChanges() {
        Outcome outcome = choose(KeeperStage.TAUGHT, KeeperDialogue.LEAVE, KeeperStage.TAUGHT, true, Portal.NONE, true);
        assertEquals(Action.NONE, outcome.action());
        assertTrue(outcome.next().isEmpty());
        assertEquals(KeeperStage.TAUGHT, outcome.stored());
        assertTrue(outcome.joined());
    }
}
