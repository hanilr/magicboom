package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.ForbiddenGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the forbidden magic's GameTests for NeoForge, on the {@code magicboom:empty}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link ForbiddenGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ForbiddenNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public static void everyForbiddenSpellExistsWithItsPoints(GameTestHelper helper) {
        ForbiddenGameTests.everyForbiddenSpellExistsWithItsPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void soulDrainHealsTheCaster(GameTestHelper helper) {
        ForbiddenGameTests.soulDrainHealsTheCaster(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forbiddenSpellsHitOnPlayersCountDouble(GameTestHelper helper) {
        ForbiddenGameTests.forbiddenSpellsHitOnPlayersCountDouble(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void servantsComeInTheirNumbers(GameTestHelper helper) {
        ForbiddenGameTests.servantsComeInTheirNumbers(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void curseAndPlagueAffectCreaturesAround(GameTestHelper helper) {
        ForbiddenGameTests.curseAndPlagueAffectCreaturesAround(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void dominateTurnsAMobOnItsNeighbor(GameTestHelper helper) {
        ForbiddenGameTests.dominateTurnsAMobOnItsNeighbor(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void bloodPactPaysHeartsForMana(GameTestHelper helper) {
        ForbiddenGameTests.bloodPactPaysHeartsForMana(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void oblivionKillsOnlyTheWeak(GameTestHelper helper) {
        ForbiddenGameTests.oblivionKillsOnlyTheWeak(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void stealingMaxHealthEnds(GameTestHelper helper) {
        ForbiddenGameTests.stealingMaxHealthEnds(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void witheringNeverKillsOutright(GameTestHelper helper) {
        ForbiddenGameTests.witheringNeverKillsOutright(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void nightmareSickensTheTarget(GameTestHelper helper) {
        ForbiddenGameTests.nightmareSickensTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void unmakeErasesACube(GameTestHelper helper) {
        ForbiddenGameTests.unmakeErasesACube(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ritualChecksEveryCondition(GameTestHelper helper) {
        ForbiddenGameTests.ritualChecksEveryCondition(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ritualTeachesOneSpellAtItsPrice(GameTestHelper helper) {
        ForbiddenGameTests.ritualTeachesOneSpellAtItsPrice(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ritualRefusesAWeakPlayer(GameTestHelper helper) {
        ForbiddenGameTests.ritualRefusesAWeakPlayer(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void districtIslandAndHiddenBridge(GameTestHelper helper) {
        ForbiddenGameTests.districtIslandAndHiddenBridge(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void dreadEnemiesScaleWithTheTier(GameTestHelper helper) {
        ForbiddenGameTests.dreadEnemiesScaleWithTheTier(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void dawnCheckSendsTheFightAndWinningLowersPoints(GameTestHelper helper) {
        ForbiddenGameTests.dawnCheckSendsTheFightAndWinningLowersPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forbiddenWandCastsItsSpellsOnce(GameTestHelper helper) {
        ForbiddenGameTests.forbiddenWandCastsItsSpellsOnce(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forbiddenTomeHoldsAllTwelveSpells(GameTestHelper helper) {
        ForbiddenGameTests.forbiddenTomeHoldsAllTwelveSpells(helper);
    }
}
