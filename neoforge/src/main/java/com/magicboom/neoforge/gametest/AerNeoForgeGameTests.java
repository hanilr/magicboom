package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.AerGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the Aer school's GameTests for NeoForge, on the {@code magicboom:empty}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link AerGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AerNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public static void featherSlowsTheFall(GameTestHelper helper) {
        AerGameTests.featherSlowsTheFall(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void frostHurtsAndSlows(GameTestHelper helper) {
        AerGameTests.frostHurtsAndSlows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void telekinesisDrawsCreaturesToTheCaster(GameTestHelper helper) {
        AerGameTests.telekinesisDrawsCreaturesToTheCaster(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void telekinesisWithNothingAheadCostsNothing(GameTestHelper helper) {
        AerGameTests.telekinesisWithNothingAheadCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void dashHurlsTheCasterForward(GameTestHelper helper) {
        AerGameTests.dashHurlsTheCasterForward(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void waterWalkHoldsTheCasterOnTheSurface(GameTestHelper helper) {
        AerGameTests.waterWalkHoldsTheCasterOnTheSurface(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void whirlwindHurtsAndLifts(GameTestHelper helper) {
        AerGameTests.whirlwindHurtsAndLifts(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void whirlwindWithNobodyInRangeCostsNothing(GameTestHelper helper) {
        AerGameTests.whirlwindWithNobodyInRangeCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerEntryFromGreetingToTurnIn(GameTestHelper helper) {
        AerGameTests.aerEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerKnowledgeCountsImpelle(GameTestHelper helper) {
        AerGameTests.aerKnowledgeCountsImpelle(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerMasteryNeedsZephyros(GameTestHelper helper) {
        AerGameTests.aerMasteryNeedsZephyros(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerUniformRaisesAerPowerAndGivesSlowFalling(GameTestHelper helper) {
        AerGameTests.aerUniformRaisesAerPowerAndGivesSlowFalling(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerArtifactStopsFallDamageOnlyWhileCarried(GameTestHelper helper) {
        AerGameTests.aerArtifactStopsFallDamageOnlyWhileCarried(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerSpawnerMakesItsCreatures(GameTestHelper helper) {
        AerGameTests.aerSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void tempestHeraldRingsTheGround(GameTestHelper helper) {
        AerGameTests.tempestHeraldRingsTheGround(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerCreaturesAreFragileFliers(GameTestHelper helper) {
        AerGameTests.aerCreaturesAreFragileFliers(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void zephyrosPhasesAndAbilities(GameTestHelper helper) {
        AerGameTests.zephyrosPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void zephyrosOpensGustVentsFromPhaseTwo(GameTestHelper helper) {
        AerGameTests.zephyrosOpensGustVentsFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerArenaSpawnsZephyrosAndCredits(GameTestHelper helper) {
        AerGameTests.aerArenaSpawnsZephyrosAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerTemplatesMatchTheSites(GameTestHelper helper) {
        AerGameTests.aerTemplatesMatchTheSites(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        AerGameTests.aerIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aerVaultOpensOncePerPlayer(GameTestHelper helper) {
        AerGameTests.aerVaultOpensOncePerPlayer(helper);
    }
}
