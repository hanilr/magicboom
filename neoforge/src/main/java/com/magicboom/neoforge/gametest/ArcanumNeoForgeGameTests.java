package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.ArcanumGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the Arcanum spells' GameTests for NeoForge, on the {@code magicboom:empty}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link ArcanumGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ArcanumNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    @GameTest(template = TEMPLATE)
    public static void beamHitsEveryCreatureOnTheLine(GameTestHelper helper) {
        ArcanumGameTests.beamHitsEveryCreatureOnTheLine(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void beamStopsAtAWall(GameTestHelper helper) {
        ArcanumGameTests.beamStopsAtAWall(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_arcanum")
    public static void beamSparesPlayersWithoutPvp(GameTestHelper helper) {
        ArcanumGameTests.beamSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void seekerTurnsTowardACreatureOffToTheSide(GameTestHelper helper) {
        ArcanumGameTests.seekerTurnsTowardACreatureOffToTheSide(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ricochetJumpsBetweenCreatures(GameTestHelper helper) {
        ArcanumGameTests.ricochetJumpsBetweenCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void swarmFiresFiveProjectiles(GameTestHelper helper) {
        ArcanumGameTests.swarmFiresFiveProjectiles(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void markRaisesDamageTaken(GameTestHelper helper) {
        ArcanumGameTests.markRaisesDamageTaken(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void confusedMobLosesItsTarget(GameTestHelper helper) {
        ArcanumGameTests.confusedMobLosesItsTarget(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_arcanum")
    public static void confuseSparesPlayersWithoutPvp(GameTestHelper helper) {
        ArcanumGameTests.confuseSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void bossesRefuseConfuseSwapAndPolymorph(GameTestHelper helper) {
        ArcanumGameTests.bossesRefuseConfuseSwapAndPolymorph(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void swapTradesPlaces(GameTestHelper helper) {
        ArcanumGameTests.swapTradesPlaces(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_arcanum")
    public static void swapSparesPlayersWithoutPvp(GameTestHelper helper) {
        ArcanumGameTests.swapSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void polymorphTurnsAMobIntoAChickenAndBack(GameTestHelper helper) {
        ArcanumGameTests.polymorphTurnsAMobIntoAChickenAndBack(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void killingThePolymorphChickenKillsTheMob(GameTestHelper helper) {
        ArcanumGameTests.killingThePolymorphChickenKillsTheMob(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void polymorphRefusesNamedMobs(GameTestHelper helper) {
        ArcanumGameTests.polymorphRefusesNamedMobs(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void invulnerableMobsCannotBeChangedOrMoved(GameTestHelper helper) {
        ArcanumGameTests.invulnerableMobsCannotBeChangedOrMoved(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void polymorphRefusesPlayers(GameTestHelper helper) {
        ArcanumGameTests.polymorphRefusesPlayers(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void repairRestoresAQuarter(GameTestHelper helper) {
        ArcanumGameTests.repairRestoresAQuarter(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void repairRefusesWandsAndWholeItems(GameTestHelper helper) {
        ArcanumGameTests.repairRefusesWandsAndWholeItems(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void recallTakesTheCasterHome(GameTestHelper helper) {
        ArcanumGameTests.recallTakesTheCasterHome(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void enchantLendsOneEnchantmentForAWhile(GameTestHelper helper) {
        ArcanumGameTests.enchantLendsOneEnchantmentForAWhile(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void droppedItemLosesItsLentEnchantment(GameTestHelper helper) {
        ArcanumGameTests.droppedItemLosesItsLentEnchantment(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void anvilAndGrindstoneRefuseLentEnchantments(GameTestHelper helper) {
        ArcanumGameTests.anvilAndGrindstoneRefuseLentEnchantments(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void pocketKeepsItemsBetweenCasts(GameTestHelper helper) {
        ArcanumGameTests.pocketKeepsItemsBetweenCasts(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_on_mirror")
    public static void mirrorWardCopiesABoltBack(GameTestHelper helper) {
        ArcanumGameTests.mirrorWardCopiesABoltBack(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_on_mirror_both")
    public static void twoMirrorWardsStopAfterOneCopyEach(GameTestHelper helper) {
        ArcanumGameTests.twoMirrorWardsStopAfterOneCopyEach(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void portalSendsAMobToTheOtherEnd(GameTestHelper helper) {
        ArcanumGameTests.portalSendsAMobToTheOtherEnd(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void portalNeedsGroundInReach(GameTestHelper helper) {
        ArcanumGameTests.portalNeedsGroundInReach(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void sentryShootsAHostileMob(GameTestHelper helper) {
        ArcanumGameTests.sentryShootsAHostileMob(helper);
    }
}
