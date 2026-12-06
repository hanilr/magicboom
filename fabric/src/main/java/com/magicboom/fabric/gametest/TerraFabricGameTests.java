package com.magicboom.fabric.gametest;

import com.magicboom.gametest.TerraGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the Terra school's GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:empty} template. Generated from {@link TerraGameTests}; keep the
 * two in step.
 */
public final class TerraFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    @GameTest(template = TEMPLATE)
    public void venomPoisonsTheTarget(GameTestHelper helper) {
        TerraGameTests.venomPoisonsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void quakeShakesTheGround(GameTestHelper helper) {
        TerraGameTests.quakeShakesTheGround(helper);
    }

    @GameTest(template = TEMPLATE)
    public void quakeWithNobodyInRangeCostsNothing(GameTestHelper helper) {
        TerraGameTests.quakeWithNobodyInRangeCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void barrierRaisesAWallThatFades(GameTestHelper helper) {
        TerraGameTests.barrierRaisesAWallThatFades(helper);
    }

    @GameTest(template = TEMPLATE)
    public void barrierNeedsGroundInRange(GameTestHelper helper) {
        TerraGameTests.barrierNeedsGroundInRange(helper);
    }

    @GameTest(template = TEMPLATE)
    public void thornsHurtAttackers(GameTestHelper helper) {
        TerraGameTests.thornsHurtAttackers(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lancePiercesALine(GameTestHelper helper) {
        TerraGameTests.lancePiercesALine(helper);
    }

    @GameTest(template = TEMPLATE)
    public void crushHurtsAndPins(GameTestHelper helper) {
        TerraGameTests.crushHurtsAndPins(helper);
    }

    @GameTest(template = TEMPLATE)
    public void petrifyStopsAMobButNotABoss(GameTestHelper helper) {
        TerraGameTests.petrifyStopsAMobButNotABoss(helper);
    }

    @GameTest(template = TEMPLATE)
    public void familiarFollowsThenFades(GameTestHelper helper) {
        TerraGameTests.familiarFollowsThenFades(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraEntryFromGreetingToTurnIn(GameTestHelper helper) {
        TerraGameTests.terraEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraKnowledgeCountsComminuere(GameTestHelper helper) {
        TerraGameTests.terraKnowledgeCountsComminuere(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraMasteryNeedsTerramach(GameTestHelper helper) {
        TerraGameTests.terraMasteryNeedsTerramach(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraQuestBoardShowsTerra(GameTestHelper helper) {
        TerraGameTests.terraQuestBoardShowsTerra(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraUniformRaisesTerraPowerAndStopsPoison(GameTestHelper helper) {
        TerraGameTests.terraUniformRaisesTerraPowerAndStopsPoison(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraArtifactGivesArmorOnNaturalGroundOnly(GameTestHelper helper) {
        TerraGameTests.terraArtifactGivesArmorOnNaturalGroundOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraSpawnerMakesItsCreatures(GameTestHelper helper) {
        TerraGameTests.terraSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public void stoneSentinelSlamsTheGround(GameTestHelper helper) {
        TerraGameTests.stoneSentinelSlamsTheGround(helper);
    }

    @GameTest(template = TEMPLATE)
    public void netheriteBoltKillsACrawlerInTwoShots(GameTestHelper helper) {
        TerraGameTests.netheriteBoltKillsACrawlerInTwoShots(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terramachPhasesAndAbilities(GameTestHelper helper) {
        TerraGameTests.terramachPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terramachQuicksandFromPhaseTwo(GameTestHelper helper) {
        TerraGameTests.terramachQuicksandFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraArenaSpawnsTerramachAndCredits(GameTestHelper helper) {
        TerraGameTests.terraArenaSpawnsTerramachAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraTemplatesMatchTheSites(GameTestHelper helper) {
        TerraGameTests.terraTemplatesMatchTheSites(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        TerraGameTests.terraIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public void terraVaultOpensOncePerPlayer(GameTestHelper helper) {
        TerraGameTests.terraVaultOpensOncePerPlayer(helper);
    }
}
