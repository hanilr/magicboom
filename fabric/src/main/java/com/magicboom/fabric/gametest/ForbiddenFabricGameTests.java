package com.magicboom.fabric.gametest;

import com.magicboom.gametest.ForbiddenGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the forbidden magic's GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:empty} template. Generated from {@link ForbiddenGameTests}; keep the
 * two in step.
 */
public final class ForbiddenFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    @GameTest(template = TEMPLATE)
    public void everyForbiddenSpellExistsWithItsPoints(GameTestHelper helper) {
        ForbiddenGameTests.everyForbiddenSpellExistsWithItsPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public void soulDrainHealsTheCaster(GameTestHelper helper) {
        ForbiddenGameTests.soulDrainHealsTheCaster(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forbiddenSpellsHitOnPlayersCountDouble(GameTestHelper helper) {
        ForbiddenGameTests.forbiddenSpellsHitOnPlayersCountDouble(helper);
    }

    @GameTest(template = TEMPLATE)
    public void servantsComeInTheirNumbers(GameTestHelper helper) {
        ForbiddenGameTests.servantsComeInTheirNumbers(helper);
    }

    @GameTest(template = TEMPLATE)
    public void curseAndPlagueAffectCreaturesAround(GameTestHelper helper) {
        ForbiddenGameTests.curseAndPlagueAffectCreaturesAround(helper);
    }

    @GameTest(template = TEMPLATE)
    public void dominateTurnsAMobOnItsNeighbor(GameTestHelper helper) {
        ForbiddenGameTests.dominateTurnsAMobOnItsNeighbor(helper);
    }

    @GameTest(template = TEMPLATE)
    public void bloodPactPaysHeartsForMana(GameTestHelper helper) {
        ForbiddenGameTests.bloodPactPaysHeartsForMana(helper);
    }

    @GameTest(template = TEMPLATE)
    public void oblivionKillsOnlyTheWeak(GameTestHelper helper) {
        ForbiddenGameTests.oblivionKillsOnlyTheWeak(helper);
    }

    @GameTest(template = TEMPLATE)
    public void stealingMaxHealthEnds(GameTestHelper helper) {
        ForbiddenGameTests.stealingMaxHealthEnds(helper);
    }

    @GameTest(template = TEMPLATE)
    public void witheringNeverKillsOutright(GameTestHelper helper) {
        ForbiddenGameTests.witheringNeverKillsOutright(helper);
    }

    @GameTest(template = TEMPLATE)
    public void nightmareSickensTheTarget(GameTestHelper helper) {
        ForbiddenGameTests.nightmareSickensTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void unmakeErasesACube(GameTestHelper helper) {
        ForbiddenGameTests.unmakeErasesACube(helper);
    }

    @GameTest(template = TEMPLATE)
    public void ritualChecksEveryCondition(GameTestHelper helper) {
        ForbiddenGameTests.ritualChecksEveryCondition(helper);
    }

    @GameTest(template = TEMPLATE)
    public void ritualTeachesOneSpellAtItsPrice(GameTestHelper helper) {
        ForbiddenGameTests.ritualTeachesOneSpellAtItsPrice(helper);
    }

    @GameTest(template = TEMPLATE)
    public void ritualRefusesAWeakPlayer(GameTestHelper helper) {
        ForbiddenGameTests.ritualRefusesAWeakPlayer(helper);
    }

    @GameTest(template = TEMPLATE)
    public void districtIslandAndHiddenBridge(GameTestHelper helper) {
        ForbiddenGameTests.districtIslandAndHiddenBridge(helper);
    }

    @GameTest(template = TEMPLATE)
    public void dreadEnemiesScaleWithTheTier(GameTestHelper helper) {
        ForbiddenGameTests.dreadEnemiesScaleWithTheTier(helper);
    }

    @GameTest(template = TEMPLATE)
    public void dawnCheckSendsTheFightAndWinningLowersPoints(GameTestHelper helper) {
        ForbiddenGameTests.dawnCheckSendsTheFightAndWinningLowersPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forbiddenWandCastsItsSpellsOnce(GameTestHelper helper) {
        ForbiddenGameTests.forbiddenWandCastsItsSpellsOnce(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forbiddenTomeHoldsAllTwelveSpells(GameTestHelper helper) {
        ForbiddenGameTests.forbiddenTomeHoldsAllTwelveSpells(helper);
    }
}
