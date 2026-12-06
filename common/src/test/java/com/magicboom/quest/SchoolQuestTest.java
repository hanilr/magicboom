package com.magicboom.quest;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchoolQuestTest {
    private static final SchoolQuest.Chain ARCANUM = SchoolQuest.chain(SpellSchool.ARCANUM).orElseThrow();
    private static final SchoolQuest.Chain IGNIS = SchoolQuest.chain(SpellSchool.IGNIS).orElseThrow();
    private static final SchoolQuest.Chain TERRA = SchoolQuest.chain(SpellSchool.TERRA).orElseThrow();

    private static QuestProgress at(QuestStage stage, int kills, int casts) {
        return new QuestProgress(stage, kills, casts);
    }

    @Test
    void eachBuiltSchoolHasAChain() {
        assertEquals(MagicBoom.id("rune_fragment"), ARCANUM.material());
        assertEquals(MagicBoom.id("bolt"), ARCANUM.basicSpell());
        assertEquals(MagicBoom.id("ember"), IGNIS.material());
        assertEquals(MagicBoom.id("fire_burst"), IGNIS.basicSpell());
        assertEquals(MagicBoom.id("school_mobs/ignis"), IGNIS.mobs());
        assertEquals(MagicBoom.id("living_root"), TERRA.material());
        assertEquals(MagicBoom.id("shatter"), TERRA.basicSpell());
        assertEquals(MagicBoom.id("school_mobs/terra"), TERRA.mobs());
        SchoolQuest.Chain aer = SchoolQuest.chain(SpellSchool.AER).orElseThrow();
        assertEquals(MagicBoom.id("storm_feather"), aer.material());
        assertEquals(MagicBoom.id("force_push"), aer.basicSpell());
        assertEquals(MagicBoom.id("school_mobs/aer"), aer.mobs());
        assertEquals(MagicBoom.id("zephyros"), aer.trial(QuestStage.MASTERY).orElseThrow().boss().orElseThrow());
        assertEquals(2, aer.trial(QuestStage.MASTERY).orElseThrow().spells().size());
        SchoolQuest.Chain lumen = SchoolQuest.chain(SpellSchool.LUMEN).orElseThrow();
        assertEquals(MagicBoom.id("light_shard"), lumen.material());
        assertEquals(MagicBoom.id("ward"), lumen.basicSpell());
        assertEquals(MagicBoom.id("school_mobs/lumen"), lumen.mobs());
        assertEquals(MagicBoom.id("solara"), lumen.trial(QuestStage.MASTERY).orElseThrow().boss().orElseThrow());
        assertEquals(4, lumen.trial(QuestStage.KNOWLEDGE).orElseThrow().spells().size());
        SchoolQuest.Chain umbra = SchoolQuest.chain(SpellSchool.UMBRA).orElseThrow();
        assertEquals(MagicBoom.id("umbral_ash"), umbra.material());
        assertEquals(MagicBoom.id("bind"), umbra.basicSpell());
        assertEquals(MagicBoom.id("school_mobs/umbra"), umbra.mobs());
        assertEquals(MagicBoom.id("tenebris"), umbra.trial(QuestStage.MASTERY).orElseThrow().boss().orElseThrow());
        assertEquals(2, umbra.trial(QuestStage.ENTRY).orElseThrow().spells().size());
        for (SpellSchool school : SpellSchool.values()) {
            assertTrue(SchoolQuest.chain(school).isPresent(), school + " has a chain");
        }
    }

    @Test
    void umbraTowerOpensOnlyAfterASpellOfEveryOtherSchool() {
        java.util.Set<SpellSchool> schools = java.util.EnumSet.allOf(SpellSchool.class);
        schools.remove(SpellSchool.UMBRA);
        assertTrue(SchoolQuest.umbraUnlocked(schools));
        schools.remove(SpellSchool.LUMEN);
        assertFalse(SchoolQuest.umbraUnlocked(schools));
        assertFalse(SchoolQuest.umbraUnlocked(java.util.EnumSet.of(SpellSchool.UMBRA)));
    }

    @Test
    void meetingTheMasterStartsTheTrialOfEntry() {
        assertEquals(QuestStage.ENTRY, SchoolQuest.meet(QuestProgress.NOT_STARTED).stage());
        assertEquals(at(QuestStage.KNOWLEDGE, 0, 3), SchoolQuest.meet(at(QuestStage.KNOWLEDGE, 0, 3)));
    }

    @Test
    void killsCountOnlyDuringEntryAndStopAtTen() {
        assertEquals(QuestProgress.NOT_STARTED, SchoolQuest.kill(ARCANUM, QuestProgress.NOT_STARTED));
        assertEquals(1, SchoolQuest.kill(ARCANUM, at(QuestStage.ENTRY, 0, 0)).kills());
        assertEquals(10, SchoolQuest.kill(ARCANUM, at(QuestStage.ENTRY, 10, 0)).kills());
        assertEquals(0, SchoolQuest.kill(ARCANUM, at(QuestStage.KNOWLEDGE, 0, 0)).kills());
    }

    @Test
    void castsCountOnlyDuringKnowledgeAndStopAtTwentyFive() {
        assertEquals(0, SchoolQuest.cast(ARCANUM, at(QuestStage.ENTRY, 0, 0)).casts());
        assertEquals(1, SchoolQuest.cast(ARCANUM, at(QuestStage.KNOWLEDGE, 0, 0)).casts());
        assertEquals(25, SchoolQuest.cast(ARCANUM, at(QuestStage.KNOWLEDGE, 0, 25)).casts());
    }

    @Test
    void entryNeedsTenKillsAndFourFragments() {
        assertFalse(SchoolQuest.ready(ARCANUM, at(QuestStage.ENTRY, 9, 0), 4, false));
        assertFalse(SchoolQuest.ready(ARCANUM, at(QuestStage.ENTRY, 10, 0), 3, false));
        assertTrue(SchoolQuest.ready(ARCANUM, at(QuestStage.ENTRY, 10, 0), 4, false));
    }

    @Test
    void knowledgeNeedsTwentyFiveCastsAndEightFragments() {
        assertFalse(SchoolQuest.ready(ARCANUM, at(QuestStage.KNOWLEDGE, 0, 24), 8, false));
        assertFalse(SchoolQuest.ready(ARCANUM, at(QuestStage.KNOWLEDGE, 0, 25), 7, false));
        assertTrue(SchoolQuest.ready(ARCANUM, at(QuestStage.KNOWLEDGE, 0, 25), 8, false));
    }

    @Test
    void masteryNeedsTheBoss() {
        assertFalse(SchoolQuest.ready(ARCANUM, at(QuestStage.MASTERY, 0, 0), 64, false));
        assertTrue(SchoolQuest.ready(ARCANUM, at(QuestStage.MASTERY, 0, 0), 0, true));
    }

    @Test
    void nothingToTurnInBeforeOrAfterTheChain() {
        assertFalse(SchoolQuest.ready(ARCANUM, QuestProgress.NOT_STARTED, 64, true));
        assertFalse(SchoolQuest.ready(ARCANUM, at(QuestStage.MASTERED, 0, 0), 64, true));
    }

    @Test
    void turnInMovesOnWithFreshCounters() {
        assertEquals(at(QuestStage.KNOWLEDGE, 0, 0), SchoolQuest.turnIn(at(QuestStage.ENTRY, 10, 0)));
        assertEquals(at(QuestStage.MASTERY, 0, 0), SchoolQuest.turnIn(at(QuestStage.KNOWLEDGE, 0, 25)));
        assertEquals(at(QuestStage.MASTERED, 0, 0), SchoolQuest.turnIn(at(QuestStage.MASTERY, 0, 0)));
        assertEquals(at(QuestStage.MASTERED, 0, 0), SchoolQuest.turnIn(at(QuestStage.MASTERED, 0, 0)));
    }

    @Test
    void groupsMatchTheBooks() {
        assertEquals(6, ARCANUM.trial(QuestStage.ENTRY).orElseThrow().spells().size());
        assertEquals(6, ARCANUM.trial(QuestStage.KNOWLEDGE).orElseThrow().spells().size());
        assertEquals(7, ARCANUM.trial(QuestStage.MASTERY).orElseThrow().spells().size());
        assertEquals(MagicBoom.id("uniform_arcanum_hood"), ARCANUM.trial(QuestStage.ENTRY).orElseThrow().items().get(0));
    }

    @Test
    void ignisGroupsMatchTheBooks() {
        assertEquals(2, IGNIS.trial(QuestStage.ENTRY).orElseThrow().spells().size());
        assertEquals(1, IGNIS.trial(QuestStage.KNOWLEDGE).orElseThrow().spells().size());
        assertEquals(2, IGNIS.trial(QuestStage.MASTERY).orElseThrow().spells().size());
        assertEquals(SchoolQuest.ENTRY_KILLS, IGNIS.trial(QuestStage.ENTRY).orElseThrow().kills());
        assertEquals(SchoolQuest.ENTRY_MATERIALS, IGNIS.trial(QuestStage.ENTRY).orElseThrow().materials());
        assertEquals(SchoolQuest.KNOWLEDGE_CASTS, IGNIS.trial(QuestStage.KNOWLEDGE).orElseThrow().casts());
        assertEquals(SchoolQuest.KNOWLEDGE_MATERIALS, IGNIS.trial(QuestStage.KNOWLEDGE).orElseThrow().materials());
        assertEquals(MagicBoom.id("uniform_ignis_hood"), IGNIS.trial(QuestStage.ENTRY).orElseThrow().items().get(0));
        assertEquals(MagicBoom.id("pyraxis"), IGNIS.trial(QuestStage.MASTERY).orElseThrow().boss().orElseThrow());
    }

    @Test
    void terraGroupsMatchTheBooks() {
        assertEquals(3, TERRA.trial(QuestStage.ENTRY).orElseThrow().spells().size());
        assertEquals(3, TERRA.trial(QuestStage.KNOWLEDGE).orElseThrow().spells().size());
        assertEquals(3, TERRA.trial(QuestStage.MASTERY).orElseThrow().spells().size());
        assertEquals(SchoolQuest.ENTRY_KILLS, TERRA.trial(QuestStage.ENTRY).orElseThrow().kills());
        assertEquals(SchoolQuest.KNOWLEDGE_CASTS, TERRA.trial(QuestStage.KNOWLEDGE).orElseThrow().casts());
        assertEquals(MagicBoom.id("uniform_terra_hood"), TERRA.trial(QuestStage.ENTRY).orElseThrow().items().get(0));
        assertEquals(MagicBoom.id("terramach"), TERRA.trial(QuestStage.MASTERY).orElseThrow().boss().orElseThrow());
    }

    @Test
    void unknownStageNameIsNone() {
        assertEquals(QuestStage.NONE, QuestStage.byName("dancing"));
        assertEquals(QuestStage.KNOWLEDGE, QuestStage.byName("knowledge"));
    }
}
