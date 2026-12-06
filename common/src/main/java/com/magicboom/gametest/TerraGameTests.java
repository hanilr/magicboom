package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.block.ModBlocks;
import com.magicboom.block.SchoolVaultBlock;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.BossPhases;
import com.magicboom.entity.Familiar;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.RootCrawler;
import com.magicboom.entity.StoneSentinel;
import com.magicboom.entity.Terramach;
import com.magicboom.item.SchoolArtifacts;
import com.magicboom.item.SchoolItems;
import com.magicboom.mana.ManaService;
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

import static com.magicboom.gametest.MagicBoomGameTests.SPAWN_PROTECTION_TICKS;
import static com.magicboom.gametest.MagicBoomGameTests.caster;
import static com.magicboom.gametest.MagicBoomGameTests.changed;
import static com.magicboom.gametest.MagicBoomGameTests.expect;
import static com.magicboom.gametest.MagicBoomGameTests.leave;
import static com.magicboom.gametest.MagicBoomGameTests.lookAtFloorThreeAhead;
import static com.magicboom.gametest.MagicBoomGameTests.now;

/**
 * GameTest bodies for the Terra school (M8), on the {@code magicboom:empty} template: its eight
 * spells, quests, uniform, artifact, creatures, Terramach, arena, and vault. Run
 * {@code python tools/world_gametests.py} after adding one: it rewrites the loader classes that
 * declare them. The caster stands at helper (1.5, 2, 6.5) looking east (+X).
 */
