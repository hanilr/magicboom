package com.magicboom.fabric.gametest;

import com.magicboom.gametest.IgnisGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the Ignis spells' GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:empty} template. Generated from {@link IgnisGameTests}; keep the
 * two in step.
 */
public final class IgnisFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    @GameTest(template = TEMPLATE)
    public void novaBurstsAroundTheCaster(GameTestHelper helper) {
        IgnisGameTests.novaBurstsAroundTheCaster(helper);
    }

    @GameTest(template = TEMPLATE)
    public void novaWithNobodyInRangeStillCasts(GameTestHelper helper) {
        IgnisGameTests.novaWithNobodyInRangeStillCasts(helper);
    }

    @GameTest(template = TEMPLATE, batch = "chain")
    public void chainHitsThreeTargetsAtMost(GameTestHelper helper) {
        IgnisGameTests.chainHitsThreeTargetsAtMost(helper);
    }

    @GameTest(template = TEMPLATE)
    public void chainNeedsAFirstTarget(GameTestHelper helper) {
        IgnisGameTests.chainNeedsAFirstTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void meteorBurnsAndBreaksTheGround(GameTestHelper helper) {
        IgnisGameTests.meteorBurnsAndBreaksTheGround(helper);
    }

    @GameTest(template = TEMPLATE)
    public void meteorNeedsGroundInRange(GameTestHelper helper) {
        IgnisGameTests.meteorNeedsGroundInRange(helper);
    }

    @GameTest(template = TEMPLATE)
    public void artifactMakesSpellsBurnLonger(GameTestHelper helper) {
        IgnisGameTests.artifactMakesSpellsBurnLonger(helper);
    }

    @GameTest(template = TEMPLATE)
    public void crystalsStrengthenTheirSchool(GameTestHelper helper) {
        IgnisGameTests.crystalsStrengthenTheirSchool(helper);
    }

    @GameTest(template = TEMPLATE)
    public void runesChangeTheSpellTheyAreSetIn(GameTestHelper helper) {
        IgnisGameTests.runesChangeTheSpellTheyAreSetIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public void ritualRipensCropsInsideACandleCircle(GameTestHelper helper) {
        IgnisGameTests.ritualRipensCropsInsideACandleCircle(helper);
    }

    @GameTest(template = TEMPLATE)
    public void helperCarriesLooseItemsToAChest(GameTestHelper helper) {
        IgnisGameTests.helperCarriesLooseItemsToAChest(helper);
    }

    @GameTest(template = TEMPLATE)
    public void poweredPylonStrikesMonsters(GameTestHelper helper) {
        IgnisGameTests.poweredPylonStrikesMonsters(helper);
    }

    @GameTest(template = TEMPLATE)
    public void poweredPylonLightsTheDark(GameTestHelper helper) {
        IgnisGameTests.poweredPylonLightsTheDark(helper);
    }
}
