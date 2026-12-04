package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.SchoolGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the Arcanum school's GameTests for NeoForge, on the {@code magicboom:empty}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link SchoolGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SchoolNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public static void trialOfEntryFromGreetingToTurnIn(GameTestHelper helper) {
        SchoolGameTests.trialOfEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void masteryTurnsInAfterAetheron(GameTestHelper helper) {
        SchoolGameTests.masteryTurnsInAfterAetheron(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void artifactShortensCooldowns(GameTestHelper helper) {
        SchoolGameTests.artifactShortensCooldowns(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void artifactOutsideTheHotbarDoesNothing(GameTestHelper helper) {
        SchoolGameTests.artifactOutsideTheHotbarDoesNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aCreatureKnockedIntoTheVoidCounts(GameTestHelper helper) {
        SchoolGameTests.aCreatureKnockedIntoTheVoidCounts(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void schoolBlocksAreOnlyProtectedInTheRegnum(GameTestHelper helper) {
        SchoolGameTests.schoolBlocksAreOnlyProtectedInTheRegnum(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void killsBeforeTheTrialDoNotCount(GameTestHelper helper) {
        SchoolGameTests.killsBeforeTheTrialDoNotCount(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void pessulusCountsOnlyInTheTrialOfKnowledge(GameTestHelper helper) {
        SchoolGameTests.pessulusCountsOnlyInTheTrialOfKnowledge(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void masteryWaitsForAetheron(GameTestHelper helper) {
        SchoolGameTests.masteryWaitsForAetheron(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void fullInventoryDropsTheReward(GameTestHelper helper) {
        SchoolGameTests.fullInventoryDropsTheReward(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void questBoardReportsProgress(GameTestHelper helper) {
        SchoolGameTests.questBoardReportsProgress(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ignisEntryFromGreetingToTurnIn(GameTestHelper helper) {
        SchoolGameTests.ignisEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ignisKnowledgeCountsErumpere(GameTestHelper helper) {
        SchoolGameTests.ignisKnowledgeCountsErumpere(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ignisMasteryNeedsPyraxis(GameTestHelper helper) {
        SchoolGameTests.ignisMasteryNeedsPyraxis(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void questBoardShowsItsOwnSchool(GameTestHelper helper) {
        SchoolGameTests.questBoardShowsItsOwnSchool(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void uniformDiscountsArcanumSpellsOnly(GameTestHelper helper) {
        SchoolGameTests.uniformDiscountsArcanumSpellsOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void fullUniformRaisesMaxManaWhileWorn(GameTestHelper helper) {
        SchoolGameTests.fullUniformRaisesMaxManaWhileWorn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ignisUniformRaisesIgnisPower(GameTestHelper helper) {
        SchoolGameTests.ignisUniformRaisesIgnisPower(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_wisp")
    public static void wispBoltHurtsPlayersWithoutPvp(GameTestHelper helper) {
        SchoolGameTests.wispBoltHurtsPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void schoolTemplateMatchesTheSite(GameTestHelper helper) {
        SchoolGameTests.schoolTemplateMatchesTheSite(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void schoolIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        SchoolGameTests.schoolIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void arenaTemplateMatchesTheSite(GameTestHelper helper) {
        SchoolGameTests.arenaTemplateMatchesTheSite(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void arenaIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        SchoolGameTests.arenaIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void arenaBlocksAreProtectedLikeTheSchool(GameTestHelper helper) {
        SchoolGameTests.arenaBlocksAreProtectedLikeTheSchool(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void vaultOpensOncePerPlayer(GameTestHelper helper) {
        SchoolGameTests.vaultOpensOncePerPlayer(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void vaultRefusesWithoutTheKey(GameTestHelper helper) {
        SchoolGameTests.vaultRefusesWithoutTheKey(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void weaverBindsAndPulls(GameTestHelper helper) {
        SchoolGameTests.weaverBindsAndPulls(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void weaverDoesNotBindFromAfar(GameTestHelper helper) {
        SchoolGameTests.weaverDoesNotBindFromAfar(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void weaverHasEliteStatsAndCannotBeMoved(GameTestHelper helper) {
        SchoolGameTests.weaverHasEliteStatsAndCannotBeMoved(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void arcanumSpawnerKeepsItsMix(GameTestHelper helper) {
        SchoolGameTests.arcanumSpawnerKeepsItsMix(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ignisSpawnerMakesItsCreatures(GameTestHelper helper) {
        SchoolGameTests.ignisSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void flameWardenWavesFire(GameTestHelper helper) {
        SchoolGameTests.flameWardenWavesFire(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aetheronHasBossStatsAndCannotBeMoved(GameTestHelper helper) {
        SchoolGameTests.aetheronHasBossStatsAndCannotBeMoved(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aetheronPhaseChangeIsInvulnerable(GameTestHelper helper) {
        SchoolGameTests.aetheronPhaseChangeIsInvulnerable(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aetheronMirrorReflectsSpellDamage(GameTestHelper helper) {
        SchoolGameTests.aetheronMirrorReflectsSpellDamage(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aetheronSwapTradesPlaces(GameTestHelper helper) {
        SchoolGameTests.aetheronSwapTradesPlaces(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aetheronBarrageFiresFive(GameTestHelper helper) {
        SchoolGameTests.aetheronBarrageFiresFive(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aetheronBossBarOnlyNearby(GameTestHelper helper) {
        SchoolGameTests.aetheronBossBarOnlyNearby(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void netheriteBoltKillsAWispInOneShot(GameTestHelper helper) {
        SchoolGameTests.netheriteBoltKillsAWispInOneShot(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void netheriteBoltKillsAConstructInTwoShots(GameTestHelper helper) {
        SchoolGameTests.netheriteBoltKillsAConstructInTwoShots(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void pyraxisPhasesAndAbilities(GameTestHelper helper) {
        SchoolGameTests.pyraxisPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void pyraxisVentsFromPhaseTwo(GameTestHelper helper) {
        SchoolGameTests.pyraxisVentsFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ignisArenaSpawnsPyraxisAndCredits(GameTestHelper helper) {
        SchoolGameTests.ignisArenaSpawnsPyraxisAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void vaultOpensOncePerSchool(GameTestHelper helper) {
        SchoolGameTests.vaultOpensOncePerSchool(helper);
    }
}
