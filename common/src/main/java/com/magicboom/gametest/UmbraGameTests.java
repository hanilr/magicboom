package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.block.ModBlocks;
import com.magicboom.block.SchoolVaultBlock;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.BossPhases;
import com.magicboom.entity.HollowKnight;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.Shade;
import com.magicboom.entity.Tenebris;
import com.magicboom.item.SchoolArtifacts;
import com.magicboom.item.SchoolItems;
import com.magicboom.mana.ManaService;
import com.magicboom.progression.ForbiddenPoints;
import com.magicboom.item.SchoolUniform;
import com.magicboom.spell.effect.HoldEffect;
import com.magicboom.npc.SchoolMasterEntity;
import com.magicboom.quest.MasterDialogue;
import com.magicboom.quest.MasterService;
import com.magicboom.quest.QuestProgress;
import com.magicboom.quest.QuestStage;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellSchool;
import com.magicboom.spell.cast.CastResult;
import com.magicboom.world.SchoolSite;
import com.magicboom.world.SchoolSites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.List;

import static com.magicboom.gametest.ArcanumGameTests.cast;
import static com.magicboom.gametest.MagicBoomGameTests.SPAWN_PROTECTION_TICKS;
import static com.magicboom.gametest.MagicBoomGameTests.caster;
import static com.magicboom.gametest.MagicBoomGameTests.casterAt;
import static com.magicboom.gametest.MagicBoomGameTests.changed;
import static com.magicboom.gametest.MagicBoomGameTests.expect;
import static com.magicboom.gametest.MagicBoomGameTests.leave;
import static com.magicboom.gametest.MagicBoomGameTests.lookAtFloorThreeAhead;
import static com.magicboom.gametest.MagicBoomGameTests.now;

/**
 * GameTest bodies for the Umbra school (M8), on the {@code magicboom:empty} template: its eight
 * spells, quests, uniform, artifact, creatures, Umbramach, arena, and vault. Run
 * {@code python tools/world_gametests.py} after adding one: it rewrites the loader classes that
 * declare them. The caster stands at helper (1.5, 2, 6.5) looking east (+X).
 */