public final class TerraGameTests {
    private TerraGameTests() {
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID());
    }

    private static QuestProgress terra(ServerPlayer player) {
        return data(player).quest(SpellSchool.TERRA);
    }

    private static boolean knows(ServerPlayer player, String spell) {
        return data(player).hasLearned(MagicBoom.id(spell));
    }

    // --- Spells -------------------------------------------------------------------------------

    public static void venomPoisonsTheTarget(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "venom");
        CastResult result = SpellCaster.castVerbal(player, "Pus");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ManaService.get(player).current() == 5.0, "Pus costs 5, mana " + ManaService.get(player).current());
        helper.runAfterDelay(10, () -> {
            expect(helper, cow.hasEffect(MobEffects.POISON), "the bolt poisons what it hits");
            leave(player);
            helper.succeed();
        });
    }

    public static void quakeShakesTheGround(GameTestHelper helper) {
        Cow east = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "quake");
        float health = player.getHealth();
        double eastX = east.getX();
        CastResult result = SpellCaster.castVerbal(player, "Tremo");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, east.getHealth() == 4.0F, "the cow should lose 6, health " + east.getHealth());
        expect(helper, player.getHealth() == health, "the caster must never be hit");
        expect(helper, ManaService.get(player).current() == 3.0, "Tremo costs 7, mana " + ManaService.get(player).current());
        helper.runAfterDelay(10, () -> {
            expect(helper, east.getX() > eastX + 0.2, "the cow should be pushed away, x " + east.getX());
            leave(player);
            helper.succeed();
        });
    }

    public static void quakeWithNobodyInRangeCostsNothing(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "quake");
        CastResult result = SpellCaster.castVerbal(player, "Tremo");
        expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "an empty quake costs nothing");
        leave(player);
        helper.succeed();
    }

    public static void barrierRaisesAWallThatFades(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "barrier");
        lookAtFloorThreeAhead(player);
        Spell shortBarrier = changed("barrier", json -> json.addProperty("duration_ticks", 20));
        CastResult result = SpellCaster.applySpell(player, shortBarrier, now(helper), 1.0, 1.0);
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        int walls = countWalls(helper);
        expect(helper, walls == 9, "a 3x3 wall should stand, found " + walls);
        helper.runAfterDelay(40, () -> {
            int left = countWalls(helper);
            expect(helper, left == 0, "the wall should fade, " + left + " cells left");
            leave(player);
            helper.succeed();
        });
    }

    private static int countWalls(GameTestHelper helper) {
        int count = 0;
        for (int x = 0; x < 10; x++) {
            for (int y = 2; y < 6; y++) {
                for (int z = 3; z < 10; z++) {
                    if (helper.getBlockState(new BlockPos(x, y, z)).is(ModBlocks.FORCE_WALL.get())) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    public static void barrierNeedsGroundInRange(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "barrier");
        Spell shortBarrier = changed("barrier", json -> json.addProperty("range", 2.0));
        CastResult result = SpellCaster.applySpell(player, shortBarrier, now(helper), 1.0, 1.0);
        expect(helper, result == CastResult.NO_TARGET, "a barrier with no block in range costs nothing, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "a miss costs no mana");
        leave(player);
        helper.succeed();
    }

    public static void thornsHurtAttackers(GameTestHelper helper) {
        Cow attacker = helper.spawnWithNoFreeWill(EntityType.COW, 3.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "thorns");
        CastResult result = SpellCaster.castVerbal(player, "Spinae");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, com.magicboom.spell.effect.ThornsEffect.active(player), "the thorns are on");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            player.hurt(helper.getLevel().damageSources().mobAttack(attacker), 1.0F);
            expect(helper, attacker.getHealth() == 7.0F, "the attacker takes 3 back, health " + attacker.getHealth());
            leave(player);
            helper.succeed();
        });
    }

    public static void lancePiercesALine(GameTestHelper helper) {
        Cow first = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        Cow second = helper.spawnWithNoFreeWill(EntityType.COW, 8.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "lance");
        CastResult result = SpellCaster.castVerbal(player, "Hasta");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, first.isDeadOrDying() && second.isDeadOrDying(), "10 damage kills both cows on the line");
        leave(player);
        helper.succeed();
    }

    public static void crushHurtsAndPins(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "crush");
        CastResult result = SpellCaster.castVerbal(player, "Contere");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, cow.getHealth() == 4.0F, "the cow should lose 6, health " + cow.getHealth());
        expect(helper, cow.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                && cow.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 9, "the cow is pinned");
        leave(player);
        helper.succeed();
    }

    public static void petrifyStopsAMobButNotABoss(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "petrify");
        CastResult result = SpellCaster.castVerbal(player, "Lapis");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, cow.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && cow.hasEffect(MobEffects.WEAKNESS), "the cow is stone");
        cow.discard();
        Terramach boss = helper.spawnWithNoFreeWill(ModEntities.TERRAMACH.get(), 6.5F, 2.0F, 6.5F);
        // The spell's cooldown only applies to casts through SpellCaster.castVerbal's player state.
        CastResult second = SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("petrify")).orElseThrow(),
                now(helper), 1.0, 1.0);
        expect(helper, second == CastResult.NO_TARGET && !boss.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                "a boss resists petrify, got " + second);
        leave(player);
        helper.succeed();
    }

    public static void familiarFollowsThenFades(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "familiar");
        CastResult result = SpellCaster.castVerbal(player, "Suetus");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        List<Familiar> wolves = helper.getLevel().getEntitiesOfClass(Familiar.class, player.getBoundingBox().inflate(16.0));
        expect(helper, wolves.size() == 1 && player.getUUID().equals(wolves.get(0).ownerId()), "one tame familiar stands beside the caster");
        Spell brief = changed("familiar", json -> json.addProperty("duration_ticks", 10));
        SpellCaster.applySpell(player, brief, now(helper), 1.0, 1.0);
        List<Familiar> again = helper.getLevel().getEntitiesOfClass(Familiar.class, player.getBoundingBox().inflate(16.0));
        expect(helper, again.size() == 1, "a second cast replaces the first, found " + again.size());
        helper.runAfterDelay(30, () -> {
            List<Familiar> left = helper.getLevel().getEntitiesOfClass(Familiar.class, player.getBoundingBox().inflate(16.0));
            expect(helper, left.isEmpty(), "the familiar fades when its time is up, " + left.size() + " left");
            leave(player);
            helper.succeed();
        });
    }

    // --- Quests -------------------------------------------------------------------------------

    private static SchoolMasterEntity terraMaster(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(ModEntities.MASTER_TERRA.get(), 3.5F, 2.0F, 6.5F);
    }

    public static void terraEntryFromGreetingToTurnIn(GameTestHelper helper) {
        SchoolMasterEntity master = terraMaster(helper);
        ServerPlayer player = caster(helper);
        MasterService.interact(player, master);
        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.GREETING, "the first talk greets");
        expect(helper, terra(player).stage() == QuestStage.ENTRY, "meeting the master starts the Terra Trial of Entry");
        MasterService.choose(player, master.getId(), MasterDialogue.CONTINUE);
        expect(helper, !MasterService.ready(player, SpellSchool.TERRA), "nothing is done yet");
        for (int i = 0; i < 10; i++) {
            RootCrawler crawler = helper.spawnWithNoFreeWill(ModEntities.ROOT_CRAWLER.get(), 8.5F, 2.0F, 8.5F);
            crawler.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        }
        expect(helper, terra(player).kills() == 10, "ten kills should count, counted " + terra(player).kills());
        player.getInventory().add(new ItemStack(SchoolItems.LIVING_ROOT.get(), 5));
        expect(helper, MasterService.ready(player, SpellSchool.TERRA), "ten kills and four roots are enough");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);
        expect(helper, terra(player).equals(new QuestProgress(QuestStage.KNOWLEDGE, 0, 0)), "the Terra Trial of Knowledge begins");
        expect(helper, player.getInventory().countItem(SchoolItems.LIVING_ROOT.get()) == 1, "exactly four roots are taken");
        expect(helper, player.getInventory().countItem(SchoolItems.TERRA_HOOD.get()) == 1, "the hood is the reward");
        for (String spell : List.of("shatter", "venom", "quake")) {
            expect(helper, knows(player, spell), "the Terra Trial of Entry teaches " + spell);
        }
        expect(helper, !knows(player, "barrier"), "the second group is not taught yet");
        leave(player);
        helper.succeed();
    }

    public static void terraKnowledgeCountsComminuere(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "shatter");
        helper.spawnWithNoFreeWill(EntityType.COW, 6.5F, 2.0F, 6.5F);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.TERRA, new QuestProgress(QuestStage.ENTRY, 0, 0));
        SpellCaster.castVerbal(player, "Comminuere");
        expect(helper, terra(player).casts() == 0, "casts do not count during the Trial of Entry");
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.TERRA, new QuestProgress(QuestStage.KNOWLEDGE, 0, 0));
        SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("shatter")).orElseThrow(), now(helper), 1.0, 1.0);
        expect(helper, terra(player).casts() == 1, "Comminuere counts for the Terra Trial of Knowledge, counted " + terra(player).casts());
        leave(player);
        helper.succeed();
    }

    public static void terraMasteryNeedsTerramach(GameTestHelper helper) {
        SchoolMasterEntity master = terraMaster(helper);
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.TERRA, new QuestProgress(QuestStage.MASTERY, 0, 0));
        expect(helper, !MasterService.ready(player, SpellSchool.TERRA), "the Terra Trial of Mastery needs Terramach's defeat");
        PlayerDataStore.addBossKill(player.serverLevel(), player.getUUID(), MagicBoom.id("terramach"));
        expect(helper, MasterService.ready(player, SpellSchool.TERRA), "Terramach's defeat makes the trial ready");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);
        expect(helper, terra(player).stage() == QuestStage.MASTERED, "the Terra school is mastered, was " + terra(player).stage());
        expect(helper, player.getInventory().countItem(SchoolItems.TERRA_LEGGINGS.get()) == 1, "the leggings are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.TERRA_BOOTS.get()) == 1, "the boots are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.SCHOOL_KEY_TERRA.get()) == 1, "the Terra key is a reward");
        for (String spell : List.of("crush", "petrify", "familiar")) {
            expect(helper, knows(player, spell), "the Terra Trial of Mastery teaches " + spell);
        }
        leave(player);
        helper.succeed();
    }

    public static void terraQuestBoardShowsTerra(GameTestHelper helper) {
        expect(helper, com.magicboom.block.QuestBoardBlock.schoolAt(SchoolSite.TERRA.masterSpot()) == SpellSchool.TERRA,
                "a board in the Terra tower reports Terra");
        helper.succeed();
    }

    // --- Uniform and artifact -----------------------------------------------------------------

    private static void wearTerra(ServerPlayer player, int pieces) {
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < pieces; i++) {
            Item piece = SchoolItems.TERRA_UNIFORM_PIECES.get(i).get();
            player.setItemSlot(slots.get(i), new ItemStack(piece));
        }
    }

    public static void terraUniformRaisesTerraPowerAndStopsPoison(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "quake");
        Spell quake = SpellRegistry.INSTANCE.get(MagicBoom.id("quake")).orElseThrow();
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 3.5F, 2.0F, 6.5F);
        SpellCaster.applySpell(player, quake, now(helper), 1.0, 1.0);
        float plainLoss = 10.0F - cow.getHealth();
        cow.setHealth(10.0F);
        wearTerra(player, 4);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 200, 0));
        helper.runAfterDelay(21, () -> {
            SpellCaster.applySpell(player, quake, now(helper), 1.0, 1.0);
            float dressedLoss = 10.0F - cow.getHealth();
            expect(helper, Math.abs(plainLoss - 6.0F) < 0.001F, "a bare caster quakes for 6, dealt " + plainLoss);
            expect(helper, Math.abs(dressedLoss - 6.48F) < 0.001F, "four Terra pieces raise the power 8%, dealt " + dressedLoss);
            expect(helper, !player.hasEffect(MobEffects.POISON), "the full set is immune to poison");
            leave(player);
            helper.succeed();
        });
    }

    public static void terraArtifactGivesArmorOnNaturalGroundOnly(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        double base = player.getAttributeValue(Attributes.ARMOR);
        player.setOnGround(true);
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(SchoolItems.ARTIFACT_TERRA.get()));
        BlockPos below = player.blockPosition().below();
        player.serverLevel().setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
        expect(helper, SchoolArtifacts.terraArmorActive(player), "dirt is natural ground");
        SchoolArtifacts.setTerraArmor(player, player.getAttribute(Attributes.ARMOR), true);
        expect(helper, player.getAttributeValue(Attributes.ARMOR) == base + 2.0, "the artifact adds 2 armor");
        player.serverLevel().setBlockAndUpdate(below, Blocks.GLASS.defaultBlockState());
        expect(helper, !SchoolArtifacts.terraArmorActive(player), "glass is not natural ground");
        SchoolArtifacts.setTerraArmor(player, player.getAttribute(Attributes.ARMOR), false);
        expect(helper, player.getAttributeValue(Attributes.ARMOR) == base, "the armor goes away again");
        player.serverLevel().setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        expect(helper, !SchoolArtifacts.terraArmorActive(player), "without the artifact nothing happens");
        leave(player);
        helper.succeed();
    }

    // --- Creatures ----------------------------------------------------------------------------

    public static void terraSpawnerMakesItsCreatures(GameTestHelper helper) {
        SchoolSites.SpawnTable table = SchoolSites.spawnTable(SpellSchool.TERRA);
        expect(helper, table.pick(0.01, false).type() == ModEntities.STONE_SENTINEL.get(), "a 1% roll is a Stone Sentinel");
        expect(helper, table.pick(0.01, true).type() != ModEntities.STONE_SENTINEL.get(), "but never a second one");
        expect(helper, table.pick(0.06, false).type() == ModEntities.ROOT_CRAWLER.get(), "a 6% roll is a Root Crawler");
        expect(helper, table.pick(0.80, false).type() == ModEntities.THORN_BEAST.get(), "an 80% roll is a Thorn Beast");
        expect(helper, SchoolSites.creatureTypes(SpellSchool.TERRA).size() == 3
                        && ModEntities.ROOT_CRAWLER.get().is(SchoolSites.creatures(SpellSchool.TERRA))
                        && ModEntities.THORN_BEAST.get().is(SchoolSites.creatures(SpellSchool.TERRA))
                        && ModEntities.STONE_SENTINEL.get().is(SchoolSites.creatures(SpellSchool.TERRA)),
                "all three are Terra creatures");
        helper.succeed();
    }

    public static void stoneSentinelSlamsTheGround(GameTestHelper helper) {
        StoneSentinel sentinel = helper.spawnWithNoFreeWill(ModEntities.STONE_SENTINEL.get(), 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        expect(helper, sentinel.getMaxHealth() == 30.0F, "the Sentinel has 30 health");
        expect(helper, sentinel.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6.0, "and hits for 6");
        expect(helper, com.magicboom.spell.effect.Targets.isFixed(sentinel), "spells cannot swap, polymorph, or confuse an elite");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            float before = player.getHealth();
            expect(helper, sentinel.stoneSlam() == 1, "the slam hits a player within 4 blocks");
            expect(helper, player.getHealth() == before - 4.0F, "for 4 damage, health " + player.getHealth());
            expect(helper, player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and slows them");
            player.teleportTo(player.getX() + 8.0, player.getY(), player.getZ());
            float after = player.getHealth();
            expect(helper, sentinel.stoneSlam() == 0 && player.getHealth() == after, "a player out of range is not hit");
            leave(player);
            helper.succeed();
        });
    }

    public static void netheriteBoltKillsACrawlerInTwoShots(GameTestHelper helper) {
        RootCrawler crawler = helper.spawnWithNoFreeWill(ModEntities.ROOT_CRAWLER.get(), 5.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        MagicBoomGameTests.holdBook(player, "netherite");
        // The crawler is low: its top is under the eye-line bolt, so the caster aims down at it.
        player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, crawler.getBoundingBox().getCenter());
        SpellCaster.castBook(player, InteractionHand.MAIN_HAND);
        helper.runAfterDelay(25, () -> {
            expect(helper, crawler.isAlive(), "a Root Crawler survives one netherite bolt");
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, crawler.getBoundingBox().getCenter());
            expect(helper, SpellCaster.castBook(player, InteractionHand.MAIN_HAND) == CastResult.SUCCESS, "the second bolt is cast");
            helper.runAfterDelay(15, () -> {
                expect(helper, !crawler.isAlive(), "two netherite bolts kill it, health left " + crawler.getHealth());
                leave(player);
                helper.succeed();
            });
        });
    }

    // --- Terramach and the arena ---------------------------------------------------------------

    private static Terramach terramach(GameTestHelper helper, float x, float z) {
        return helper.spawnWithNoFreeWill(ModEntities.TERRAMACH.get(), x, 2.0F, z);
    }

    public static void terramachPhasesAndAbilities(GameTestHelper helper) {
        Terramach boss = terramach(helper, 7.5F, 6.5F);
        // An arena of his own, so his abilities only reach this test's player and not the mock
        // players of the tests running beside it.
        BlockPos center = helper.absolutePos(new BlockPos(7, 1, 7));
        boss.setArena(new ArenaSite(SpellSchool.TERRA, center, 18, ArenaSite.TERRA.template(),
                ArenaSite.TERRA.templateCenter(), ArenaSite.TERRA.bridge(), Direction.WEST), center.above());
        ServerPlayer player = caster(helper);
        expect(helper, boss.getMaxHealth() == 200.0F, "Terramach has 200 health");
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
            player.teleportTo(boss.getX() + 2.0, boss.getY(), boss.getZ());
            float before = player.getHealth();
            boss.useAbility(BossPhases.TerraAbility.GROUND_SLAM);
            expect(helper, player.getHealth() < before, "Ground slam hurts nearby players");
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            boss.useAbility(BossPhases.TerraAbility.ROOT_PRISON);
            expect(helper, player.getHealth() < player.getMaxHealth() && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "Root prison hurts and roots players");
            // Rock armor: the same blow takes a share of the health it does without it.
            boss.setHealth(120.0F);
            boss.invulnerableTime = 0;
            boss.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F);
            float plain = 120.0F - boss.getHealth();
            boss.setHealth(120.0F);
            boss.invulnerableTime = 0;
            boss.useAbility(BossPhases.TerraAbility.ROCK_ARMOR);
            expect(helper, boss.armored(), "Rock armor goes up");
            boss.hurt(helper.getLevel().damageSources().playerAttack(player), 10.0F);
            float armored = 120.0F - boss.getHealth();
            expect(helper, plain > 0.0F && armored < plain * 0.5F, "Rock armor cuts the damage (" + armored + " vs " + plain + ")");
            leave(player);
            helper.succeed();
        });
    }

    public static void terramachQuicksandFromPhaseTwo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(7, 1, 7));
        ArenaSite standIn = new ArenaSite(SpellSchool.TERRA, center, 18, ArenaSite.TERRA.template(),
                ArenaSite.TERRA.templateCenter(), ArenaSite.TERRA.bridge(), Direction.WEST);
        for (BlockPos spot : standIn.hazardSpots()) {
            level.setBlock(spot, Blocks.MOSS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        }
        Terramach boss = terramach(helper, 7.5F, 7.5F);
        boss.setArena(standIn, center.above());
        boss.setHealth(120.0F);
        boss.bossTick();
        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(ModBlocks.ARENA_QUICKSAND.get()), "phase 2 opens quicksand at " + spot);
        }
        ServerPlayer player = caster(helper);
        BlockPos patch = standIn.hazardSpots().get(0);
        player.teleportTo(patch.getX() + 0.5, patch.getY() + 1.0, patch.getZ() + 0.5);
        ArenaService.sinkInQuicksand(level, standIn);
        expect(helper, player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "quicksand slows a player standing in it");
        ArenaService.reset(level, standIn);
        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(Blocks.MOSS_BLOCK), "resetting the Terra arena restores moss");
        }
        leave(player);
        helper.succeed();
    }

    public static void terraArenaSpawnsTerramachAndCredits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(7, 1, 7));
        ArenaSite standIn = new ArenaSite(SpellSchool.TERRA, center, 18, ArenaSite.TERRA.template(),
                ArenaSite.TERRA.templateCenter(), ArenaSite.TERRA.bridge(), Direction.WEST);
        ServerPlayer player = caster(helper);
        player.teleportTo(center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5);
        long now = level.getGameTime();
        ArenaService.startBoss(level, standIn, now);
        ArenaService.tick(level, standIn, now + 1);
        List<Terramach> spawned = level.getEntitiesOfClass(Terramach.class, standIn.area(), boss -> ArenaService.belongsTo(boss, standIn));
        expect(helper, spawned.size() == 1, "starting the Terra boss stage spawns Terramach");
        spawned.get(0).discard();
        ArenaService.tick(level, standIn, now + 2);
        expect(helper, PlayerDataStore.get(level, player.getUUID()).bossKills().contains(MagicBoom.id("terramach")),
                "clearing the Terra arena records Terramach's kill");
        expect(helper, player.getInventory().countItem(SchoolItems.ARTIFACT_TERRA.get()) == 1, "first clear awards the Terra artifact");
        ArenaService.reset(level, standIn);
        leave(player);
        helper.succeed();
    }

    // --- Templates and placement ----------------------------------------------------------------

    public static void terraTemplatesMatchTheSites(GameTestHelper helper) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        SchoolSite site = SchoolSite.TERRA;
        StructureTemplate school = helper.getLevel().getStructureManager().get(site.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> markers = school.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK);
        BlockPos chamber = site.templateCenter().above(SchoolSite.MASTER_LEVEL * SchoolSite.LEVEL_HEIGHT + 1);
        expect(helper, markers.size() == 1 && markers.get(0).pos().equals(chamber)
                        && SchoolSite.masterMarker(SpellSchool.TERRA).equals(markers.get(0).nbt().getString("metadata")),
                "the master's marker is not in the master's chamber");
        expect(helper, school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.QUEST_BOARD.get()).size() == 1, "one quest board");
        expect(helper, school.filterBlocks(BlockPos.ZERO, settings, Blocks.BEACON).size() == 1, "one beacon on the roof");
        List<StructureTemplate.StructureBlockInfo> vaults = school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.SCHOOL_VAULT.get());
        expect(helper, vaults.size() == 1 && site.origin().offset(vaults.get(0).pos()).equals(site.vaultPos()),
                "the vault is not in the basement where the site says");
        StructureTemplate bridge = helper.getLevel().getStructureManager().get(site.bridge().template()).orElseThrow();
        expect(helper, bridge.getSize().getX() == site.bridge().length(), "the bridge is " + bridge.getSize().getX() + " long");
        ArenaSite arenaSite = ArenaSite.TERRA;
        StructureTemplate arena = helper.getLevel().getStructureManager().get(arenaSite.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> altars = arena.filterBlocks(BlockPos.ZERO, settings, ModBlocks.ARENA_ALTAR.get());
        expect(helper, altars.size() == 1 && arenaSite.origin().offset(altars.get(0).pos()).equals(arenaSite.altar()),
                "the altar is not where the site says");
        StructureTemplate arenaBridge = helper.getLevel().getStructureManager().get(arenaSite.bridge().template()).orElseThrow();
        expect(helper, arenaBridge.getSize().getX() == arenaSite.bridge().length(), "the arena bridge is " + arenaBridge.getSize().getX() + " long");
        helper.succeed();
    }

    public static void terraIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SchoolSite site = SchoolSite.TERRA;
        SchoolSites.place(level, site);
        BlockPos board = site.masterSpot().offset(1, 0, -SchoolSite.TOWER_HALF + 1);
        expect(helper, level.getBlockState(board).is(ModBlocks.QUEST_BOARD.get()), "the quest board stands in the master's chamber");
        expect(helper, level.getBlockState(site.masterSpot()).isAir(), "the master's marker is cleared");
        BlockPos deck = site.bridge().templateOrigin().offset(site.bridge().length() / 2, 0, 2);
        expect(helper, level.getBlockState(deck).is(Blocks.GREEN_CONCRETE), "the bridge's green middle is at " + deck);
        expect(helper, level.getBlockState(site.doorPos()).is(Blocks.OAK_DOOR), "the tower door faces south");
        ArenaSite arena = ArenaSite.TERRA;
        ArenaService.place(level, arena);
        expect(helper, level.getBlockState(arena.altar()).is(ModBlocks.ARENA_ALTAR.get()), "the altar stands by the arch");
        for (BlockPos arch : arena.arch()) {
            expect(helper, level.getBlockState(arch).isAir(), "the arch is open at " + arch);
        }
        helper.succeed();
    }

    public static void terraVaultOpensOncePerPlayer(GameTestHelper helper) {
        expect(helper, SchoolVaultBlock.schoolAt(SchoolSite.TERRA.vaultPos()) == SpellSchool.TERRA, "the Terra vault position maps to Terra");
        ServerPlayer player = caster(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(5, 2, 5));
        expect(helper, SchoolVaultBlock.open(player, SpellSchool.TERRA, pos), "the Terra vault opens the first time");
        expect(helper, !SchoolVaultBlock.open(player, SpellSchool.TERRA, pos), "and not twice for the same player");
        expect(helper, player.getInventory().countItem(com.magicboom.item.ModItems.GOLD_SPELL_BOOK.get()) == 1, "it gives a gold spell book");
        leave(player);
        helper.succeed();
    }
}
