package com.magicboom.fabric.gametest;

import com.magicboom.gametest.WorldGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the world milestone's GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:world_test} template. Generated from {@link WorldGameTests}; keep the
 * two in step.
 */
public final class WorldFabricGameTests {
    private static final String TEMPLATE = "magicboom:world_test";

    @GameTest(template = TEMPLATE)
    public void keeperIsInvulnerable(GameTestHelper helper) {
        WorldGameTests.keeperIsInvulnerable(helper);
    }

    @GameTest(template = TEMPLATE)
    public void keeperRegistersItsShrine(GameTestHelper helper) {
        WorldGameTests.keeperRegistersItsShrine(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineTemplateMatchesLayout(GameTestHelper helper) {
        WorldGameTests.shrineTemplateMatchesLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineStructureIsRegistered(GameTestHelper helper) {
        WorldGameTests.shrineStructureIsRegistered(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineSpanningChunksHasOneKeeper(GameTestHelper helper) {
        WorldGameTests.shrineSpanningChunksHasOneKeeper(helper);
    }

    @GameTest(template = TEMPLATE)
    public void keeperOfCollapsedShrineFades(GameTestHelper helper) {
        WorldGameTests.keeperOfCollapsedShrineFades(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineRotatedClockwise(GameTestHelper helper) {
        WorldGameTests.shrineRotatedClockwise(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineRotatedHalfway(GameTestHelper helper) {
        WorldGameTests.shrineRotatedHalfway(helper);
    }

    @GameTest(template = TEMPLATE)
    public void acceptTeachesLuxAndGivesBonus(GameTestHelper helper) {
        WorldGameTests.acceptTeachesLuxAndGivesBonus(helper);
    }

    @GameTest(template = TEMPLATE)
    public void refuseCollapsesShrineWithoutPortal(GameTestHelper helper) {
        WorldGameTests.refuseCollapsesShrineWithoutPortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public void refuseKeepsShrineWithPortal(GameTestHelper helper) {
        WorldGameTests.refuseKeepsShrineWithPortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public void partialMaterialsTakeNothing(GameTestHelper helper) {
        WorldGameTests.partialMaterialsTakeNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void materialsAcrossStacksBuildPortal(GameTestHelper helper) {
        WorldGameTests.materialsAcrossStacksBuildPortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public void secondPlayerSkipsMaterialStagesWhenPortalBuilt(GameTestHelper helper) {
        WorldGameTests.secondPlayerSkipsMaterialStagesWhenPortalBuilt(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lecternStartsTheDialogue(GameTestHelper helper) {
        WorldGameTests.lecternStartsTheDialogue(helper);
    }

    @GameTest(template = TEMPLATE)
    public void choiceFromFarAwayIsIgnored(GameTestHelper helper) {
        WorldGameTests.choiceFromFarAwayIsIgnored(helper);
    }

    @GameTest(template = TEMPLATE)
    public void optionNotOfferedIsIgnored(GameTestHelper helper) {
        WorldGameTests.optionNotOfferedIsIgnored(helper);
    }

    @GameTest(template = TEMPLATE)
    public void keeperCommandSetsStage(GameTestHelper helper) {
        WorldGameTests.keeperCommandSetsStage(helper);
    }

    @GameTest(template = TEMPLATE)
    public void luxOpensShrinePortal(GameTestHelper helper) {
        WorldGameTests.luxOpensShrinePortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public void luxThroughTheFrameMiddleOpens(GameTestHelper helper) {
        WorldGameTests.luxThroughTheFrameMiddleOpens(helper);
    }

    @GameTest(template = TEMPLATE)
    public void playerFrameOnTheShrineSpotStaysClosed(GameTestHelper helper) {
        WorldGameTests.playerFrameOnTheShrineSpotStaysClosed(helper);
    }

    @GameTest(template = TEMPLATE)
    public void keeperWillNotBuildOnAPlayer(GameTestHelper helper) {
        WorldGameTests.keeperWillNotBuildOnAPlayer(helper);
    }

    @GameTest(template = TEMPLATE)
    public void luxDoesNotOpenPlayerBuiltFrame(GameTestHelper helper) {
        WorldGameTests.luxDoesNotOpenPlayerBuiltFrame(helper);
    }

    @GameTest(template = TEMPLATE)
    public void luxDoesNotOpenBrokenFrame(GameTestHelper helper) {
        WorldGameTests.luxDoesNotOpenBrokenFrame(helper);
    }

    @GameTest(template = TEMPLATE)
    public void luxIntoOpenPortalDoesNothing(GameTestHelper helper) {
        WorldGameTests.luxIntoOpenPortalDoesNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void strangerCannotTravel(GameTestHelper helper) {
        WorldGameTests.strangerCannotTravel(helper);
    }

    @GameTest(template = TEMPLATE)
    public void otherEntitiesDoNotTravel(GameTestHelper helper) {
        WorldGameTests.otherEntitiesDoNotTravel(helper);
    }

    @GameTest(template = TEMPLATE)
    public void returnGateSendsBackToLastPortal(GameTestHelper helper) {
        WorldGameTests.returnGateSendsBackToLastPortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public void returnWithoutLastPortalGoesToSpawn(GameTestHelper helper) {
        WorldGameTests.returnWithoutLastPortalGoesToSpawn(helper);
    }

    @GameTest(template = TEMPLATE)
    public void portalBlockBreaksWithItsFrame(GameTestHelper helper) {
        WorldGameTests.portalBlockBreaksWithItsFrame(helper);
    }

    @GameTest(template = TEMPLATE)
    public void plantBlocksDropThemselves(GameTestHelper helper) {
        WorldGameTests.plantBlocksDropThemselves(helper);
    }

    @GameTest(template = TEMPLATE)
    public void leavesSometimesDropABranch(GameTestHelper helper) {
        WorldGameTests.leavesSometimesDropABranch(helper);
    }

    @GameTest(template = TEMPLATE)
    public void logsCraftIntoPlanksAndBranches(GameTestHelper helper) {
        WorldGameTests.logsCraftIntoPlanksAndBranches(helper);
    }

    @GameTest(template = TEMPLATE)
    public void saplingOutsideTheRegnumNeverGrows(GameTestHelper helper) {
        WorldGameTests.saplingOutsideTheRegnumNeverGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void steviaGrows(GameTestHelper helper) {
        WorldGameTests.steviaGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void genistaGrows(GameTestHelper helper) {
        WorldGameTests.genistaGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void atriplexGrows(GameTestHelper helper) {
        WorldGameTests.atriplexGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void celtisGrows(GameTestHelper helper) {
        WorldGameTests.celtisGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void fraxinusGrows(GameTestHelper helper) {
        WorldGameTests.fraxinusGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void photiniaGrows(GameTestHelper helper) {
        WorldGameTests.photiniaGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void vitexGrows(GameTestHelper helper) {
        WorldGameTests.vitexGrows(helper);
    }

    @GameTest(template = TEMPLATE, batch = "raiders")
    public void raidersHaveStatsAndHex(GameTestHelper helper) {
        WorldGameTests.raidersHaveStatsAndHex(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public void campAndVillageBuild(GameTestHelper helper) {
        WorldGameTests.campAndVillageBuild(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public void raidRunsThreeWaves(GameTestHelper helper) {
        WorldGameTests.raidRunsThreeWaves(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public void warlordDeathLeavesOmen(GameTestHelper helper) {
        WorldGameTests.warlordDeathLeavesOmen(helper);
    }
    @GameTest(template = TEMPLATE)
    public void marauderCampStructureLoads(GameTestHelper helper) {
        WorldGameTests.marauderCampStructureLoads(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public void poolsAreSwimmableAndBucketed(GameTestHelper helper) {
        WorldGameTests.poolsAreSwimmableAndBucketed(helper);
    }
    @GameTest(template = TEMPLATE)
    public void cryingObsidianWakesAGolem(GameTestHelper helper) {
        WorldGameTests.cryingObsidianWakesAGolem(helper);
    }
    @GameTest(template = TEMPLATE)
    public void wizardsRunFromRaiders(GameTestHelper helper) {
        WorldGameTests.wizardsRunFromRaiders(helper);
    }
    @GameTest(template = TEMPLATE)
    public void raidersHuntWizards(GameTestHelper helper) {
        WorldGameTests.raidersHuntWizards(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public void raidEndsWhenPlayersFall(GameTestHelper helper) {
        WorldGameTests.raidEndsWhenPlayersFall(helper);
    }
    @GameTest(template = TEMPLATE)
    public void regnumLifeTakesRoot(GameTestHelper helper) {
        WorldGameTests.regnumLifeTakesRoot(helper);
    }
    @GameTest(template = TEMPLATE)
    public void regnumRealmsAndTerrainsLoad(GameTestHelper helper) {
        WorldGameTests.regnumRealmsAndTerrainsLoad(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forestStalkersCurseTheirVictims(GameTestHelper helper) {
        WorldGameTests.forestStalkersCurseTheirVictims(helper);
    }

    @GameTest(template = TEMPLATE)
    public void advancementsFollowThePlayersState(GameTestHelper helper) {
        WorldGameTests.advancementsFollowThePlayersState(helper);
    }

    @GameTest(template = TEMPLATE)
    public void arenaCreaturesTakeOnlyTheirSchoolsSpells(GameTestHelper helper) {
        WorldGameTests.arenaCreaturesTakeOnlyTheirSchoolsSpells(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wandsAndBooksTakeEnchantments(GameTestHelper helper) {
        WorldGameTests.wandsAndBooksTakeEnchantments(helper);
    }

    @GameTest(template = TEMPLATE)
    public void realmBiomeIsPaintedRoundASchool(GameTestHelper helper) {
        WorldGameTests.realmBiomeIsPaintedRoundASchool(helper);
    }

    @GameTest(template = TEMPLATE)
    public void trainingDummyStands(GameTestHelper helper) {
        WorldGameTests.trainingDummyStands(helper);
    }

    @GameTest(template = TEMPLATE)
    public void everythingHasItsOwnSound(GameTestHelper helper) {
        WorldGameTests.everythingHasItsOwnSound(helper);
    }

    @GameTest(template = TEMPLATE)
    public void arrivalPlatformHoldsTheCompassChest(GameTestHelper helper) {
        WorldGameTests.arrivalPlatformHoldsTheCompassChest(helper);
    }

    @GameTest(template = TEMPLATE)
    public void regnumGroundLoads(GameTestHelper helper) {
        WorldGameTests.regnumGroundLoads(helper);
    }

    @GameTest(template = TEMPLATE)
    public void plantIslandStructureIsRegistered(GameTestHelper helper) {
        WorldGameTests.plantIslandStructureIsRegistered(helper);
    }

    @GameTest(template = TEMPLATE)
    public void pervenireStartsAGlide(GameTestHelper helper) {
        WorldGameTests.pervenireStartsAGlide(helper);
    }

    @GameTest(template = TEMPLATE)
    public void glideEndsOnLanding(GameTestHelper helper) {
        WorldGameTests.glideEndsOnLanding(helper);
    }

    @GameTest(template = TEMPLATE)
    public void pervenireFailsWhileRiding(GameTestHelper helper) {
        WorldGameTests.pervenireFailsWhileRiding(helper);
    }

    @GameTest(template = TEMPLATE)
    public void guardianTeachesPervenire(GameTestHelper helper) {
        WorldGameTests.guardianTeachesPervenire(helper);
    }

    @GameTest(template = TEMPLATE)
    public void voidFallReturnsWithHalfHealth(GameTestHelper helper) {
        WorldGameTests.voidFallReturnsWithHalfHealth(helper);
    }

    @GameTest(template = TEMPLATE)
    public void masterIsPutInHisChamberOnce(GameTestHelper helper) {
        WorldGameTests.masterIsPutInHisChamberOnce(helper);
    }

    @GameTest(template = TEMPLATE)
    public void schoolSpawnerKeepsItsCapOutsideTheTower(GameTestHelper helper) {
        WorldGameTests.schoolSpawnerKeepsItsCapOutsideTheTower(helper);
    }

    @GameTest(template = TEMPLATE)
    public void riftMovesPlayerInsideTheArena(GameTestHelper helper) {
        WorldGameTests.riftMovesPlayerInsideTheArena(helper);
    }

    @GameTest(template = TEMPLATE)
    public void altarStartsFightAndSealsTheArch(GameTestHelper helper) {
        WorldGameTests.altarStartsFightAndSealsTheArch(helper);
    }

    @GameTest(template = TEMPLATE)
    public void waveAdvancesWhenItsCreaturesDie(GameTestHelper helper) {
        WorldGameTests.waveAdvancesWhenItsCreaturesDie(helper);
    }

    @GameTest(template = TEMPLATE)
    public void fightFailsWhenTheFighterLeaves(GameTestHelper helper) {
        WorldGameTests.fightFailsWhenTheFighterLeaves(helper);
    }

    @GameTest(template = TEMPLATE)
    public void arenaClearCreditsEveryoneInside(GameTestHelper helper) {
        WorldGameTests.arenaClearCreditsEveryoneInside(helper);
    }

    @GameTest(template = TEMPLATE)
    public void idleArenaClearsALeftoverSealAndRifts(GameTestHelper helper) {
        WorldGameTests.idleArenaClearsALeftoverSealAndRifts(helper);
    }

    @GameTest(template = TEMPLATE)
    public void unloadedFightFailsInsteadOfClearing(GameTestHelper helper) {
        WorldGameTests.unloadedFightFailsInsteadOfClearing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void escapedArenaCreatureIsBroughtBack(GameTestHelper helper) {
        WorldGameTests.escapedArenaCreatureIsBroughtBack(helper);
    }
}