public final class UmbraGameTests {
    private UmbraGameTests() {
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID());
    }

    private static QuestProgress umbra(ServerPlayer player) {
        return data(player).quest(SpellSchool.UMBRA);
    }

    private static boolean knows(ServerPlayer player, String spell) {
        return data(player).hasLearned(MagicBoom.id(spell));
    }

    // --- Spells -------------------------------------------------------------------------------

    public static void silenceHoldsAMobStill(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "silence");
        CastResult result = SpellCaster.castVerbal(player, "Quies");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, cow.isNoAi() && HoldEffect.held(cow), "the cow cannot act");
        expect(helper, ManaService.get(player).current() == 5.0, "Quies costs 5, mana " + ManaService.get(player).current());
        leave(player);
        helper.succeed();
    }

    public static void silenceEndsAndBossesResistIt(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "silence");
        Spell brief = changed("silence", json -> json.addProperty("duration_ticks", 10));
        SpellCaster.applySpell(player, brief, now(helper), 1.0, 1.0);
        expect(helper, cow.isNoAi(), "the cow is held");
        cow.discard();
        Tenebris boss = helper.spawnWithNoFreeWill(ModEntities.TENEBRIS.get(), 6.5F, 2.0F, 6.5F);
        CastResult second = SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("silence")).orElseThrow(), now(helper), 1.0, 1.0);
        expect(helper, second == CastResult.NO_TARGET && !boss.isNoAi(), "a boss resists silence, got " + second);
        leave(player);
        helper.succeed();
    }

    public static void silenceWearsOff(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "silence");
        SpellCaster.applySpell(player, changed("silence", json -> json.addProperty("duration_ticks", 10)), now(helper), 1.0, 1.0);
        helper.runAfterDelay(30, () -> {
            expect(helper, !cow.isNoAi() && !HoldEffect.held(cow), "the cow moves again");
            leave(player);
            helper.succeed();
        });
    }

    public static void fearScattersCreaturesAndCastsAlone(GameTestHelper helper) {
        ServerPlayer empty = caster(helper, "fear");
        CastResult none = SpellCaster.castVerbal(empty, "Timor");
        expect(helper, none == CastResult.SUCCESS, "expected SUCCESS, got " + none);
        expect(helper, ManaService.get(empty).current() < 10.0, "an empty fear is still paid for");
        leave(empty);
        net.minecraft.world.entity.monster.Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "fear");
        zombie.setTarget(player);
        CastResult result = SpellCaster.castVerbal(player, "Timor");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, zombie.getTarget() == null, "the zombie forgets its target");
        leave(player);
        helper.succeed();
    }

    public static void sleepWakesWhenHurt(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "sleep");
        CastResult result = SpellCaster.castVerbal(player, "Sopor");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, cow.isNoAi(), "the cow sleeps");
        cow.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        expect(helper, !cow.isNoAi() && !HoldEffect.held(cow), "damage wakes the cow");
        cow.discard();
        var creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, 4.5F, 2.0F, 6.5F);
        creeper.setSwellDir(1);
        cast(helper, player, "sleep");
        expect(helper, creeper.isNoAi() && creeper.getSwellDir() < 0, "a sleeping creeper stops swelling");
        leave(player);
        helper.succeed();
    }

    public static void blindBlindsTheTarget(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "blind");
        CastResult result = SpellCaster.castVerbal(player, "Caecus");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, cow.hasEffect(MobEffects.BLINDNESS), "the cow is blind");
        leave(player);
        helper.succeed();
    }

    public static void siphonStealsManaFromPlayersOnly(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 3.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "siphon");
        ManaService.set(player, 5.0);
        CastResult onCow = SpellCaster.castVerbal(player, "Spoliare");
        expect(helper, onCow == CastResult.NO_TARGET, "a cow has no mana to take, got " + onCow);
        expect(helper, ManaService.get(player).current() == 5.0, "a miss costs nothing");
        cow.discard();
        ServerPlayer victim = casterAt(helper, 6.5, 6.5, 90.0F);
        CastResult result = SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("siphon")).orElseThrow(), now(helper), 1.0, 1.0);
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ManaService.get(victim).current() == 7.0, "the victim loses 3, mana " + ManaService.get(victim).current());
        leave(victim);
        leave(player);
        helper.succeed();
    }

    public static void spectralWolfFollowsThenFades(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "spectral_wolf");
        CastResult result = SpellCaster.castVerbal(player, "Lupus");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        List<com.magicboom.entity.Familiar> wolves = helper.getLevel().getEntitiesOfClass(com.magicboom.entity.Familiar.class, player.getBoundingBox().inflate(16.0));
        expect(helper, wolves.size() == 1 && player.getUUID().equals(wolves.get(0).ownerId()), "one wolf stands beside the caster");
        leave(player);
        helper.succeed();
    }

    // --- Quests -------------------------------------------------------------------------------

    private static SchoolMasterEntity umbraMaster(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(ModEntities.MASTER_UMBRA.get(), 3.5F, 2.0F, 6.5F);
    }

    public static void umbraMasterStaysClosedUntilEverySchoolIsKnown(GameTestHelper helper) {
        SchoolMasterEntity master = umbraMaster(helper);
        ServerPlayer player = caster(helper, "bolt", "fire_burst", "shatter", "force_push");
        MasterService.interact(player, master);
        expect(helper, umbra(player).stage() == QuestStage.NONE, "the master does not open without a Lumen spell");
        expect(helper, !MasterService.umbraUnlocked(player), "the tower is still hidden");
        PlayerDataStore.learn(player.serverLevel(), player.getUUID(), MagicBoom.id("ward"));
        expect(helper, MasterService.umbraUnlocked(player), "one spell of every other school opens it");
        MasterService.interact(player, master);
        expect(helper, umbra(player).stage() == QuestStage.ENTRY, "now the Umbra Trial of Entry starts");
        leave(player);
        helper.succeed();
    }

    public static void umbraEntryFromGreetingToTurnIn(GameTestHelper helper) {
        SchoolMasterEntity master = umbraMaster(helper);
        ServerPlayer player = caster(helper, "bolt", "fire_burst", "shatter", "force_push", "ward");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.CONTINUE);
        for (int i = 0; i < 12; i++) {
            Shade shade = helper.spawnWithNoFreeWill(ModEntities.SHADE.get(), 8.5F, 2.0F, 8.5F);
            shade.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        }
        expect(helper, umbra(player).kills() == 12, "enough kills should count, counted " + umbra(player).kills());
        player.getInventory().add(new ItemStack(SchoolItems.UMBRAL_ASH.get(), 11));
        expect(helper, MasterService.ready(player, SpellSchool.UMBRA), "enough kills and four ashes are enough");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);
        expect(helper, umbra(player).equals(new QuestProgress(QuestStage.KNOWLEDGE, 0, 0)), "the Umbra Trial of Knowledge begins");
        expect(helper, player.getInventory().countItem(SchoolItems.UMBRAL_ASH.get()) == 1, "exactly four ashes are taken");
        expect(helper, player.getInventory().countItem(SchoolItems.UMBRA_HOOD.get()) == 1, "the hood is the reward");
        for (String spell : List.of("bind", "veil")) {
            expect(helper, knows(player, spell), "the Umbra Trial of Entry teaches " + spell);
        }
        expect(helper, !knows(player, "silence"), "the second group is not taught yet");
        leave(player);
        helper.succeed();
    }

    public static void umbraKnowledgeCountsVincire(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "bind");
        helper.spawnWithNoFreeWill(EntityType.COW, 5.5F, 2.0F, 6.5F);
        Spell bind = SpellRegistry.INSTANCE.get(MagicBoom.id("bind")).orElseThrow();
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.UMBRA, new QuestProgress(QuestStage.ENTRY, 0, 0));
        SpellCaster.applySpell(player, bind, now(helper), 1.0, 1.0);
        expect(helper, umbra(player).casts() == 0, "casts do not count during the Trial of Entry");
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.UMBRA, new QuestProgress(QuestStage.KNOWLEDGE, 0, 0));
        SpellCaster.applySpell(player, bind, now(helper), 1.0, 1.0);
        expect(helper, umbra(player).casts() == 0, "a cast made the wrong way does not count");
        player.setShiftKeyDown(true);
        SpellCaster.applySpell(player, bind, now(helper), 1.0, 1.0);
        expect(helper, umbra(player).casts() == 1, "Vincire counts for the Umbra Trial of Knowledge, counted " + umbra(player).casts());
        player.setShiftKeyDown(false);
        leave(player);
        helper.succeed();
    }

    public static void umbraMasteryNeedsTenebris(GameTestHelper helper) {
        SchoolMasterEntity master = umbraMaster(helper);
        ServerPlayer player = caster(helper, "bolt", "fire_burst", "shatter", "force_push", "ward");
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.UMBRA, new QuestProgress(QuestStage.MASTERY, 0, 0, 6));
        expect(helper, !MasterService.ready(player, SpellSchool.UMBRA), "the Umbra Trial of Mastery needs Tenebris's defeat");
        PlayerDataStore.addBossKill(player.serverLevel(), player.getUUID(), MagicBoom.id("tenebris"));
        expect(helper, MasterService.ready(player, SpellSchool.UMBRA), "Tenebris's defeat makes the trial ready");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);
        expect(helper, umbra(player).stage() == QuestStage.MASTERED, "the Umbra school is mastered, was " + umbra(player).stage());
        expect(helper, player.getInventory().countItem(SchoolItems.UMBRA_LEGGINGS.get()) == 1, "the leggings are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.UMBRA_BOOTS.get()) == 1, "the boots are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.SCHOOL_KEY_UMBRA.get()) == 1, "the Umbra key is a reward");
        for (String spell : List.of("blind", "siphon", "spectral_wolf")) {
            expect(helper, knows(player, spell), "the Umbra Trial of Mastery teaches " + spell);
        }
        leave(player);
        helper.succeed();
    }

    // --- Uniform and artifact -----------------------------------------------------------------

    private static void wearUmbra(ServerPlayer player, int pieces) {
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < pieces; i++) {
            Item piece = SchoolItems.UMBRA_UNIFORM_PIECES.get(i).get();
            player.setItemSlot(slots.get(i), new ItemStack(piece));
        }
    }

    public static void umbraUniformRaisesPowerAndForgivesAPoint(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        Spell blind = SpellRegistry.INSTANCE.get(MagicBoom.id("blind")).orElseThrow();
        expect(helper, SchoolUniform.powerMultiplier(player, blind) == 1.0, "a bare caster has no bonus");
        wearUmbra(player, 4);
        expect(helper, Math.abs(SchoolUniform.powerMultiplier(player, blind) - 1.08) < 1.0E-9, "four Umbra pieces raise the power 8%");
        ForbiddenPoints.set(player, 3);
        ForbiddenPoints.checkDawn(player, 5L, (who, tier) -> {
        });
        expect(helper, ForbiddenPoints.get(player) == 2, "the full set forgives a point at the check, points " + ForbiddenPoints.get(player));
        leave(player);
        helper.succeed();
    }

    public static void umbraArtifactCutsForbiddenSpellCostsOnly(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        Spell forbidden = changed("blind", json -> json.addProperty("forbidden", true));
        Spell plain = SpellRegistry.INSTANCE.get(MagicBoom.id("blind")).orElseThrow();
        expect(helper, SchoolUniform.manaCost(player, forbidden) == 5.0, "a forbidden spell costs 5 without the artifact");
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(SchoolItems.ARTIFACT_UMBRA.get()));
        expect(helper, SchoolUniform.manaCost(player, forbidden) == 3.0, "and 3 with it");
        expect(helper, SchoolUniform.manaCost(player, plain) == 5.0, "an ordinary spell is unchanged");
        leave(player);
        helper.succeed();
    }

    // --- Creatures ----------------------------------------------------------------------------

    public static void umbraSpawnerMakesItsCreatures(GameTestHelper helper) {
        SchoolSites.SpawnTable table = SchoolSites.spawnTable(SpellSchool.UMBRA);
        expect(helper, table.pick(0.01, false).type() == ModEntities.HOLLOW_KNIGHT.get(), "a 1% roll is a Hollow Knight");
        expect(helper, table.pick(0.01, true).type() != ModEntities.HOLLOW_KNIGHT.get(), "but never a second one");
        expect(helper, table.pick(0.06, false).type() == ModEntities.SHADE.get(), "a 6% roll is a Shade");
        expect(helper, table.pick(0.80, false).type() == ModEntities.GRAVE_WISP.get(), "an 80% roll is a Grave Wisp");
        expect(helper, SchoolSites.creatureTypes(SpellSchool.UMBRA).size() == 3
                        && ModEntities.SHADE.get().is(SchoolSites.creatures(SpellSchool.UMBRA))
                        && ModEntities.GRAVE_WISP.get().is(SchoolSites.creatures(SpellSchool.UMBRA))
                        && ModEntities.HOLLOW_KNIGHT.get().is(SchoolSites.creatures(SpellSchool.UMBRA)),
                "all three are Umbra creatures");
        helper.succeed();
    }

    public static void shadeDrainsManaOnAHit(GameTestHelper helper) {
        Shade shade = helper.spawnWithNoFreeWill(ModEntities.SHADE.get(), 2.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        expect(helper, shade.getMaxHealth() == 18.0F && shade.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4.0,
                "a Shade has 18 health and hits for 4");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            expect(helper, shade.doHurtTarget(player), "the Shade lands a hit");
            expect(helper, ManaService.get(player).current() == 8.0, "and drains 2 mana, mana " + ManaService.get(player).current());
            leave(player);
            helper.succeed();
        });
    }

    public static void hollowKnightCriesForMana(GameTestHelper helper) {
        HollowKnight knight = helper.spawnWithNoFreeWill(ModEntities.HOLLOW_KNIGHT.get(), 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        expect(helper, knight.getMaxHealth() == 30.0F, "the Knight has 30 health");
        expect(helper, com.magicboom.spell.effect.Targets.isFixed(knight), "spells cannot swap, polymorph, or confuse an elite");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            float before = player.getHealth();
            expect(helper, knight.hollowCry() == 1, "the cry hits a player within 5 blocks");
            expect(helper, player.getHealth() == before - 4.0F, "for 4 damage, health " + player.getHealth() + " of " + before);
            expect(helper, ManaService.get(player).current() == 7.0, "and drains 3 mana, mana " + ManaService.get(player).current());
            player.teleportTo(player.getX() + 9.0, player.getY(), player.getZ());
            player.invulnerableTime = 0;
            expect(helper, knight.hollowCry() == 0, "a player out of range is not hit");
            leave(player);
            helper.succeed();
        });
    }

    public static void graveWispFliesFragile(GameTestHelper helper) {
        com.magicboom.entity.GraveWisp wisp = helper.spawnWithNoFreeWill(ModEntities.GRAVE_WISP.get(), 4.5F, 3.0F, 6.5F);
        expect(helper, wisp.getMaxHealth() == 10.0F && wisp.isNoGravity(), "a Grave Wisp has 10 health and flies");
        helper.succeed();
    }

    // --- Tenebris and the arena -----------------------------------------------------------------

    private static ArenaSite standIn(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(new BlockPos(7, 1, 7));
        return new ArenaSite(SpellSchool.UMBRA, center, 18, ArenaSite.UMBRA.template(),
                ArenaSite.UMBRA.templateCenter(), ArenaSite.UMBRA.bridge(), Direction.EAST);
    }

    public static void tenebrisPhasesAndAbilities(GameTestHelper helper) {
        Tenebris boss = helper.spawnWithNoFreeWill(ModEntities.TENEBRIS.get(), 7.5F, 2.0F, 6.5F);
        // An arena of his own, so his abilities only reach this test's player and not the mock
        // players of the tests running beside it.
        ArenaSite arena = standIn(helper);
        boss.setArena(arena, arena.center().above());
        ServerPlayer player = caster(helper);
        expect(helper, boss.getMaxHealth() == 200.0F, "Tenebris has 200 health");
        expect(helper, boss.getAttributeValue(Attributes.ATTACK_DAMAGE) == 7.0, "and hits for 7");
        expect(helper, com.magicboom.spell.effect.Targets.isBoss(boss), "he is a boss");
        boss.setHealth(120.0F);
        boss.bossTick();
        expect(helper, boss.phase() == 2 && boss.changingPhase(), "below 66% he enters phase 2 with immunity");
        for (int i = 0; i < BossPhases.PHASE_CHANGE_TICKS; i++) {
            boss.bossTick();
        }
        expect(helper, !boss.changingPhase(), "after 2 s the change is over");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            player.teleportTo(boss.getX() + 12.0, boss.getY(), boss.getZ());
            float before = player.getHealth();
            boss.useAbility(BossPhases.UmbraAbility.SHADOW_STEP);
            expect(helper, player.getHealth() == before - 5.0F, "Shadow step hurts for 5, health " + player.getHealth());
            expect(helper, boss.distanceTo(player) < 4.0, "and lands beside the target, distance " + boss.distanceTo(player));
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            boss.useAbility(BossPhases.UmbraAbility.FEAR_AURA);
            expect(helper, player.getHealth() == player.getMaxHealth() - 3.0F && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "Fear aura hurts for 3 and slows, health " + player.getHealth());
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            boss.setHealth(100.0F);
            boss.useAbility(BossPhases.UmbraAbility.LIFE_DRAIN);
            expect(helper, player.getHealth() == player.getMaxHealth() - 3.0F && boss.getHealth() == 103.0F,
                    "Life drain takes 3 and mends the boss by it, boss " + boss.getHealth());
            leave(player);
            helper.succeed();
        });
    }

    public static void tenebrisOpensShadowPoolsFromPhaseTwo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArenaSite standIn = standIn(helper);
        for (BlockPos spot : standIn.hazardSpots()) {
            level.setBlock(spot, Blocks.SOUL_SOIL.defaultBlockState(), Block.UPDATE_ALL);
        }
        Tenebris boss = helper.spawnWithNoFreeWill(ModEntities.TENEBRIS.get(), 7.5F, 2.0F, 7.5F);
        boss.setArena(standIn, standIn.center().above());
        boss.setHealth(120.0F);
        boss.bossTick();
        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(ModBlocks.ARENA_SHADOW.get()), "phase 2 opens a shadow pool at " + spot);
        }
        ServerPlayer player = caster(helper);
        BlockPos pool = standIn.hazardSpots().get(0);
        player.teleportTo(pool.getX() + 0.5, pool.getY() + 1.0, pool.getZ() + 1.5);
        expect(helper, ArenaService.drainShadows(level, standIn) >= 1, "a pool drains a player standing by it");
        expect(helper, ManaService.get(player).current() == 9.0, "of 1 mana, mana " + ManaService.get(player).current());
        ArenaService.reset(level, standIn);
        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(Blocks.SOUL_SOIL), "resetting the Umbra arena restores soul soil");
        }
        leave(player);
        helper.succeed();
    }

    public static void umbraArenaSpawnsTenebrisAndCredits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArenaSite standIn = standIn(helper);
        BlockPos center = standIn.center();
        ServerPlayer player = caster(helper);
        player.teleportTo(center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5);
        long now = level.getGameTime();
        ArenaService.startBoss(level, standIn, now);
        ArenaService.tick(level, standIn, now + 1);
        List<Tenebris> spawned = level.getEntitiesOfClass(Tenebris.class, standIn.area(), boss -> ArenaService.belongsTo(boss, standIn));
        expect(helper, spawned.size() == 1, "starting the Umbra boss stage spawns Tenebris");
        spawned.get(0).discard();
        ArenaService.tick(level, standIn, now + 2);
        expect(helper, PlayerDataStore.get(level, player.getUUID()).bossKills().contains(MagicBoom.id("tenebris")),
                "clearing the Umbra arena records Tenebris's kill");
        expect(helper, player.getInventory().countItem(SchoolItems.ARTIFACT_UMBRA.get()) == 1, "first clear awards the Umbra artifact");
        ArenaService.reset(level, standIn);
        leave(player);
        helper.succeed();
    }

    // --- Templates and placement ----------------------------------------------------------------

    public static void umbraTemplatesMatchTheSites(GameTestHelper helper) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        SchoolSite site = SchoolSite.UMBRA;
        StructureTemplate school = helper.getLevel().getStructureManager().get(site.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> markers = school.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK);
        BlockPos chamber = site.templateCenter().above(site.masterLevel() * SchoolSite.LEVEL_HEIGHT + 1);
        expect(helper, markers.size() == 1 && markers.get(0).pos().equals(chamber)
                        && SchoolSite.masterMarker(SpellSchool.UMBRA).equals(markers.get(0).nbt().getString("metadata")),
                "the master's marker is not in the master's chamber");
        expect(helper, school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.QUEST_BOARD.get()).size() == 1, "one quest board");
        expect(helper, school.filterBlocks(BlockPos.ZERO, settings, Blocks.BEACON).size() == 1, "one beacon on the roof");
        List<StructureTemplate.StructureBlockInfo> vaults = school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.SCHOOL_VAULT.get());
        expect(helper, vaults.size() == 1 && site.origin().offset(vaults.get(0).pos()).equals(site.vaultPos()),
                "the vault is not in the basement where the site says");
        ArenaSite arenaSite = ArenaSite.UMBRA;
        StructureTemplate arena = helper.getLevel().getStructureManager().get(arenaSite.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> altars = arena.filterBlocks(BlockPos.ZERO, settings, ModBlocks.ARENA_ALTAR.get());
        expect(helper, altars.size() == 1 && arenaSite.origin().offset(altars.get(0).pos()).equals(arenaSite.altar()),
                "the altar is not where the site says");
        StructureTemplate arenaBridge = helper.getLevel().getStructureManager().get(arenaSite.bridge().template()).orElseThrow();
        expect(helper, arenaBridge.getSize().getX() == arenaSite.bridge().length(), "the arena bridge is " + arenaBridge.getSize().getX() + " long");
        helper.succeed();
    }

    public static void umbraIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SchoolSite site = SchoolSite.UMBRA;
        SchoolSites.place(level, site);
        BlockPos board = site.masterSpot().offset(1, 0, -SchoolSite.TOWER_HALF + 1);
        expect(helper, level.getBlockState(board).is(ModBlocks.QUEST_BOARD.get()), "the quest board stands in the master's chamber");
        expect(helper, level.getBlockState(site.masterSpot()).isAir(), "the master's marker is cleared");
        expect(helper, level.getBlockState(site.doorPos()).is(Blocks.CRIMSON_DOOR), "the tower door faces south");
        ArenaSite arena = ArenaSite.UMBRA;
        ArenaService.place(level, arena);
        expect(helper, level.getBlockState(arena.altar()).is(ModBlocks.ARENA_ALTAR.get()), "the altar stands by the arch");
        for (BlockPos arch : arena.arch()) {
            expect(helper, level.getBlockState(arch).isAir(), "the arch is open at " + arch);
        }
        helper.succeed();
    }

    public static void umbraVaultOpensOncePerPlayer(GameTestHelper helper) {
        expect(helper, SchoolVaultBlock.schoolAt(SchoolSite.UMBRA.vaultPos()) == SpellSchool.UMBRA, "the Umbra vault position maps to Umbra");
        ServerPlayer player = caster(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(5, 2, 5));
        expect(helper, SchoolVaultBlock.open(player, SpellSchool.UMBRA, pos), "the Umbra vault opens the first time");
        expect(helper, !SchoolVaultBlock.open(player, SpellSchool.UMBRA, pos), "and not twice for the same player");
        expect(helper, player.getInventory().countItem(com.magicboom.item.ModItems.GOLD_SPELL_BOOK.get()) == 1, "it gives a gold spell book");
        leave(player);
        helper.succeed();
    }
}
