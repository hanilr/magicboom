package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.WorldGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the world milestone's GameTests for NeoForge, on the {@code magicboom:world_test}
 * template (see {@link MagicBoomNeoForgeGameTests} for how the name resolves). Generated from
 * {@link WorldGameTests}; keep the two in step.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorldNeoForgeGameTests {
    private static final String TEMPLATE = "world_test";

    @GameTest(template = TEMPLATE)
    public static void keeperIsInvulnerable(GameTestHelper helper) {
        WorldGameTests.keeperIsInvulnerable(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void keeperRegistersItsShrine(GameTestHelper helper) {
        WorldGameTests.keeperRegistersItsShrine(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shrineTemplateMatchesLayout(GameTestHelper helper) {
        WorldGameTests.shrineTemplateMatchesLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shrineStructureIsRegistered(GameTestHelper helper) {
        WorldGameTests.shrineStructureIsRegistered(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shrineSpanningChunksHasOneKeeper(GameTestHelper helper) {
        WorldGameTests.shrineSpanningChunksHasOneKeeper(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void keeperOfCollapsedShrineFades(GameTestHelper helper) {
        WorldGameTests.keeperOfCollapsedShrineFades(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shrineRotatedClockwise(GameTestHelper helper) {
        WorldGameTests.shrineRotatedClockwise(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shrineRotatedHalfway(GameTestHelper helper) {
        WorldGameTests.shrineRotatedHalfway(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void acceptTeachesLuxAndGivesBonus(GameTestHelper helper) {
        WorldGameTests.acceptTeachesLuxAndGivesBonus(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void refuseCollapsesShrineWithoutPortal(GameTestHelper helper) {
        WorldGameTests.refuseCollapsesShrineWithoutPortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void refuseKeepsShrineWithPortal(GameTestHelper helper) {
        WorldGameTests.refuseKeepsShrineWithPortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void partialMaterialsTakeNothing(GameTestHelper helper) {
        WorldGameTests.partialMaterialsTakeNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void materialsAcrossStacksBuildPortal(GameTestHelper helper) {
        WorldGameTests.materialsAcrossStacksBuildPortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void secondPlayerSkipsMaterialStagesWhenPortalBuilt(GameTestHelper helper) {
        WorldGameTests.secondPlayerSkipsMaterialStagesWhenPortalBuilt(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lecternStartsTheDialogue(GameTestHelper helper) {
        WorldGameTests.lecternStartsTheDialogue(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void choiceFromFarAwayIsIgnored(GameTestHelper helper) {
        WorldGameTests.choiceFromFarAwayIsIgnored(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void optionNotOfferedIsIgnored(GameTestHelper helper) {
        WorldGameTests.optionNotOfferedIsIgnored(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void keeperCommandSetsStage(GameTestHelper helper) {
        WorldGameTests.keeperCommandSetsStage(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void luxOpensShrinePortal(GameTestHelper helper) {
        WorldGameTests.luxOpensShrinePortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void luxThroughTheFrameMiddleOpens(GameTestHelper helper) {
        WorldGameTests.luxThroughTheFrameMiddleOpens(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void playerFrameOnTheShrineSpotStaysClosed(GameTestHelper helper) {
        WorldGameTests.playerFrameOnTheShrineSpotStaysClosed(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void keeperWillNotBuildOnAPlayer(GameTestHelper helper) {
        WorldGameTests.keeperWillNotBuildOnAPlayer(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void luxDoesNotOpenPlayerBuiltFrame(GameTestHelper helper) {
        WorldGameTests.luxDoesNotOpenPlayerBuiltFrame(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void luxDoesNotOpenBrokenFrame(GameTestHelper helper) {
        WorldGameTests.luxDoesNotOpenBrokenFrame(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void luxIntoOpenPortalDoesNothing(GameTestHelper helper) {
        WorldGameTests.luxIntoOpenPortalDoesNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void strangerCannotTravel(GameTestHelper helper) {
        WorldGameTests.strangerCannotTravel(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void otherEntitiesDoNotTravel(GameTestHelper helper) {
        WorldGameTests.otherEntitiesDoNotTravel(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void returnGateSendsBackToLastPortal(GameTestHelper helper) {
        WorldGameTests.returnGateSendsBackToLastPortal(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void returnWithoutLastPortalGoesToSpawn(GameTestHelper helper) {
        WorldGameTests.returnWithoutLastPortalGoesToSpawn(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void portalBlockBreaksWithItsFrame(GameTestHelper helper) {
        WorldGameTests.portalBlockBreaksWithItsFrame(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void plantBlocksDropThemselves(GameTestHelper helper) {
        WorldGameTests.plantBlocksDropThemselves(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void leavesSometimesDropABranch(GameTestHelper helper) {
        WorldGameTests.leavesSometimesDropABranch(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void logsCraftIntoPlanksAndBranches(GameTestHelper helper) {
        WorldGameTests.logsCraftIntoPlanksAndBranches(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void saplingOutsideTheRegnumNeverGrows(GameTestHelper helper) {
        WorldGameTests.saplingOutsideTheRegnumNeverGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void steviaGrows(GameTestHelper helper) {
        WorldGameTests.steviaGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void genistaGrows(GameTestHelper helper) {
        WorldGameTests.genistaGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void atriplexGrows(GameTestHelper helper) {
        WorldGameTests.atriplexGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void celtisGrows(GameTestHelper helper) {
        WorldGameTests.celtisGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void fraxinusGrows(GameTestHelper helper) {
        WorldGameTests.fraxinusGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void photiniaGrows(GameTestHelper helper) {
        WorldGameTests.photiniaGrows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void vitexGrows(GameTestHelper helper) {
        WorldGameTests.vitexGrows(helper);
    }

    @GameTest(template = TEMPLATE, batch = "raiders")
    public static void raidersHaveStatsAndHex(GameTestHelper helper) {
        WorldGameTests.raidersHaveStatsAndHex(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public static void campAndVillageBuild(GameTestHelper helper) {
        WorldGameTests.campAndVillageBuild(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public static void raidRunsThreeWaves(GameTestHelper helper) {
        WorldGameTests.raidRunsThreeWaves(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public static void warlordDeathLeavesOmen(GameTestHelper helper) {
        WorldGameTests.warlordDeathLeavesOmen(helper);
    }
    @GameTest(template = TEMPLATE)
    public static void marauderCampStructureLoads(GameTestHelper helper) {
        WorldGameTests.marauderCampStructureLoads(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public static void poolsAreSwimmableAndBucketed(GameTestHelper helper) {
        WorldGameTests.poolsAreSwimmableAndBucketed(helper);
    }
    @GameTest(template = TEMPLATE)
    public static void cryingObsidianWakesAGolem(GameTestHelper helper) {
        WorldGameTests.cryingObsidianWakesAGolem(helper);
    }
    @GameTest(template = TEMPLATE)
    public static void wizardsRunFromRaiders(GameTestHelper helper) {
        WorldGameTests.wizardsRunFromRaiders(helper);
    }
    @GameTest(template = TEMPLATE)
    public static void raidersHuntWizards(GameTestHelper helper) {
        WorldGameTests.raidersHuntWizards(helper);
    }
    @GameTest(template = TEMPLATE, batch = "raiders")
    public static void raidEndsWhenPlayersFall(GameTestHelper helper) {
        WorldGameTests.raidEndsWhenPlayersFall(helper);
    }
    @GameTest(template = TEMPLATE)
    public static void regnumLifeTakesRoot(GameTestHelper helper) {
        WorldGameTests.regnumLifeTakesRoot(helper);
    }
    @GameTest(template = TEMPLATE)
    public static void regnumRealmsAndTerrainsLoad(GameTestHelper helper) {
        WorldGameTests.regnumRealmsAndTerrainsLoad(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forestStalkersCurseTheirVictims(GameTestHelper helper) {
        WorldGameTests.forestStalkersCurseTheirVictims(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void advancementsFollowThePlayersState(GameTestHelper helper) {
        WorldGameTests.advancementsFollowThePlayersState(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void arenaCreaturesTakeOnlyTheirSchoolsSpells(GameTestHelper helper) {
        WorldGameTests.arenaCreaturesTakeOnlyTheirSchoolsSpells(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wandsAndBooksTakeEnchantments(GameTestHelper helper) {
        WorldGameTests.wandsAndBooksTakeEnchantments(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void realmBiomeIsPaintedRoundASchool(GameTestHelper helper) {
        WorldGameTests.realmBiomeIsPaintedRoundASchool(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void trainingDummyStands(GameTestHelper helper) {
        WorldGameTests.trainingDummyStands(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void everythingHasItsOwnSound(GameTestHelper helper) {
        WorldGameTests.everythingHasItsOwnSound(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void arrivalPlatformHoldsTheCompassChest(GameTestHelper helper) {
        WorldGameTests.arrivalPlatformHoldsTheCompassChest(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void regnumGroundLoads(GameTestHelper helper) {
        WorldGameTests.regnumGroundLoads(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void plantIslandStructureIsRegistered(GameTestHelper helper) {
        WorldGameTests.plantIslandStructureIsRegistered(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void pervenireStartsAGlide(GameTestHelper helper) {
        WorldGameTests.pervenireStartsAGlide(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void glideEndsOnLanding(GameTestHelper helper) {
        WorldGameTests.glideEndsOnLanding(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void pervenireFailsWhileRiding(GameTestHelper helper) {
        WorldGameTests.pervenireFailsWhileRiding(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void guardianTeachesPervenire(GameTestHelper helper) {
        WorldGameTests.guardianTeachesPervenire(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void voidFallReturnsWithHalfHealth(GameTestHelper helper) {
        WorldGameTests.voidFallReturnsWithHalfHealth(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void masterIsPutInHisChamberOnce(GameTestHelper helper) {
        WorldGameTests.masterIsPutInHisChamberOnce(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void schoolSpawnerKeepsItsCapOutsideTheTower(GameTestHelper helper) {
        WorldGameTests.schoolSpawnerKeepsItsCapOutsideTheTower(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void riftMovesPlayerInsideTheArena(GameTestHelper helper) {
        WorldGameTests.riftMovesPlayerInsideTheArena(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void altarStartsFightAndSealsTheArch(GameTestHelper helper) {
        WorldGameTests.altarStartsFightAndSealsTheArch(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void waveAdvancesWhenItsCreaturesDie(GameTestHelper helper) {
        WorldGameTests.waveAdvancesWhenItsCreaturesDie(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void fightFailsWhenTheFighterLeaves(GameTestHelper helper) {
        WorldGameTests.fightFailsWhenTheFighterLeaves(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void arenaClearCreditsEveryoneInside(GameTestHelper helper) {
        WorldGameTests.arenaClearCreditsEveryoneInside(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void idleArenaClearsALeftoverSealAndRifts(GameTestHelper helper) {
        WorldGameTests.idleArenaClearsALeftoverSealAndRifts(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void unloadedFightFailsInsteadOfClearing(GameTestHelper helper) {
        WorldGameTests.unloadedFightFailsInsteadOfClearing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void escapedArenaCreatureIsBroughtBack(GameTestHelper helper) {
        WorldGameTests.escapedArenaCreatureIsBroughtBack(helper);
    }
}
