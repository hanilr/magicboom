package com.magicboom.neoforge.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.gametest.ClaimDenial;
import com.magicboom.gametest.MagicBoomGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Declares the shared GameTests for NeoForge. NeoForge builds the structure id from the holder
 * namespace and the template name; the class-name prefix is turned off so it resolves to
 * {@code magicboom:empty}, the same template Fabric uses.
 */
@GameTestHolder(MagicBoom.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MagicBoomNeoForgeGameTests {
    private static final String TEMPLATE = "empty";

    // A stand-in claim mod for the claim tests, listening to the same events real ones do.
    static {
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.RightClickBlock event) -> {
            if (ClaimDenial.use) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((BlockEvent.EntityPlaceEvent event) -> {
            if (ClaimDenial.place) {
                event.setCanceled(true);
            }
        });
    }

    @GameTest(template = TEMPLATE)
    public static void mendHealsALearnedCaster(GameTestHelper helper) {
        MagicBoomGameTests.mendHealsALearnedCaster(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void minorPotionRestoresHalfUpToTheMaximum(GameTestHelper helper) {
        MagicBoomGameTests.minorPotionRestoresHalfUpToTheMaximum(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void growthPotionStopsAtFive(GameTestHelper helper) {
        MagicBoomGameTests.growthPotionStopsAtFive(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void potionRecipeWantsWaterOnly(GameTestHelper helper) {
        MagicBoomGameTests.potionRecipeWantsWaterOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void mendAtFullHealthIsFree(GameTestHelper helper) {
        MagicBoomGameTests.mendAtFullHealthIsFree(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void blinkWhileRidingIsRefused(GameTestHelper helper) {
        MagicBoomGameTests.blinkWhileRidingIsRefused(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void sightSkipsTheMountAndProtectedPlayers(GameTestHelper helper) {
        MagicBoomGameTests.sightSkipsTheMountAndProtectedPlayers(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void blockedBoltLeavesNoFire(GameTestHelper helper) {
        MagicBoomGameTests.blockedBoltLeavesNoFire(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void upgradingABookKeepsTheSelection(GameTestHelper helper) {
        MagicBoomGameTests.upgradingABookKeepsTheSelection(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void mistypeHurtsAndCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.mistypeHurtsAndCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void notLearnedCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.notLearnedCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void cooldownBlocksSecondCast(GameTestHelper helper) {
        MagicBoomGameTests.cooldownBlocksSecondCast(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void wardAbsorbsThenExpires(GameTestHelper helper) {
        MagicBoomGameTests.wardAbsorbsThenExpires(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wardRecastDoesNotStack(GameTestHelper helper) {
        MagicBoomGameTests.wardRecastDoesNotStack(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void blinkMovesForward(GameTestHelper helper) {
        MagicBoomGameTests.blinkMovesForward(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void blinkStopsBeforeAWall(GameTestHelper helper) {
        MagicBoomGameTests.blinkStopsBeforeAWall(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void blinkIntoAdjacentWallFails(GameTestHelper helper) {
        MagicBoomGameTests.blinkIntoAdjacentWallFails(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lightPlacesAndExpires(GameTestHelper helper) {
        MagicBoomGameTests.lightPlacesAndExpires(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lightMissFails(GameTestHelper helper) {
        MagicBoomGameTests.lightMissFails(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lightNeedsAir(GameTestHelper helper) {
        MagicBoomGameTests.lightNeedsAir(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void boltDamagesAMob(GameTestHelper helper) {
        MagicBoomGameTests.boltDamagesAMob(helper);
    }

    // PvP is a server-wide setting and tests in one batch run at the same time, so the PvP
    // tests get their own batches, which run one after another.
    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off")
    public static void boltIgnoresPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.boltIgnoresPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void boltExpiresAtRange(GameTestHelper helper) {
        MagicBoomGameTests.boltExpiresAtRange(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void learnAllThenCast(GameTestHelper helper) {
        MagicBoomGameTests.learnAllThenCast(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void manaSetChangesLiveValue(GameTestHelper helper) {
        MagicBoomGameTests.manaSetChangesLiveValue(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forgetBlocksCasting(GameTestHelper helper) {
        MagicBoomGameTests.forgetBlocksCasting(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void resetRestoresFullMana(GameTestHelper helper) {
        MagicBoomGameTests.resetRestoresFullMana(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_on")
    public static void boltHurtsPlayersWithPvp(GameTestHelper helper) {
        MagicBoomGameTests.boltHurtsPlayersWithPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_ownerless")
    public static void ownerlessBoltIgnoresPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.ownerlessBoltIgnoresPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void lightRespectsAdventureMode(GameTestHelper helper) {
        MagicBoomGameTests.lightRespectsAdventureMode(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void blinkDoesNotPassThroughAHole(GameTestHelper helper) {
        MagicBoomGameTests.blinkDoesNotPassThroughAHole(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void selectSetsTheComponent(GameTestHelper helper) {
        MagicBoomGameTests.selectSetsTheComponent(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void selectRefusesSpellNotInBook(GameTestHelper helper) {
        MagicBoomGameTests.selectRefusesSpellNotInBook(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void selectChecksTheCurrentHand(GameTestHelper helper) {
        MagicBoomGameTests.selectChecksTheCurrentHand(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void defaultSelectionIsFirstVisibleEntry(GameTestHelper helper) {
        MagicBoomGameTests.defaultSelectionIsFirstVisibleEntry(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void coalBoltDealsItsFullDamage(GameTestHelper helper) {
        MagicBoomGameTests.coalBoltDealsItsFullDamage(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void ironMendHealsUnlearned(GameTestHelper helper) {
        MagicBoomGameTests.ironMendHealsUnlearned(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void bookCooldownBlocksVerbal(GameTestHelper helper) {
        MagicBoomGameTests.bookCooldownBlocksVerbal(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void bookSetsItemCooldown(GameTestHelper helper) {
        MagicBoomGameTests.bookSetsItemCooldown(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void sneakUseDoesNotCast(GameTestHelper helper) {
        MagicBoomGameTests.sneakUseDoesNotCast(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void useCastsTheSelectedSpell(GameTestHelper helper) {
        MagicBoomGameTests.useCastsTheSelectedSpell(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void removedSelectionFallsBack(GameTestHelper helper) {
        MagicBoomGameTests.removedSelectionFallsBack(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void everyBookHasARecipe(GameTestHelper helper) {
        MagicBoomGameTests.everyBookHasARecipe(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void switchingSpellClearsTheBookCooldown(GameTestHelper helper) {
        MagicBoomGameTests.switchingSpellClearsTheBookCooldown(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void selectingACoolingSpellShowsItsCooldown(GameTestHelper helper) {
        MagicBoomGameTests.selectingACoolingSpellShowsItsCooldown(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forcePushHurtsAndPushesAhead(GameTestHelper helper) {
        MagicBoomGameTests.forcePushHurtsAndPushesAhead(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forcePushIgnoresWhatIsBehind(GameTestHelper helper) {
        MagicBoomGameTests.forcePushIgnoresWhatIsBehind(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forcePushWithNothingAheadCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.forcePushWithNothingAheadCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void fireBurstBurnsAndHurts(GameTestHelper helper) {
        MagicBoomGameTests.fireBurstBurnsAndHurts(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_cone")
    public static void fireBurstSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.fireBurstSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shatterIgnoresHalfTheArmor(GameTestHelper helper) {
        MagicBoomGameTests.shatterIgnoresHalfTheArmor(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void thunderStrikesWithoutFire(GameTestHelper helper) {
        MagicBoomGameTests.thunderStrikesWithoutFire(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void thunderNeedsATarget(GameTestHelper helper) {
        MagicBoomGameTests.thunderNeedsATarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void bindRootsTheTarget(GameTestHelper helper) {
        MagicBoomGameTests.bindRootsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void levitateLiftsTheTarget(GameTestHelper helper) {
        MagicBoomGameTests.levitateLiftsTheTarget(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void levitateLiftsTheCasterWithNothingAhead(GameTestHelper helper) {
        MagicBoomGameTests.levitateLiftsTheCasterWithNothingAhead(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void revealMakesNearbyMobsGlow(GameTestHelper helper) {
        MagicBoomGameTests.revealMakesNearbyMobsGlow(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void veilMakesTheCasterInvisible(GameTestHelper helper) {
        MagicBoomGameTests.veilMakesTheCasterInvisible(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void cleanseRemovesOnlyHarmfulEffects(GameTestHelper helper) {
        MagicBoomGameTests.cleanseRemovesOnlyHarmfulEffects(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void cleanseWithNothingToRemoveCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.cleanseWithNothingToRemoveCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void unlockOpensAnIronDoor(GameTestHelper helper) {
        MagicBoomGameTests.unlockOpensAnIronDoor(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void unlockClosesAnOpenDoor(GameTestHelper helper) {
        MagicBoomGameTests.unlockClosesAnOpenDoor(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void unlockRespectsAdventureMode(GameTestHelper helper) {
        MagicBoomGameTests.unlockRespectsAdventureMode(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void unlockIgnoresOtherBlocks(GameTestHelper helper) {
        MagicBoomGameTests.unlockIgnoresOtherBlocks(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void everyBookShowsItsFullContents(GameTestHelper helper) {
        MagicBoomGameTests.everyBookShowsItsFullContents(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_cone")
    public static void forcePushSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.forcePushSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_cone")
    public static void bindSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.bindSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_cone")
    public static void levitateAtProtectedPlayerFails(GameTestHelper helper) {
        MagicBoomGameTests.levitateAtProtectedPlayerFails(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void thunderIsReducedByArmor(GameTestHelper helper) {
        MagicBoomGameTests.thunderIsReducedByArmor(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void boltIsReducedByArmor(GameTestHelper helper) {
        MagicBoomGameTests.boltIsReducedByArmor(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shatterBeatsThunderOnHeavyArmor(GameTestHelper helper) {
        MagicBoomGameTests.shatterBeatsThunderOnHeavyArmor(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "claims")
    public static void unlockRespectsClaims(GameTestHelper helper) {
        MagicBoomGameTests.unlockRespectsClaims(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "claims")
    public static void lightRespectsClaimedUse(GameTestHelper helper) {
        MagicBoomGameTests.lightRespectsClaimedUse(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "claims")
    public static void lightRespectsClaimedPlace(GameTestHelper helper) {
        MagicBoomGameTests.lightRespectsClaimedPlace(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void boltFireIgnites(GameTestHelper helper) {
        MagicBoomGameTests.boltFireIgnites(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void boltFrostSlows(GameTestHelper helper) {
        MagicBoomGameTests.boltFrostSlows(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void boltLightningDealsFive(GameTestHelper helper) {
        MagicBoomGameTests.boltLightningDealsFive(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void boltArcanePiercesQuarterArmor(GameTestHelper helper) {
        MagicBoomGameTests.boltArcanePiercesQuarterArmor(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "pvp_off_variant")
    public static void boltVariantSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.boltVariantSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void variantsAreWandOnly(GameTestHelper helper) {
        MagicBoomGameTests.variantsAreWandOnly(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void disarmDropsAMobsSword(GameTestHelper helper) {
        MagicBoomGameTests.disarmDropsAMobsSword(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void disarmEmptyHandedCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.disarmEmptyHandedCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "disarm_pvp")
    public static void disarmSparesPlayersWithoutPvp(GameTestHelper helper) {
        MagicBoomGameTests.disarmSparesPlayersWithoutPvp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "disarm_pvp")
    public static void disarmDropsAPlayersItemWithPvp(GameTestHelper helper) {
        MagicBoomGameTests.disarmDropsAPlayersItemWithPvp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void every112WandIsRegistered(GameTestHelper helper) {
        MagicBoomGameTests.every112WandIsRegistered(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void everyWandPartLoads(GameTestHelper helper) {
        MagicBoomGameTests.everyWandPartLoads(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void miniWandBoltDealsSixTenths(GameTestHelper helper) {
        MagicBoomGameTests.miniWandBoltDealsSixTenths(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void offhandIronBookAddsFivePercent(GameTestHelper helper) {
        MagicBoomGameTests.offhandIronBookAddsFivePercent(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void largeWandCooldownIsLonger(GameTestHelper helper) {
        MagicBoomGameTests.largeWandCooldownIsLonger(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void offhandBookIsPassiveWithAWand(GameTestHelper helper) {
        MagicBoomGameTests.offhandBookIsPassiveWithAWand(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void failedWandCastsWearTheWand(GameTestHelper helper) {
        MagicBoomGameTests.failedWandCastsWearTheWand(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void brokenWandCannotCast(GameTestHelper helper) {
        MagicBoomGameTests.brokenWandCannotCast(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void givenWandStartsFull(GameTestHelper helper) {
        MagicBoomGameTests.givenWandStartsFull(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wandVariantSharesBoltCooldown(GameTestHelper helper) {
        MagicBoomGameTests.wandVariantSharesBoltCooldown(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wandSelectSetsTheSlot(GameTestHelper helper) {
        MagicBoomGameTests.wandSelectSetsTheSlot(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wandSelectRefusesOutOfRange(GameTestHelper helper) {
        MagicBoomGameTests.wandSelectRefusesOutOfRange(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wandSelectChecksTheHand(GameTestHelper helper) {
        MagicBoomGameTests.wandSelectChecksTheHand(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wandSneakUseDoesNotCast(GameTestHelper helper) {
        MagicBoomGameTests.wandSneakUseDoesNotCast(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void craftingMakesTheMatchingWand(GameTestHelper helper) {
        MagicBoomGameTests.craftingMakesTheMatchingWand(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wrongInputGivesNothing(GameTestHelper helper) {
        MagicBoomGameTests.wrongInputGivesNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void craftingTableReturnsInputsOnClose(GameTestHelper helper) {
        MagicBoomGameTests.craftingTableReturnsInputsOnClose(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void shiftClickCraftsOnce(GameTestHelper helper) {
        MagicBoomGameTests.shiftClickCraftsOnce(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void wandTablesHaveRecipes(GameTestHelper helper) {
        MagicBoomGameTests.wandTablesHaveRecipes(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void repairRestoresAndConsumesPlanks(GameTestHelper helper) {
        MagicBoomGameTests.repairRestoresAndConsumesPlanks(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void repairKeepsTheSelection(GameTestHelper helper) {
        MagicBoomGameTests.repairKeepsTheSelection(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void fullWandIsNotRepaired(GameTestHelper helper) {
        MagicBoomGameTests.fullWandIsNotRepaired(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void cooldownRefusalShowsTheWandOverlay(GameTestHelper helper) {
        MagicBoomGameTests.cooldownRefusalShowsTheWandOverlay(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void successfulCastGivesXp(GameTestHelper helper) {
        MagicBoomGameTests.successfulCastGivesXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void failedCastGivesNoXp(GameTestHelper helper) {
        MagicBoomGameTests.failedCastGivesNoXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void castXpStopsAtTheDailyCap(GameTestHelper helper) {
        MagicBoomGameTests.castXpStopsAtTheDailyCap(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void castXpCapResetsNextDay(GameTestHelper helper) {
        MagicBoomGameTests.castXpCapResetsNextDay(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void levelUpRaisesMaxMana(GameTestHelper helper) {
        MagicBoomGameTests.levelUpRaisesMaxMana(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void mistypeDamageFollowsLevel(GameTestHelper helper) {
        MagicBoomGameTests.mistypeDamageFollowsLevel(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void learnSourceWithXpGrantsTwenty(GameTestHelper helper) {
        MagicBoomGameTests.learnSourceWithXpGrantsTwenty(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void commandLearnGrantsNoXp(GameTestHelper helper) {
        MagicBoomGameTests.commandLearnGrantsNoXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void learnRefusesVariants(GameTestHelper helper) {
        MagicBoomGameTests.learnRefusesVariants(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void levelCommandSetsLevel(GameTestHelper helper) {
        MagicBoomGameTests.levelCommandSetsLevel(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void spellKillGivesFiveXp(GameTestHelper helper) {
        MagicBoomGameTests.spellKillGivesFiveXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void swordKillGivesNoXp(GameTestHelper helper) {
        MagicBoomGameTests.swordKillGivesNoXp(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200, batch = "kill_pvp")
    public static void spellKillOfAPlayerGivesNoXp(GameTestHelper helper) {
        MagicBoomGameTests.spellKillOfAPlayerGivesNoXp(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void villagerFirstHitCostsOne(GameTestHelper helper) {
        MagicBoomGameTests.villagerFirstHitCostsOne(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void villagerHitTwiceThenKilledCostsTwo(GameTestHelper helper) {
        MagicBoomGameTests.villagerHitTwiceThenKilledCostsTwo(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void swordKillAfterSpellHitCostsOne(GameTestHelper helper) {
        MagicBoomGameTests.swordKillAfterSpellHitCostsOne(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void cowKillCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.cowKillCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forbiddenSpellAddsItsPoints(GameTestHelper helper) {
        MagicBoomGameTests.forbiddenSpellAddsItsPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void dawnCheckRunsOncePerDay(GameTestHelper helper) {
        MagicBoomGameTests.dawnCheckRunsOncePerDay(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void dawnCheckSkipsZeroPoints(GameTestHelper helper) {
        MagicBoomGameTests.dawnCheckSkipsZeroPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void forbiddenCommandSetsPoints(GameTestHelper helper) {
        MagicBoomGameTests.forbiddenCommandSetsPoints(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void invulnerableVillagerCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.invulnerableVillagerCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void dawnCheckSurvivesTimeGoingBack(GameTestHelper helper) {
        MagicBoomGameTests.dawnCheckSurvivesTimeGoingBack(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void vanillaWoodNoLongerMakesWands(GameTestHelper helper) {
        MagicBoomGameTests.vanillaWoodNoLongerMakesWands(helper);
    }

    @GameTest(template = TEMPLATE)
    public static void repairTableRefusesVanillaPlanks(GameTestHelper helper) {
        MagicBoomGameTests.repairTableRefusesVanillaPlanks(helper);
    }
}
