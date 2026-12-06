package com.magicboom.fabric.gametest;

import com.magicboom.gametest.AerGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the Aer school's GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:empty} template. Generated from {@link AerGameTests}; keep the
 * two in step.
 */
public final class AerFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    @GameTest(template = TEMPLATE)
    public void featherSlowsTheFall(GameTestHelper helper) {
        AerGameTests.featherSlowsTheFall(helper);
    }

    @GameTest(template = TEMPLATE)
    public void frostHurtsAndSlows(GameTestHelper helper) {
        AerGameTests.frostHurtsAndSlows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void telekinesisDrawsCreaturesToTheCaster(GameTestHelper helper) {
        AerGameTests.telekinesisDrawsCreaturesToTheCaster(helper);
    }

    @GameTest(template = TEMPLATE)
    public void telekinesisWithNothingAheadCostsNothing(GameTestHelper helper) {
        AerGameTests.telekinesisWithNothingAheadCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void dashHurlsTheCasterForward(GameTestHelper helper) {
        AerGameTests.dashHurlsTheCasterForward(helper);
    }

    @GameTest(template = TEMPLATE)
    public void waterWalkHoldsTheCasterOnTheSurface(GameTestHelper helper) {
        AerGameTests.waterWalkHoldsTheCasterOnTheSurface(helper);
    }

    @GameTest(template = TEMPLATE)
    public void whirlwindHurtsAndLifts(GameTestHelper helper) {
        AerGameTests.whirlwindHurtsAndLifts(helper);
    }

    @GameTest(template = TEMPLATE)
    public void whirlwindWithNobodyInRangeCostsNothing(GameTestHelper helper) {
        AerGameTests.whirlwindWithNobodyInRangeCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerEntryFromGreetingToTurnIn(GameTestHelper helper) {
        AerGameTests.aerEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerKnowledgeCountsImpelle(GameTestHelper helper) {
        AerGameTests.aerKnowledgeCountsImpelle(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerMasteryNeedsZephyros(GameTestHelper helper) {
        AerGameTests.aerMasteryNeedsZephyros(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerUniformRaisesAerPowerAndGivesSlowFalling(GameTestHelper helper) {
        AerGameTests.aerUniformRaisesAerPowerAndGivesSlowFalling(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerArtifactStopsFallDamageOnlyWhileCarried(GameTestHelper helper) {
        AerGameTests.aerArtifactStopsFallDamageOnlyWhileCarried(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerSpawnerMakesItsCreatures(GameTestHelper helper) {
        AerGameTests.aerSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public void tempestHeraldRingsTheGround(GameTestHelper helper) {
        AerGameTests.tempestHeraldRingsTheGround(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerCreaturesAreFragileFliers(GameTestHelper helper) {
        AerGameTests.aerCreaturesAreFragileFliers(helper);
    }

    @GameTest(template = TEMPLATE)
    public void zephyrosPhasesAndAbilities(GameTestHelper helper) {
        AerGameTests.zephyrosPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public void zephyrosOpensGustVentsFromPhaseTwo(GameTestHelper helper) {
        AerGameTests.zephyrosOpensGustVentsFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerArenaSpawnsZephyrosAndCredits(GameTestHelper helper) {
        AerGameTests.aerArenaSpawnsZephyrosAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerTemplatesMatchTheSites(GameTestHelper helper) {
        AerGameTests.aerTemplatesMatchTheSites(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        AerGameTests.aerIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aerVaultOpensOncePerPlayer(GameTestHelper helper) {
        AerGameTests.aerVaultOpensOncePerPlayer(helper);
    }
}
