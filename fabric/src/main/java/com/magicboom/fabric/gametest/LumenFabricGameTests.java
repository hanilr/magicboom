package com.magicboom.fabric.gametest;

import com.magicboom.gametest.LumenGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the Lumen school's GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:empty} template. Generated from {@link LumenGameTests}; keep the
 * two in step.
 */
public final class LumenFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    @GameTest(template = TEMPLATE)
    public void reflectRaisesAMirror(GameTestHelper helper) {
        LumenGameTests.reflectRaisesAMirror(helper);
    }

    @GameTest(template = TEMPLATE)
    public void nightEyeLetsTheCasterSee(GameTestHelper helper) {
        LumenGameTests.nightEyeLetsTheCasterSee(helper);
    }

    @GameTest(template = TEMPLATE)
    public void dispelStripsEveryEffect(GameTestHelper helper) {
        LumenGameTests.dispelStripsEveryEffect(helper);
    }

    @GameTest(template = TEMPLATE)
    public void aegisMakesTheCasterImmune(GameTestHelper helper) {
        LumenGameTests.aegisMakesTheCasterImmune(helper);
    }

    @GameTest(template = TEMPLATE)
    public void sanctuaryPushesHostilesOut(GameTestHelper helper) {
        LumenGameTests.sanctuaryPushesHostilesOut(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lastStandSavesFromADeathBlow(GameTestHelper helper) {
        LumenGameTests.lastStandSavesFromADeathBlow(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenEntryFromGreetingToTurnIn(GameTestHelper helper) {
        LumenGameTests.lumenEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenKnowledgeCountsCustodia(GameTestHelper helper) {
        LumenGameTests.lumenKnowledgeCountsCustodia(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenMasteryNeedsSolara(GameTestHelper helper) {
        LumenGameTests.lumenMasteryNeedsSolara(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenUniformRaisesHealingAndRegeneratesOutOfCombat(GameTestHelper helper) {
        LumenGameTests.lumenUniformRaisesHealingAndRegeneratesOutOfCombat(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenArtifactRaisesHealingOnlyWhileCarried(GameTestHelper helper) {
        LumenGameTests.lumenArtifactRaisesHealingOnlyWhileCarried(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenSpawnerMakesItsCreatures(GameTestHelper helper) {
        LumenGameTests.lumenSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lightWardenPulsesLight(GameTestHelper helper) {
        LumenGameTests.lightWardenPulsesLight(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenCreaturesHaveTheirStats(GameTestHelper helper) {
        LumenGameTests.lumenCreaturesHaveTheirStats(helper);
    }

    @GameTest(template = TEMPLATE)
    public void solaraPhasesAndAbilities(GameTestHelper helper) {
        LumenGameTests.solaraPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public void solaraOpensFlashLampsFromPhaseTwo(GameTestHelper helper) {
        LumenGameTests.solaraOpensFlashLampsFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenArenaSpawnsSolaraAndCredits(GameTestHelper helper) {
        LumenGameTests.lumenArenaSpawnsSolaraAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenTemplatesMatchTheSites(GameTestHelper helper) {
        LumenGameTests.lumenTemplatesMatchTheSites(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        LumenGameTests.lumenIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lumenVaultOpensOncePerPlayer(GameTestHelper helper) {
        LumenGameTests.lumenVaultOpensOncePerPlayer(helper);
    }
}
