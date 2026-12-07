package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.UmbraGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the Umbra school's GameTests for NeoForge, on the {@code magicboom:empty}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link UmbraGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UmbraNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public static void silenceHoldsAMobStill(GameTestHelper helper) {
        UmbraGameTests.silenceHoldsAMobStill(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void silenceEndsAndBossesResistIt(GameTestHelper helper) {
        UmbraGameTests.silenceEndsAndBossesResistIt(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void silenceWearsOff(GameTestHelper helper) {
        UmbraGameTests.silenceWearsOff(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void fearScattersCreaturesAndCastsAlone(GameTestHelper helper) {
        UmbraGameTests.fearScattersCreaturesAndCastsAlone(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void sleepWakesWhenHurt(GameTestHelper helper) {
        UmbraGameTests.sleepWakesWhenHurt(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void blindBlindsTheTarget(GameTestHelper helper) {
        UmbraGameTests.blindBlindsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void siphonStealsManaFromPlayersOnly(GameTestHelper helper) {
        UmbraGameTests.siphonStealsManaFromPlayersOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void spectralWolfFollowsThenFades(GameTestHelper helper) {
        UmbraGameTests.spectralWolfFollowsThenFades(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraMasterStaysClosedUntilEverySchoolIsKnown(GameTestHelper helper) {
        UmbraGameTests.umbraMasterStaysClosedUntilEverySchoolIsKnown(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraEntryFromGreetingToTurnIn(GameTestHelper helper) {
        UmbraGameTests.umbraEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraKnowledgeCountsVincire(GameTestHelper helper) {
        UmbraGameTests.umbraKnowledgeCountsVincire(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraMasteryNeedsTenebris(GameTestHelper helper) {
        UmbraGameTests.umbraMasteryNeedsTenebris(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraUniformRaisesPowerAndForgivesAPoint(GameTestHelper helper) {
        UmbraGameTests.umbraUniformRaisesPowerAndForgivesAPoint(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraArtifactCutsForbiddenSpellCostsOnly(GameTestHelper helper) {
        UmbraGameTests.umbraArtifactCutsForbiddenSpellCostsOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraSpawnerMakesItsCreatures(GameTestHelper helper) {
        UmbraGameTests.umbraSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shadeDrainsManaOnAHit(GameTestHelper helper) {
        UmbraGameTests.shadeDrainsManaOnAHit(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void hollowKnightCriesForMana(GameTestHelper helper) {
        UmbraGameTests.hollowKnightCriesForMana(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void graveWispFliesFragile(GameTestHelper helper) {
        UmbraGameTests.graveWispFliesFragile(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void tenebrisPhasesAndAbilities(GameTestHelper helper) {
        UmbraGameTests.tenebrisPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void tenebrisOpensShadowPoolsFromPhaseTwo(GameTestHelper helper) {
        UmbraGameTests.tenebrisOpensShadowPoolsFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraArenaSpawnsTenebrisAndCredits(GameTestHelper helper) {
        UmbraGameTests.umbraArenaSpawnsTenebrisAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraTemplatesMatchTheSites(GameTestHelper helper) {
        UmbraGameTests.umbraTemplatesMatchTheSites(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        UmbraGameTests.umbraIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void umbraVaultOpensOncePerPlayer(GameTestHelper helper) {
        UmbraGameTests.umbraVaultOpensOncePerPlayer(helper);
    }
}
