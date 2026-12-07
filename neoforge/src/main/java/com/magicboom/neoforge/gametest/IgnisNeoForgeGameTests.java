package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.IgnisGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the Ignis spells' GameTests for NeoForge, on the {@code magicboom:empty}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link IgnisGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IgnisNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public static void novaBurstsAroundTheCaster(GameTestHelper helper) {
        IgnisGameTests.novaBurstsAroundTheCaster(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void novaWithNobodyInRangeStillCasts(GameTestHelper helper) {
        IgnisGameTests.novaWithNobodyInRangeStillCasts(helper);
    }

    @GameTest(template = TEMPLATE, batch = "chain")
    public static void chainHitsThreeTargetsAtMost(GameTestHelper helper) {
        IgnisGameTests.chainHitsThreeTargetsAtMost(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void chainNeedsAFirstTarget(GameTestHelper helper) {
        IgnisGameTests.chainNeedsAFirstTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void meteorBurnsAndBreaksTheGround(GameTestHelper helper) {
        IgnisGameTests.meteorBurnsAndBreaksTheGround(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void meteorNeedsGroundInRange(GameTestHelper helper) {
        IgnisGameTests.meteorNeedsGroundInRange(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void artifactMakesSpellsBurnLonger(GameTestHelper helper) {
        IgnisGameTests.artifactMakesSpellsBurnLonger(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void crystalsStrengthenTheirSchool(GameTestHelper helper) {
        IgnisGameTests.crystalsStrengthenTheirSchool(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void runesChangeTheSpellTheyAreSetIn(GameTestHelper helper) {
        IgnisGameTests.runesChangeTheSpellTheyAreSetIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ritualRipensCropsInsideACandleCircle(GameTestHelper helper) {
        IgnisGameTests.ritualRipensCropsInsideACandleCircle(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void helperCarriesLooseItemsToAChest(GameTestHelper helper) {
        IgnisGameTests.helperCarriesLooseItemsToAChest(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void poweredPylonStrikesMonsters(GameTestHelper helper) {
        IgnisGameTests.poweredPylonStrikesMonsters(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void poweredPylonLightsTheDark(GameTestHelper helper) {
        IgnisGameTests.poweredPylonLightsTheDark(helper);
    }
}
