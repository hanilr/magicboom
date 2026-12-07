package com.magicboom.fabric.gametest;

import com.magicboom.gametest.UmbraGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the Umbra school's GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:empty} template. Generated from {@link UmbraGameTests}; keep the
 * two in step.
 */
public final class UmbraFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    @GameTest(template = TEMPLATE)
    public void silenceHoldsAMobStill(GameTestHelper helper) {
        UmbraGameTests.silenceHoldsAMobStill(helper);
    }

    @GameTest(template = TEMPLATE)
    public void silenceEndsAndBossesResistIt(GameTestHelper helper) {
        UmbraGameTests.silenceEndsAndBossesResistIt(helper);
    }

    @GameTest(template = TEMPLATE)
    public void silenceWearsOff(GameTestHelper helper) {
        UmbraGameTests.silenceWearsOff(helper);
    }

    @GameTest(template = TEMPLATE)
    public void fearScattersCreaturesAndCastsAlone(GameTestHelper helper) {
        UmbraGameTests.fearScattersCreaturesAndCastsAlone(helper);
    }

    @GameTest(template = TEMPLATE)
    public void sleepWakesWhenHurt(GameTestHelper helper) {
        UmbraGameTests.sleepWakesWhenHurt(helper);
    }

    @GameTest(template = TEMPLATE)
    public void blindBlindsTheTarget(GameTestHelper helper) {
        UmbraGameTests.blindBlindsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void siphonStealsManaFromPlayersOnly(GameTestHelper helper) {
        UmbraGameTests.siphonStealsManaFromPlayersOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public void spectralWolfFollowsThenFades(GameTestHelper helper) {
        UmbraGameTests.spectralWolfFollowsThenFades(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraMasterStaysClosedUntilEverySchoolIsKnown(GameTestHelper helper) {
        UmbraGameTests.umbraMasterStaysClosedUntilEverySchoolIsKnown(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraEntryFromGreetingToTurnIn(GameTestHelper helper) {
        UmbraGameTests.umbraEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraKnowledgeCountsVincire(GameTestHelper helper) {
        UmbraGameTests.umbraKnowledgeCountsVincire(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraMasteryNeedsTenebris(GameTestHelper helper) {
        UmbraGameTests.umbraMasteryNeedsTenebris(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraUniformRaisesPowerAndForgivesAPoint(GameTestHelper helper) {
        UmbraGameTests.umbraUniformRaisesPowerAndForgivesAPoint(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraArtifactCutsForbiddenSpellCostsOnly(GameTestHelper helper) {
        UmbraGameTests.umbraArtifactCutsForbiddenSpellCostsOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraSpawnerMakesItsCreatures(GameTestHelper helper) {
        UmbraGameTests.umbraSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shadeDrainsManaOnAHit(GameTestHelper helper) {
        UmbraGameTests.shadeDrainsManaOnAHit(helper);
    }

    @GameTest(template = TEMPLATE)
    public void hollowKnightCriesForMana(GameTestHelper helper) {
        UmbraGameTests.hollowKnightCriesForMana(helper);
    }

    @GameTest(template = TEMPLATE)
    public void graveWispFliesFragile(GameTestHelper helper) {
        UmbraGameTests.graveWispFliesFragile(helper);
    }

    @GameTest(template = TEMPLATE)
    public void tenebrisPhasesAndAbilities(GameTestHelper helper) {
        UmbraGameTests.tenebrisPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public void tenebrisOpensShadowPoolsFromPhaseTwo(GameTestHelper helper) {
        UmbraGameTests.tenebrisOpensShadowPoolsFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraArenaSpawnsTenebrisAndCredits(GameTestHelper helper) {
        UmbraGameTests.umbraArenaSpawnsTenebrisAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraTemplatesMatchTheSites(GameTestHelper helper) {
        UmbraGameTests.umbraTemplatesMatchTheSites(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        UmbraGameTests.umbraIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public void umbraVaultOpensOncePerPlayer(GameTestHelper helper) {
        UmbraGameTests.umbraVaultOpensOncePerPlayer(helper);
    }
}
