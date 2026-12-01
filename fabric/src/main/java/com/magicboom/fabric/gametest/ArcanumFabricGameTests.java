package com.magicboom.fabric.gametest;

import com.magicboom.gametest.ArcanumGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the Arcanum spells' GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:empty} template. Generated from {@link ArcanumGameTests}; keep the
 * two in step.
 */
public final class ArcanumFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    @GameTest(template = TEMPLATE)
    public void beamHitsEveryCreatureOnTheLine(GameTestHelper helper) {
        ArcanumGameTests.beamHitsEveryCreatureOnTheLine(helper);
    }

    @GameTest(template = TEMPLATE)
    public void beamStopsAtAWall(GameTestHelper helper) {
        ArcanumGameTests.beamStopsAtAWall(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_arcanum")
    public void beamSparesPlayersWithoutPvp(GameTestHelper helper) {
        ArcanumGameTests.beamSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void seekerTurnsTowardACreatureOffToTheSide(GameTestHelper helper) {
        ArcanumGameTests.seekerTurnsTowardACreatureOffToTheSide(helper);
    }

    @GameTest(template = TEMPLATE)
    public void ricochetJumpsBetweenCreatures(GameTestHelper helper) {
        ArcanumGameTests.ricochetJumpsBetweenCreatures(helper);
    }

    @GameTest(template = TEMPLATE)
    public void swarmFiresFiveProjectiles(GameTestHelper helper) {
        ArcanumGameTests.swarmFiresFiveProjectiles(helper);
    }

    @GameTest(template = TEMPLATE)
    public void markRaisesDamageTaken(GameTestHelper helper) {
        ArcanumGameTests.markRaisesDamageTaken(helper);
    }

    @GameTest(template = TEMPLATE)
    public void confusedMobLosesItsTarget(GameTestHelper helper) {
        ArcanumGameTests.confusedMobLosesItsTarget(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_arcanum")
    public void confuseSparesPlayersWithoutPvp(GameTestHelper helper) {
        ArcanumGameTests.confuseSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void bossesRefuseConfuseSwapAndPolymorph(GameTestHelper helper) {
        ArcanumGameTests.bossesRefuseConfuseSwapAndPolymorph(helper);
    }

    @GameTest(template = TEMPLATE)
    public void swapTradesPlaces(GameTestHelper helper) {
        ArcanumGameTests.swapTradesPlaces(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_arcanum")
    public void swapSparesPlayersWithoutPvp(GameTestHelper helper) {
        ArcanumGameTests.swapSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public void polymorphTurnsAMobIntoAChickenAndBack(GameTestHelper helper) {
        ArcanumGameTests.polymorphTurnsAMobIntoAChickenAndBack(helper);
    }

    @GameTest(template = TEMPLATE)
    public void killingThePolymorphChickenKillsTheMob(GameTestHelper helper) {
        ArcanumGameTests.killingThePolymorphChickenKillsTheMob(helper);
    }

    @GameTest(template = TEMPLATE)
    public void polymorphRefusesNamedMobs(GameTestHelper helper) {
        ArcanumGameTests.polymorphRefusesNamedMobs(helper);
    }

    @GameTest(template = TEMPLATE)
    public void invulnerableMobsCannotBeChangedOrMoved(GameTestHelper helper) {
        ArcanumGameTests.invulnerableMobsCannotBeChangedOrMoved(helper);
    }

    @GameTest(template = TEMPLATE)
    public void polymorphRefusesPlayers(GameTestHelper helper) {
        ArcanumGameTests.polymorphRefusesPlayers(helper);
    }

    @GameTest(template = TEMPLATE)
    public void repairRestoresAQuarter(GameTestHelper helper) {
        ArcanumGameTests.repairRestoresAQuarter(helper);
    }

    @GameTest(template = TEMPLATE)
    public void repairRefusesWandsAndWholeItems(GameTestHelper helper) {
        ArcanumGameTests.repairRefusesWandsAndWholeItems(helper);
    }

    @GameTest(template = TEMPLATE)
    public void recallTakesTheCasterHome(GameTestHelper helper) {
        ArcanumGameTests.recallTakesTheCasterHome(helper);
    }

    @GameTest(template = TEMPLATE)
    public void enchantLendsOneEnchantmentForAWhile(GameTestHelper helper) {
        ArcanumGameTests.enchantLendsOneEnchantmentForAWhile(helper);
    }

    @GameTest(template = TEMPLATE)
    public void droppedItemLosesItsLentEnchantment(GameTestHelper helper) {
        ArcanumGameTests.droppedItemLosesItsLentEnchantment(helper);
    }

    @GameTest(template = TEMPLATE)
    public void anvilAndGrindstoneRefuseLentEnchantments(GameTestHelper helper) {
        ArcanumGameTests.anvilAndGrindstoneRefuseLentEnchantments(helper);
    }

    @GameTest(template = TEMPLATE)
    public void pocketKeepsItemsBetweenCasts(GameTestHelper helper) {
        ArcanumGameTests.pocketKeepsItemsBetweenCasts(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_on_mirror")
    public void mirrorWardCopiesABoltBack(GameTestHelper helper) {
        ArcanumGameTests.mirrorWardCopiesABoltBack(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_on_mirror_both")
    public void twoMirrorWardsStopAfterOneCopyEach(GameTestHelper helper) {
        ArcanumGameTests.twoMirrorWardsStopAfterOneCopyEach(helper);
    }

    @GameTest(template = TEMPLATE)
    public void portalSendsAMobToTheOtherEnd(GameTestHelper helper) {
        ArcanumGameTests.portalSendsAMobToTheOtherEnd(helper);
    }

    @GameTest(template = TEMPLATE)
    public void portalNeedsGroundInReach(GameTestHelper helper) {
        ArcanumGameTests.portalNeedsGroundInReach(helper);
    }

    @GameTest(template = TEMPLATE)
    public void sentryShootsAHostileMob(GameTestHelper helper) {
        ArcanumGameTests.sentryShootsAHostileMob(helper);
    }
}
