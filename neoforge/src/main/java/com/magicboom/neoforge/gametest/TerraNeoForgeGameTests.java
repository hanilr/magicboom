package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.TerraGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the Terra school's GameTests for NeoForge, on the {@code magicboom:empty}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link TerraGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TerraNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public static void venomPoisonsTheTarget(GameTestHelper helper) {
        TerraGameTests.venomPoisonsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void quakeShakesTheGround(GameTestHelper helper) {
        TerraGameTests.quakeShakesTheGround(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void quakeWithNobodyInRangeCostsNothing(GameTestHelper helper) {
        TerraGameTests.quakeWithNobodyInRangeCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void barrierRaisesAWallThatFades(GameTestHelper helper) {
        TerraGameTests.barrierRaisesAWallThatFades(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void barrierNeedsGroundInRange(GameTestHelper helper) {
        TerraGameTests.barrierNeedsGroundInRange(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void thornsHurtAttackers(GameTestHelper helper) {
        TerraGameTests.thornsHurtAttackers(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lancePiercesALine(GameTestHelper helper) {
        TerraGameTests.lancePiercesALine(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void crushHurtsAndPins(GameTestHelper helper) {
        TerraGameTests.crushHurtsAndPins(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void petrifyStopsAMobButNotABoss(GameTestHelper helper) {
        TerraGameTests.petrifyStopsAMobButNotABoss(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void familiarFollowsThenFades(GameTestHelper helper) {
        TerraGameTests.familiarFollowsThenFades(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraEntryFromGreetingToTurnIn(GameTestHelper helper) {
        TerraGameTests.terraEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraKnowledgeCountsComminuere(GameTestHelper helper) {
        TerraGameTests.terraKnowledgeCountsComminuere(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraMasteryNeedsTerramach(GameTestHelper helper) {
        TerraGameTests.terraMasteryNeedsTerramach(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraQuestBoardShowsTerra(GameTestHelper helper) {
        TerraGameTests.terraQuestBoardShowsTerra(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraUniformRaisesTerraPowerAndStopsPoison(GameTestHelper helper) {
        TerraGameTests.terraUniformRaisesTerraPowerAndStopsPoison(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraArtifactGivesArmorOnNaturalGroundOnly(GameTestHelper helper) {
        TerraGameTests.terraArtifactGivesArmorOnNaturalGroundOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraSpawnerMakesItsCreatures(GameTestHelper helper) {
        TerraGameTests.terraSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void stoneSentinelSlamsTheGround(GameTestHelper helper) {
        TerraGameTests.stoneSentinelSlamsTheGround(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void netheriteBoltKillsACrawlerInTwoShots(GameTestHelper helper) {
        TerraGameTests.netheriteBoltKillsACrawlerInTwoShots(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terramachPhasesAndAbilities(GameTestHelper helper) {
        TerraGameTests.terramachPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terramachQuicksandFromPhaseTwo(GameTestHelper helper) {
        TerraGameTests.terramachQuicksandFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraArenaSpawnsTerramachAndCredits(GameTestHelper helper) {
        TerraGameTests.terraArenaSpawnsTerramachAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraTemplatesMatchTheSites(GameTestHelper helper) {
        TerraGameTests.terraTemplatesMatchTheSites(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        TerraGameTests.terraIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void terraVaultOpensOncePerPlayer(GameTestHelper helper) {
        TerraGameTests.terraVaultOpensOncePerPlayer(helper);
    }
}
