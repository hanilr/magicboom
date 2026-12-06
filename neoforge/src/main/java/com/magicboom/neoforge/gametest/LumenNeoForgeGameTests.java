package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.LumenGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the Lumen school's GameTests for NeoForge, on the {@code magicboom:empty}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link LumenGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LumenNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public static void reflectRaisesAMirror(GameTestHelper helper) {
        LumenGameTests.reflectRaisesAMirror(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void nightEyeLetsTheCasterSee(GameTestHelper helper) {
        LumenGameTests.nightEyeLetsTheCasterSee(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void dispelStripsEveryEffect(GameTestHelper helper) {
        LumenGameTests.dispelStripsEveryEffect(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void aegisMakesTheCasterImmune(GameTestHelper helper) {
        LumenGameTests.aegisMakesTheCasterImmune(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void sanctuaryPushesHostilesOut(GameTestHelper helper) {
        LumenGameTests.sanctuaryPushesHostilesOut(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lastStandSavesFromADeathBlow(GameTestHelper helper) {
        LumenGameTests.lastStandSavesFromADeathBlow(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenEntryFromGreetingToTurnIn(GameTestHelper helper) {
        LumenGameTests.lumenEntryFromGreetingToTurnIn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenKnowledgeCountsCustodia(GameTestHelper helper) {
        LumenGameTests.lumenKnowledgeCountsCustodia(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenMasteryNeedsSolara(GameTestHelper helper) {
        LumenGameTests.lumenMasteryNeedsSolara(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenUniformRaisesHealingAndRegeneratesOutOfCombat(GameTestHelper helper) {
        LumenGameTests.lumenUniformRaisesHealingAndRegeneratesOutOfCombat(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenArtifactRaisesHealingOnlyWhileCarried(GameTestHelper helper) {
        LumenGameTests.lumenArtifactRaisesHealingOnlyWhileCarried(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenSpawnerMakesItsCreatures(GameTestHelper helper) {
        LumenGameTests.lumenSpawnerMakesItsCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lightWardenPulsesLight(GameTestHelper helper) {
        LumenGameTests.lightWardenPulsesLight(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenCreaturesHaveTheirStats(GameTestHelper helper) {
        LumenGameTests.lumenCreaturesHaveTheirStats(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void solaraPhasesAndAbilities(GameTestHelper helper) {
        LumenGameTests.solaraPhasesAndAbilities(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void solaraOpensFlashLampsFromPhaseTwo(GameTestHelper helper) {
        LumenGameTests.solaraOpensFlashLampsFromPhaseTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenArenaSpawnsSolaraAndCredits(GameTestHelper helper) {
        LumenGameTests.lumenArenaSpawnsSolaraAndCredits(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenTemplatesMatchTheSites(GameTestHelper helper) {
        LumenGameTests.lumenTemplatesMatchTheSites(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        LumenGameTests.lumenIsPlacedInTheRegnumLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lumenVaultOpensOncePerPlayer(GameTestHelper helper) {
        LumenGameTests.lumenVaultOpensOncePerPlayer(helper);
    }
}
