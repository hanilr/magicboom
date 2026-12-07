package com.magicboom.fabric.gametest;

import com.magicboom.gametest.ClaimDenial;
import com.magicboom.gametest.MagicBoomGameTests;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionResult;

/**
 * Declares the shared GameTests for Fabric (the {@code fabric-gametest} entrypoint). Fabric uses
 * the template string as the structure id, so it is fully qualified here.
 */
public final class MagicBoomFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    // A stand-in claim mod for the claim tests, listening to the same event real ones do.
    static {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> ClaimDenial.use ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    @GameTest(template = TEMPLATE)
    public void mendHealsALearnedCaster(GameTestHelper helper) {
        MagicBoomGameTests.mendHealsALearnedCaster(helper);
    }

    @GameTest(template = TEMPLATE)
    public void minorPotionRestoresHalfUpToTheMaximum(GameTestHelper helper) {
        MagicBoomGameTests.minorPotionRestoresHalfUpToTheMaximum(helper);
    }

    @GameTest(template = TEMPLATE)
    public void growthPotionStopsAtFive(GameTestHelper helper) {
        MagicBoomGameTests.growthPotionStopsAtFive(helper);
    }

    @GameTest(template = TEMPLATE)
    public void potionRecipeWantsWaterOnly(GameTestHelper helper) {
        MagicBoomGameTests.potionRecipeWantsWaterOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public void mendAtFullHealthIsFree(GameTestHelper helper) {
        MagicBoomGameTests.mendAtFullHealthIsFree(helper);
    }

    @GameTest(template = TEMPLATE)
    public void blinkWhileRidingIsRefused(GameTestHelper helper) {
        MagicBoomGameTests.blinkWhileRidingIsRefused(helper);
    }

    @GameTest(template = TEMPLATE)
    public void sightSkipsTheMountAndProtectedPlayers(GameTestHelper helper) {
        MagicBoomGameTests.sightSkipsTheMountAndProtectedPlayers(helper);
    }

    @GameTest(template = TEMPLATE)
    public void blockedBoltLeavesNoFire(GameTestHelper helper) {
        MagicBoomGameTests.blockedBoltLeavesNoFire(helper);
    }

    @GameTest(template = TEMPLATE)
    public void upgradingABookKeepsTheSelection(GameTestHelper helper) {
        MagicBoomGameTests.upgradingABookKeepsTheSelection(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void mistypeHurtsAndCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.mistypeHurtsAndCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void notLearnedCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.notLearnedCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void cooldownBlocksSecondCast(GameTestHelper helper) {
        MagicBoomGameTests.cooldownBlocksSecondCast(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void wardAbsorbsThenExpires(GameTestHelper helper) {
        MagicBoomGameTests.wardAbsorbsThenExpires(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wardRecastDoesNotStack(GameTestHelper helper) {
        MagicBoomGameTests.wardRecastDoesNotStack(helper);
    }

    @GameTest(template = TEMPLATE)
    public void blinkMovesForward(GameTestHelper helper) {
        MagicBoomGameTests.blinkMovesForward(helper);
    }

    @GameTest(template = TEMPLATE)
    public void blinkStopsBeforeAWall(GameTestHelper helper) {
        MagicBoomGameTests.blinkStopsBeforeAWall(helper);
    }

    @GameTest(template = TEMPLATE)
    public void blinkIntoAdjacentWallFails(GameTestHelper helper) {
        MagicBoomGameTests.blinkIntoAdjacentWallFails(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lightPlacesAndExpires(GameTestHelper helper) {
        MagicBoomGameTests.lightPlacesAndExpires(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lightMissFails(GameTestHelper helper) {
        MagicBoomGameTests.lightMissFails(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lightNeedsAir(GameTestHelper helper) {
        MagicBoomGameTests.lightNeedsAir(helper);
    }

    @GameTest(template = TEMPLATE)
    public void boltDamagesAMob(GameTestHelper helper) {
        MagicBoomGameTests.boltDamagesAMob(helper);
    }

    // PvP is a server-wide setting and tests in one batch run at the same time, so the PvP
    // tests get their own batches, which run one after another.
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off")
    public void boltIgnoresPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.boltIgnoresPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void boltExpiresAtRange(GameTestHelper helper) {
        MagicBoomGameTests.boltExpiresAtRange(helper);
    }

    @GameTest(template = TEMPLATE)
    public void learnAllThenCast(GameTestHelper helper) {
        MagicBoomGameTests.learnAllThenCast(helper);
    }

    @GameTest(template = TEMPLATE)
    public void manaSetChangesLiveValue(GameTestHelper helper) {
        MagicBoomGameTests.manaSetChangesLiveValue(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forgetBlocksCasting(GameTestHelper helper) {
        MagicBoomGameTests.forgetBlocksCasting(helper);
    }

    @GameTest(template = TEMPLATE)
    public void resetRestoresFullMana(GameTestHelper helper) {
        MagicBoomGameTests.resetRestoresFullMana(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_on")
    public void boltHurtsPlayersWithPvp(GameTestHelper helper) {
        MagicBoomGameTests.boltHurtsPlayersWithPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_ownerless")
    public void ownerlessBoltIgnoresPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.ownerlessBoltIgnoresPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void lightRespectsAdventureMode(GameTestHelper helper) {
        MagicBoomGameTests.lightRespectsAdventureMode(helper);
    }

    @GameTest(template = TEMPLATE)
    public void blinkDoesNotPassThroughAHole(GameTestHelper helper) {
        MagicBoomGameTests.blinkDoesNotPassThroughAHole(helper);
    }

    @GameTest(template = TEMPLATE)
    public void selectSetsTheComponent(GameTestHelper helper) {
        MagicBoomGameTests.selectSetsTheComponent(helper);
    }

    @GameTest(template = TEMPLATE)
    public void selectRefusesSpellNotInBook(GameTestHelper helper) {
        MagicBoomGameTests.selectRefusesSpellNotInBook(helper);
    }

    @GameTest(template = TEMPLATE)
    public void selectChecksTheCurrentHand(GameTestHelper helper) {
        MagicBoomGameTests.selectChecksTheCurrentHand(helper);
    }

    @GameTest(template = TEMPLATE)
    public void defaultSelectionIsFirstVisibleEntry(GameTestHelper helper) {
        MagicBoomGameTests.defaultSelectionIsFirstVisibleEntry(helper);
    }

    @GameTest(template = TEMPLATE)
    public void coalBoltDealsItsFullDamage(GameTestHelper helper) {
        MagicBoomGameTests.coalBoltDealsItsFullDamage(helper);
    }

    @GameTest(template = TEMPLATE)
    public void ironMendHealsUnlearned(GameTestHelper helper) {
        MagicBoomGameTests.ironMendHealsUnlearned(helper);
    }

    @GameTest(template = TEMPLATE)
    public void bookCooldownBlocksVerbal(GameTestHelper helper) {
        MagicBoomGameTests.bookCooldownBlocksVerbal(helper);
    }

    @GameTest(template = TEMPLATE)
    public void bookSetsItemCooldown(GameTestHelper helper) {
        MagicBoomGameTests.bookSetsItemCooldown(helper);
    }

    @GameTest(template = TEMPLATE)
    public void sneakUseDoesNotCast(GameTestHelper helper) {
        MagicBoomGameTests.sneakUseDoesNotCast(helper);
    }

    @GameTest(template = TEMPLATE)
    public void useCastsTheSelectedSpell(GameTestHelper helper) {
        MagicBoomGameTests.useCastsTheSelectedSpell(helper);
    }

    @GameTest(template = TEMPLATE)
    public void removedSelectionFallsBack(GameTestHelper helper) {
        MagicBoomGameTests.removedSelectionFallsBack(helper);
    }

    @GameTest(template = TEMPLATE)
    public void everyBookHasARecipe(GameTestHelper helper) {
        MagicBoomGameTests.everyBookHasARecipe(helper);
    }

    @GameTest(template = TEMPLATE)
    public void switchingSpellClearsTheBookCooldown(GameTestHelper helper) {
        MagicBoomGameTests.switchingSpellClearsTheBookCooldown(helper);
    }

    @GameTest(template = TEMPLATE)
    public void selectingACoolingSpellShowsItsCooldown(GameTestHelper helper) {
        MagicBoomGameTests.selectingACoolingSpellShowsItsCooldown(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forcePushHurtsAndPushesAhead(GameTestHelper helper) {
        MagicBoomGameTests.forcePushHurtsAndPushesAhead(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forcePushIgnoresWhatIsBehind(GameTestHelper helper) {
        MagicBoomGameTests.forcePushIgnoresWhatIsBehind(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forcePushWithNothingAheadCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.forcePushWithNothingAheadCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void fireBurstBurnsAndHurts(GameTestHelper helper) {
        MagicBoomGameTests.fireBurstBurnsAndHurts(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_cone")
    public void fireBurstSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.fireBurstSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shatterIgnoresHalfTheArmor(GameTestHelper helper) {
        MagicBoomGameTests.shatterIgnoresHalfTheArmor(helper);
    }

    @GameTest(template = TEMPLATE)
    public void thunderStrikesWithoutFire(GameTestHelper helper) {
        MagicBoomGameTests.thunderStrikesWithoutFire(helper);
    }

    @GameTest(template = TEMPLATE)
    public void thunderNeedsATarget(GameTestHelper helper) {
        MagicBoomGameTests.thunderNeedsATarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void bindRootsTheTarget(GameTestHelper helper) {
        MagicBoomGameTests.bindRootsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void levitateLiftsTheTarget(GameTestHelper helper) {
        MagicBoomGameTests.levitateLiftsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public void levitateLiftsTheCasterWithNothingAhead(GameTestHelper helper) {
        MagicBoomGameTests.levitateLiftsTheCasterWithNothingAhead(helper);
    }

    @GameTest(template = TEMPLATE)
    public void revealMakesNearbyMobsGlow(GameTestHelper helper) {
        MagicBoomGameTests.revealMakesNearbyMobsGlow(helper);
    }

    @GameTest(template = TEMPLATE)
    public void veilMakesTheCasterInvisible(GameTestHelper helper) {
        MagicBoomGameTests.veilMakesTheCasterInvisible(helper);
    }

    @GameTest(template = TEMPLATE)
    public void cleanseRemovesOnlyHarmfulEffects(GameTestHelper helper) {
        MagicBoomGameTests.cleanseRemovesOnlyHarmfulEffects(helper);
    }

    @GameTest(template = TEMPLATE)
    public void cleanseWithNothingToRemoveCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.cleanseWithNothingToRemoveCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void unlockOpensAnIronDoor(GameTestHelper helper) {
        MagicBoomGameTests.unlockOpensAnIronDoor(helper);
    }

    @GameTest(template = TEMPLATE)
    public void unlockClosesAnOpenDoor(GameTestHelper helper) {
        MagicBoomGameTests.unlockClosesAnOpenDoor(helper);
    }

    @GameTest(template = TEMPLATE)
    public void unlockRespectsAdventureMode(GameTestHelper helper) {
        MagicBoomGameTests.unlockRespectsAdventureMode(helper);
    }

    @GameTest(template = TEMPLATE)
    public void unlockIgnoresOtherBlocks(GameTestHelper helper) {
        MagicBoomGameTests.unlockIgnoresOtherBlocks(helper);
    }

    @GameTest(template = TEMPLATE)
    public void everyBookShowsItsFullContents(GameTestHelper helper) {
        MagicBoomGameTests.everyBookShowsItsFullContents(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_cone")
    public void forcePushSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.forcePushSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_cone")
    public void bindSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.bindSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_cone")
    public void levitateAtProtectedPlayerFails(GameTestHelper helper) {
        MagicBoomGameTests.levitateAtProtectedPlayerFails(helper);
    }

    @GameTest(template = TEMPLATE)
    public void thunderIsReducedByArmor(GameTestHelper helper) {
        MagicBoomGameTests.thunderIsReducedByArmor(helper);
    }

    @GameTest(template = TEMPLATE)
    public void boltIsReducedByArmor(GameTestHelper helper) {
        MagicBoomGameTests.boltIsReducedByArmor(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shatterBeatsThunderOnHeavyArmor(GameTestHelper helper) {
        MagicBoomGameTests.shatterBeatsThunderOnHeavyArmor(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "claims")
    public void unlockRespectsClaims(GameTestHelper helper) {
        MagicBoomGameTests.unlockRespectsClaims(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "claims")
    public void lightRespectsClaimedUse(GameTestHelper helper) {
        MagicBoomGameTests.lightRespectsClaimedUse(helper);
    }

    @GameTest(template = TEMPLATE)
    public void boltFireIgnites(GameTestHelper helper) {
        MagicBoomGameTests.boltFireIgnites(helper);
    }

    @GameTest(template = TEMPLATE)
    public void boltFrostSlows(GameTestHelper helper) {
        MagicBoomGameTests.boltFrostSlows(helper);
    }

    @GameTest(template = TEMPLATE)
    public void boltLightningDealsFive(GameTestHelper helper) {
        MagicBoomGameTests.boltLightningDealsFive(helper);
    }

    @GameTest(template = TEMPLATE)
    public void boltArcanePiercesQuarterArmor(GameTestHelper helper) {
        MagicBoomGameTests.boltArcanePiercesQuarterArmor(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_variant")
    public void boltVariantSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.boltVariantSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void variantsAreWandOnly(GameTestHelper helper) {
        MagicBoomGameTests.variantsAreWandOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public void disarmDropsAMobsSword(GameTestHelper helper) {
        MagicBoomGameTests.disarmDropsAMobsSword(helper);
    }

    @GameTest(template = TEMPLATE)
    public void disarmEmptyHandedCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.disarmEmptyHandedCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "disarm_pvp")
    public void disarmSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.disarmSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "disarm_pvp")
    public void disarmDropsAPlayersItemWithPvp(GameTestHelper helper) {
        MagicBoomGameTests.disarmDropsAPlayersItemWithPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void every112WandIsRegistered(GameTestHelper helper) {
        MagicBoomGameTests.every112WandIsRegistered(helper);
    }

    @GameTest(template = TEMPLATE)
    public void everyWandPartLoads(GameTestHelper helper) {
        MagicBoomGameTests.everyWandPartLoads(helper);
    }

    @GameTest(template = TEMPLATE)
    public void miniWandBoltDealsSixTenths(GameTestHelper helper) {
        MagicBoomGameTests.miniWandBoltDealsSixTenths(helper);
    }

    @GameTest(template = TEMPLATE)
    public void offhandIronBookAddsFivePercent(GameTestHelper helper) {
        MagicBoomGameTests.offhandIronBookAddsFivePercent(helper);
    }

    @GameTest(template = TEMPLATE)
    public void largeWandCooldownIsLonger(GameTestHelper helper) {
        MagicBoomGameTests.largeWandCooldownIsLonger(helper);
    }

    @GameTest(template = TEMPLATE)
    public void offhandBookIsPassiveWithAWand(GameTestHelper helper) {
        MagicBoomGameTests.offhandBookIsPassiveWithAWand(helper);
    }

    @GameTest(template = TEMPLATE)
    public void failedWandCastsWearTheWand(GameTestHelper helper) {
        MagicBoomGameTests.failedWandCastsWearTheWand(helper);
    }

    @GameTest(template = TEMPLATE)
    public void brokenWandCannotCast(GameTestHelper helper) {
        MagicBoomGameTests.brokenWandCannotCast(helper);
    }

    @GameTest(template = TEMPLATE)
    public void givenWandStartsFull(GameTestHelper helper) {
        MagicBoomGameTests.givenWandStartsFull(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wandVariantSharesBoltCooldown(GameTestHelper helper) {
        MagicBoomGameTests.wandVariantSharesBoltCooldown(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wandSelectSetsTheSlot(GameTestHelper helper) {
        MagicBoomGameTests.wandSelectSetsTheSlot(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wandSelectRefusesOutOfRange(GameTestHelper helper) {
        MagicBoomGameTests.wandSelectRefusesOutOfRange(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wandSelectChecksTheHand(GameTestHelper helper) {
        MagicBoomGameTests.wandSelectChecksTheHand(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wandSneakUseDoesNotCast(GameTestHelper helper) {
        MagicBoomGameTests.wandSneakUseDoesNotCast(helper);
    }

    @GameTest(template = TEMPLATE)
    public void craftingMakesTheMatchingWand(GameTestHelper helper) {
        MagicBoomGameTests.craftingMakesTheMatchingWand(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wrongInputGivesNothing(GameTestHelper helper) {
        MagicBoomGameTests.wrongInputGivesNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void craftingTableReturnsInputsOnClose(GameTestHelper helper) {
        MagicBoomGameTests.craftingTableReturnsInputsOnClose(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shiftClickCraftsOnce(GameTestHelper helper) {
        MagicBoomGameTests.shiftClickCraftsOnce(helper);
    }

    @GameTest(template = TEMPLATE)
    public void wandTablesHaveRecipes(GameTestHelper helper) {
        MagicBoomGameTests.wandTablesHaveRecipes(helper);
    }

    @GameTest(template = TEMPLATE)
    public void repairRestoresAndConsumesPlanks(GameTestHelper helper) {
        MagicBoomGameTests.repairRestoresAndConsumesPlanks(helper);
    }

    @GameTest(template = TEMPLATE)
    public void repairKeepsTheSelection(GameTestHelper helper) {
        MagicBoomGameTests.repairKeepsTheSelection(helper);
    }

    @GameTest(template = TEMPLATE)
    public void fullWandIsNotRepaired(GameTestHelper helper) {
        MagicBoomGameTests.fullWandIsNotRepaired(helper);
    }

    @GameTest(template = TEMPLATE)
    public void cooldownRefusalShowsTheWandOverlay(GameTestHelper helper) {
        MagicBoomGameTests.cooldownRefusalShowsTheWandOverlay(helper);
    }

    @GameTest(template = TEMPLATE)
    public void successfulCastGivesXp(GameTestHelper helper) {
        MagicBoomGameTests.successfulCastGivesXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void failedCastGivesNoXp(GameTestHelper helper) {
        MagicBoomGameTests.failedCastGivesNoXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void castXpStopsAtTheDailyCap(GameTestHelper helper) {
        MagicBoomGameTests.castXpStopsAtTheDailyCap(helper);
    }

    @GameTest(template = TEMPLATE)
    public void castXpCapResetsNextDay(GameTestHelper helper) {
        MagicBoomGameTests.castXpCapResetsNextDay(helper);
    }

    @GameTest(template = TEMPLATE)
    public void levelUpRaisesMaxMana(GameTestHelper helper) {
        MagicBoomGameTests.levelUpRaisesMaxMana(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void mistypeDamageFollowsLevel(GameTestHelper helper) {
        MagicBoomGameTests.mistypeDamageFollowsLevel(helper);
    }

    @GameTest(template = TEMPLATE)
    public void learnSourceWithXpGrantsTwenty(GameTestHelper helper) {
        MagicBoomGameTests.learnSourceWithXpGrantsTwenty(helper);
    }

    @GameTest(template = TEMPLATE)
    public void commandLearnGrantsNoXp(GameTestHelper helper) {
        MagicBoomGameTests.commandLearnGrantsNoXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void learnRefusesVariants(GameTestHelper helper) {
        MagicBoomGameTests.learnRefusesVariants(helper);
    }

    @GameTest(template = TEMPLATE)
    public void levelCommandSetsLevel(GameTestHelper helper) {
        MagicBoomGameTests.levelCommandSetsLevel(helper);
    }

    @GameTest(template = TEMPLATE)
    public void spellKillGivesFiveXp(GameTestHelper helper) {
        MagicBoomGameTests.spellKillGivesFiveXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void swordKillGivesNoXp(GameTestHelper helper) {
        MagicBoomGameTests.swordKillGivesNoXp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kill_pvp")
    public void spellKillOfAPlayerGivesNoXp(GameTestHelper helper) {
        MagicBoomGameTests.spellKillOfAPlayerGivesNoXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public void villagerFirstHitCostsOne(GameTestHelper helper) {
        MagicBoomGameTests.villagerFirstHitCostsOne(helper);
    }

    @GameTest(template = TEMPLATE)
    public void villagerHitTwiceThenKilledCostsTwo(GameTestHelper helper) {
        MagicBoomGameTests.villagerHitTwiceThenKilledCostsTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public void swordKillAfterSpellHitCostsOne(GameTestHelper helper) {
        MagicBoomGameTests.swordKillAfterSpellHitCostsOne(helper);
    }

    @GameTest(template = TEMPLATE)
    public void cowKillCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.cowKillCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forbiddenSpellAddsItsPoints(GameTestHelper helper) {
        MagicBoomGameTests.forbiddenSpellAddsItsPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public void dawnCheckRunsOncePerDay(GameTestHelper helper) {
        MagicBoomGameTests.dawnCheckRunsOncePerDay(helper);
    }

    @GameTest(template = TEMPLATE)
    public void dawnCheckSkipsZeroPoints(GameTestHelper helper) {
        MagicBoomGameTests.dawnCheckSkipsZeroPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public void forbiddenCommandSetsPoints(GameTestHelper helper) {
        MagicBoomGameTests.forbiddenCommandSetsPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public void invulnerableVillagerCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.invulnerableVillagerCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void dawnCheckSurvivesTimeGoingBack(GameTestHelper helper) {
        MagicBoomGameTests.dawnCheckSurvivesTimeGoingBack(helper);
    }

    @GameTest(template = TEMPLATE)
    public void vanillaWoodNoLongerMakesWands(GameTestHelper helper) {
        MagicBoomGameTests.vanillaWoodNoLongerMakesWands(helper);
    }

    @GameTest(template = TEMPLATE)
    public void repairTableRefusesVanillaPlanks(GameTestHelper helper) {
        MagicBoomGameTests.repairTableRefusesVanillaPlanks(helper);
    }
}
