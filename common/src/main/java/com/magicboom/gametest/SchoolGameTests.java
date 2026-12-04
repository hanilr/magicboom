package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.block.ModBlocks;
import com.magicboom.block.QuestBoardBlock;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.CinderHound;
import com.magicboom.entity.MirrorWisp;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.RuneConstruct;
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
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.util.List;

import static com.magicboom.gametest.MagicBoomGameTests.SPAWN_PROTECTION_TICKS;
import static com.magicboom.gametest.MagicBoomGameTests.now;
import static com.magicboom.gametest.MagicBoomGameTests.caster;
import static com.magicboom.gametest.MagicBoomGameTests.casterAt;
import static com.magicboom.gametest.MagicBoomGameTests.expect;
import static com.magicboom.gametest.MagicBoomGameTests.leave;

/**
 * GameTest bodies for the Arcanum school (M7b), on the {@code magicboom:empty} template. Run
 * {@code python tools/world_gametests.py} after adding one: it rewrites the loader classes that
 * declare them. The caster stands at helper (1.5, 2, 6.5) looking east (+X).
 */
public final class SchoolGameTests {
    private SchoolGameTests() {
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID());
    }

    private static QuestProgress arcanum(ServerPlayer player) {
        return data(player).quest(SpellSchool.ARCANUM);
    }

    private static QuestProgress ignis(ServerPlayer player) {
        return data(player).quest(SpellSchool.IGNIS);
    }

    private static SchoolMasterEntity master(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(ModEntities.MASTER_ARCANUM.get(), 3.5F, 2.0F, 6.5F);
    }

    private static SchoolMasterEntity ignisMaster(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(ModEntities.MASTER_IGNIS.get(), 3.5F, 2.0F, 6.5F);
    }

    private static boolean knows(ServerPlayer player, String spell) {
        return data(player).hasLearned(MagicBoom.id(spell));
    }

    // --- Quests -------------------------------------------------------------------------------

    public static void trialOfEntryFromGreetingToTurnIn(GameTestHelper helper) {
        SchoolMasterEntity master = master(helper);
        ServerPlayer player = caster(helper);

        MasterService.interact(player, master);
        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.GREETING, "the first talk greets");
        expect(helper, arcanum(player).stage() == QuestStage.ENTRY, "meeting the master starts the Trial of Entry");
        MasterService.choose(player, master.getId(), MasterDialogue.CONTINUE);
        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.ENTRY, "the greeting leads to the trial");
        expect(helper, !MasterService.ready(player, SpellSchool.ARCANUM), "nothing is done yet");

        for (int i = 0; i < 10; i++) {
            RuneConstruct construct = helper.spawnWithNoFreeWill(ModEntities.RUNE_CONSTRUCT.get(), 8.5F, 2.0F, 8.5F);
            construct.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        }
        expect(helper, arcanum(player).kills() == 10, "ten kills should count, counted " + arcanum(player).kills());
        player.getInventory().add(new ItemStack(SchoolItems.RUNE_FRAGMENT.get(), 5));
        expect(helper, MasterService.ready(player, SpellSchool.ARCANUM), "ten kills and four fragments are enough");

        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);

        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.TURNED_IN, "the master thanks the player");
        expect(helper, arcanum(player).equals(new QuestProgress(QuestStage.KNOWLEDGE, 0, 0)), "the Trial of Knowledge begins");
        expect(helper, player.getInventory().countItem(SchoolItems.RUNE_FRAGMENT.get()) == 1, "exactly four fragments are taken");
        expect(helper, player.getInventory().countItem(SchoolItems.ARCANUM_HOOD.get()) == 1, "the hood is the reward");
        for (String spell : List.of("bolt", "disarm", "unlock", "blink", "beam", "seeker")) {
            expect(helper, knows(player, spell), "the Trial of Entry teaches " + spell);
        }
        expect(helper, !knows(player, "repair"), "the second group is not taught yet");
        MasterService.choose(player, master.getId(), MasterDialogue.CONTINUE);
        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.KNOWLEDGE, "then the next trial is shown");
        leave(player);
        helper.succeed();
    }

    public static void masteryTurnsInAfterAetheron(GameTestHelper helper) {
        SchoolMasterEntity master = master(helper);
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.ARCANUM, new QuestProgress(QuestStage.MASTERY, 0, 0));
        expect(helper, !MasterService.ready(player, SpellSchool.ARCANUM), "the Trial of Mastery needs Aetheron's defeat");

        PlayerDataStore.addBossKill(player.serverLevel(), player.getUUID(), MagicBoom.id("aetheron"));
        expect(helper, MasterService.ready(player, SpellSchool.ARCANUM), "Aetheron's defeat makes the trial ready");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);

        expect(helper, arcanum(player).stage() == QuestStage.MASTERED, "the school is mastered, was " + arcanum(player).stage());
        expect(helper, player.getInventory().countItem(SchoolItems.ARCANUM_LEGGINGS.get()) == 1, "the leggings are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.ARCANUM_BOOTS.get()) == 1, "the boots are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.SCHOOL_KEY_ARCANUM.get()) == 1, "the school key is a reward");
        for (String spell : List.of("swap", "mirror_ward", "recall", "portal", "pocket", "enchant", "sentry")) {
            expect(helper, knows(player, spell), "the Trial of Mastery teaches " + spell);
        }
        leave(player);
        helper.succeed();
    }

    public static void artifactShortensCooldowns(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        player.getInventory().setItem(4, new ItemStack(SchoolItems.ARTIFACT_ARCANUM.get()));
        player.setHealth(10.0F);

        CastResult result = SpellCaster.castVerbal(player, "Emenda");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        long end = data(player).cooldownEnd(MagicBoom.id("mend"));
        expect(helper, end == now(helper) + 180, "the artifact cuts mend's 200 ticks to 180, ends in " + (end - now(helper)));
        leave(player);
        helper.succeed();
    }

    public static void artifactOutsideTheHotbarDoesNothing(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        player.getInventory().setItem(20, new ItemStack(SchoolItems.ARTIFACT_ARCANUM.get()));
        player.setHealth(10.0F);

        SpellCaster.castVerbal(player, "Emenda");

        long end = data(player).cooldownEnd(MagicBoom.id("mend"));
        expect(helper, end == now(helper) + 200, "an artifact in the backpack gives nothing, ends in " + (end - now(helper)));
        leave(player);
        helper.succeed();
    }

    public static void aCreatureKnockedIntoTheVoidCounts(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.ARCANUM, new QuestProgress(QuestStage.ENTRY, 0, 0));
        RuneConstruct construct = helper.spawnWithNoFreeWill(ModEntities.RUNE_CONSTRUCT.get(), 8.5F, 2.0F, 8.5F);

        construct.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        construct.hurt(helper.getLevel().damageSources().fellOutOfWorld(), 1000.0F);

        expect(helper, arcanum(player).kills() == 1, "a creature the player hit counts when the void finishes it");
        leave(player);
        helper.succeed();
    }

    public static void schoolBlocksAreOnlyProtectedInTheRegnum(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        expect(helper, !SchoolSites.isProtected(helper.getLevel(), SchoolSite.ARCANUM.center(), player),
                "the same coordinates in another dimension are not the school");
        leave(player);
        helper.succeed();
    }

    public static void killsBeforeTheTrialDoNotCount(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        RuneConstruct construct = helper.spawnWithNoFreeWill(ModEntities.RUNE_CONSTRUCT.get(), 8.5F, 2.0F, 8.5F);

        construct.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);

        expect(helper, arcanum(player).equals(QuestProgress.NOT_STARTED), "a kill before meeting the master counts nothing");
        leave(player);
        helper.succeed();
    }

    public static void pessulusCountsOnlyInTheTrialOfKnowledge(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "bolt");
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.ARCANUM, new QuestProgress(QuestStage.ENTRY, 0, 0));
        SpellCaster.castVerbal(player, "Pessulus");
        expect(helper, arcanum(player).casts() == 0, "casts do not count during the Trial of Entry");

        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.ARCANUM, new QuestProgress(QuestStage.KNOWLEDGE, 0, 0));
        long now = player.server.overworld().getGameTime();
        SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("bolt")).orElseThrow(), now, 1.0, 1.0);
        SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("bolt_fire")).orElseThrow(), now, 1.0, 1.0);
        SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("mend")).orElseThrow(), now, 1.0, 1.0);
        expect(helper, arcanum(player).casts() == 2, "Pessulus and its wand variant count, Emenda does not; counted " + arcanum(player).casts());
        leave(player);
        helper.succeed();
    }

    public static void masteryWaitsForAetheron(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.ARCANUM, new QuestProgress(QuestStage.MASTERY, 0, 0));
        player.getInventory().add(new ItemStack(SchoolItems.RUNE_FRAGMENT.get(), 64));

        expect(helper, !MasterService.ready(player, SpellSchool.ARCANUM), "the Trial of Mastery needs the boss");
        expect(helper, !MasterService.turnIn(player, SpellSchool.ARCANUM), "it cannot be turned in");
        expect(helper, arcanum(player).stage() == QuestStage.MASTERY, "nothing changes");
        leave(player);
        helper.succeed();
    }

    public static void fullInventoryDropsTheReward(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.ARCANUM, new QuestProgress(QuestStage.ENTRY, 10, 0));
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().items.set(slot, new ItemStack(net.minecraft.world.item.Items.DIRT, 64));
        }
        // Five fragments, so one stays behind and the slot is still taken after the turn-in.
        player.getInventory().items.set(0, new ItemStack(SchoolItems.RUNE_FRAGMENT.get(), 5));

        expect(helper, MasterService.turnIn(player, SpellSchool.ARCANUM), "the trial should turn in");

        List<net.minecraft.world.entity.item.ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(3.0));
        expect(helper, dropped.stream().anyMatch(item -> item.getItem().is(SchoolItems.ARCANUM_HOOD.get())),
                "a hood that does not fit is dropped at the player's feet");
        leave(player);
        helper.succeed();
    }

    public static void questBoardReportsProgress(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.ARCANUM, new QuestProgress(QuestStage.ENTRY, 3, 0));

        net.minecraft.network.chat.Component report = MasterService.report(player, SpellSchool.ARCANUM);

        expect(helper, report.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents contents
                && contents.getKey().equals("message.magicboom.quest_board.arcanum.entry") && contents.getArgs()[0].equals(3),
                "the board shows the Trial of Entry with 3 kills, got " + report);
        leave(player);
        helper.succeed();
    }

    // --- The Ignis quests ---------------------------------------------------------------------

    public static void ignisEntryFromGreetingToTurnIn(GameTestHelper helper) {
        SchoolMasterEntity master = ignisMaster(helper);
        ServerPlayer player = caster(helper);

        MasterService.interact(player, master);
        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.GREETING, "the first talk greets");
        expect(helper, ignis(player).stage() == QuestStage.ENTRY, "meeting the master starts the Ignis Trial of Entry");
        MasterService.choose(player, master.getId(), MasterDialogue.CONTINUE);
        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.ENTRY, "the greeting leads to the trial");
        expect(helper, !MasterService.ready(player, SpellSchool.IGNIS), "nothing is done yet");

        for (int i = 0; i < 10; i++) {
            CinderHound hound = helper.spawnWithNoFreeWill(ModEntities.CINDER_HOUND.get(), 8.5F, 2.0F, 8.5F);
            hound.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        }
        expect(helper, ignis(player).kills() == 10, "ten kills should count, counted " + ignis(player).kills());
        player.getInventory().add(new ItemStack(SchoolItems.EMBER.get(), 5));
        expect(helper, MasterService.ready(player, SpellSchool.IGNIS), "ten kills and four embers are enough");

        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);

        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.TURNED_IN, "the master thanks the player");
        expect(helper, ignis(player).equals(new QuestProgress(QuestStage.KNOWLEDGE, 0, 0)), "the Ignis Trial of Knowledge begins");
        expect(helper, player.getInventory().countItem(SchoolItems.EMBER.get()) == 1, "exactly four embers are taken");
        expect(helper, player.getInventory().countItem(SchoolItems.IGNIS_HOOD.get()) == 1, "the hood is the reward");
        for (String spell : List.of("fire_burst", "thunder")) {
            expect(helper, knows(player, spell), "the Ignis Trial of Entry teaches " + spell);
        }
        expect(helper, !knows(player, "nova"), "the second group is not taught yet");
        MasterService.choose(player, master.getId(), MasterDialogue.CONTINUE);
        expect(helper, MasterService.openStage(player).orElseThrow() == MasterDialogue.Stage.KNOWLEDGE, "then the next trial is shown");
        leave(player);
        helper.succeed();
    }

    public static void ignisKnowledgeCountsErumpere(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "fire_burst");
        CinderHound hound = helper.spawnWithNoFreeWill(ModEntities.CINDER_HOUND.get(), 6.5F, 2.0F, 6.5F);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.IGNIS, new QuestProgress(QuestStage.ENTRY, 0, 0));
        SpellCaster.castVerbal(player, "Erumpere");
        expect(helper, ignis(player).casts() == 0, "casts do not count during the Trial of Entry");

        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.IGNIS, new QuestProgress(QuestStage.KNOWLEDGE, 0, 0));
        long now = player.server.overworld().getGameTime();
        SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("fire_burst")).orElseThrow(), now, 1.0, 1.0);
        expect(helper, ignis(player).casts() == 1, "Erumpere counts for the Ignis Trial of Knowledge, counted " + ignis(player).casts());
        leave(player);
        helper.succeed();
    }

    public static void ignisMasteryNeedsPyraxis(GameTestHelper helper) {
        SchoolMasterEntity master = ignisMaster(helper);
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.IGNIS, new QuestProgress(QuestStage.MASTERY, 0, 0));
        expect(helper, !MasterService.ready(player, SpellSchool.IGNIS), "the Ignis Trial of Mastery needs Pyraxis' defeat");

        PlayerDataStore.addBossKill(player.serverLevel(), player.getUUID(), MagicBoom.id("pyraxis"));
        expect(helper, MasterService.ready(player, SpellSchool.IGNIS), "Pyraxis' defeat makes the trial ready");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);

        expect(helper, ignis(player).stage() == QuestStage.MASTERED, "the Ignis school is mastered, was " + ignis(player).stage());
        expect(helper, player.getInventory().countItem(SchoolItems.IGNIS_LEGGINGS.get()) == 1, "the leggings are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.IGNIS_BOOTS.get()) == 1, "the boots are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.SCHOOL_KEY_IGNIS.get()) == 1, "the Ignis key is a reward");
        for (String spell : List.of("chain", "meteor")) {
            expect(helper, knows(player, spell), "the Ignis Trial of Mastery teaches " + spell);
        }
        leave(player);
        helper.succeed();
    }

    public static void questBoardShowsItsOwnSchool(GameTestHelper helper) {
        expect(helper, QuestBoardBlock.schoolAt(SchoolSite.IGNIS.masterSpot()) == SpellSchool.IGNIS,
                "a board in the Ignis tower reports Ignis");
        expect(helper, QuestBoardBlock.schoolAt(SchoolSite.ARCANUM.masterSpot()) == SpellSchool.ARCANUM,
                "a board in the Arcanum tower reports Arcanum");
        expect(helper, QuestBoardBlock.schoolAt(BlockPos.ZERO) == SpellSchool.ARCANUM,
                "a board outside a tower keeps the Arcanum fallback");

        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.IGNIS, new QuestProgress(QuestStage.ENTRY, 3, 0));
        net.minecraft.network.chat.Component report = MasterService.report(player, SpellSchool.IGNIS);
        expect(helper, report.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents contents
                && contents.getKey().equals("message.magicboom.quest_board.ignis.entry") && contents.getArgs()[0].equals(3),
                "the board shows the Ignis Trial of Entry with 3 kills, got " + report);
        leave(player);
        helper.succeed();
    }

    // --- Uniform ------------------------------------------------------------------------------

    private static void wear(ServerPlayer player, int pieces) {
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < pieces; i++) {
            Item piece = SchoolItems.ARCANUM_UNIFORM_PIECES.get(i).get();
            player.setItemSlot(slots.get(i), new ItemStack(piece));
        }
    }

    private static void wearIgnis(ServerPlayer player, int pieces) {
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < pieces; i++) {
            Item piece = SchoolItems.IGNIS_UNIFORM_PIECES.get(i).get();
            player.setItemSlot(slots.get(i), new ItemStack(piece));
        }
    }

    public static void uniformDiscountsArcanumSpellsOnly(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "bolt", "mend");
        wear(player, 4);
        player.setHealth(10.0F);

        SpellCaster.castVerbal(player, "Pessulus");
        double afterBolt = ManaService.get(player).current();
        SpellCaster.castVerbal(player, "Emenda");
        double afterMend = ManaService.get(player).current();

        expect(helper, Math.abs(afterBolt - (10.0 - 2.0 * 0.92)) < 1e-6, "four pieces take 8% off Pessulus, mana " + afterBolt);
        expect(helper, Math.abs(afterBolt - afterMend - 5.0) < 1e-6, "Emenda (Lumen) costs its full 5, paid " + (afterBolt - afterMend));
        leave(player);
        helper.succeed();
    }

    public static void fullUniformRaisesMaxManaWhileWorn(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        double before = ManaService.get(player).max();
        wear(player, 4);
        ManaService.refreshMaxIfChanged(player);
        double worn = ManaService.get(player).max();
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        ManaService.refreshMaxIfChanged(player);
        double partial = ManaService.get(player).max();

        expect(helper, worn == before + 1.0, "the full set gives +1 max mana, " + before + " -> " + worn);
        expect(helper, partial == before, "three pieces give no max mana, max " + partial);
        leave(player);
        helper.succeed();
    }

    public static void ignisUniformRaisesIgnisPower(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "fire_burst");
        Spell fireBurst = SpellRegistry.INSTANCE.get(MagicBoom.id("fire_burst")).orElseThrow();
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 3.5F, 2.0F, 6.5F);

        SpellCaster.applySpell(player, fireBurst, now(helper), 1.0, 1.0);
        float plainLoss = 10.0F - cow.getHealth();
        // The first burst leaves the cow burning; the second measure must not see that damage.
        cow.clearFire();
        cow.setHealth(10.0F);
        wearIgnis(player, 4);

        helper.runAfterDelay(21, () -> {
            SpellCaster.applySpell(player, fireBurst, now(helper), 1.0, 1.0);
            float dressedLoss = 10.0F - cow.getHealth();

            expect(helper, Math.abs(plainLoss - 6.0F) < 0.001F, "a bare caster burns for 6, dealt " + plainLoss);
            expect(helper, Math.abs(dressedLoss - 6.48F) < 0.001F,
                    "four Ignis pieces raise the power 8%, dealt " + dressedLoss);
            expect(helper, player.hasEffect(MobEffects.FIRE_RESISTANCE), "the full set gives fire resistance");
            leave(player);
            helper.succeed();
        });
    }

    // --- Creatures ----------------------------------------------------------------------------

    // gametest: wispBoltHurtsPlayersWithoutPvp timeoutTicks = 200, batch = "pvp_off_wisp"
    public static void wispBoltHurtsPlayersWithoutPvp(GameTestHelper helper) {
        ServerPlayer target = casterAt(helper, 8.5, 6.5, 90.0F);
        MirrorWisp wisp = helper.spawnWithNoFreeWill(ModEntities.MIRROR_WISP.get(), 2.5F, 3.0F, 6.5F);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.getLevel().getServer().setPvpAllowed(false);
            float before = target.getHealth();
            wisp.performRangedAttack(target, 1.0F);
            helper.runAfterDelay(15, () -> {
                helper.getLevel().getServer().setPvpAllowed(true);
                expect(helper, target.getHealth() < before, "a wisp's bolt hurts players whatever the PvP setting");
                leave(target);
                helper.succeed();
            });
        });
    }

    // --- The school in the Regnum ------------------------------------------------------------

    public static void schoolTemplateMatchesTheSite(GameTestHelper helper) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        for (SchoolSite site : List.of(SchoolSite.ARCANUM, SchoolSite.IGNIS)) {
            StructureTemplate school = helper.getLevel().getStructureManager().get(site.template()).orElseThrow();
            List<StructureTemplate.StructureBlockInfo> markers = school.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK);
            BlockPos chamber = site.templateCenter().above(SchoolSite.MASTER_LEVEL * SchoolSite.LEVEL_HEIGHT + 1);
            expect(helper, markers.size() == 1 && markers.get(0).pos().equals(chamber) && site.origin().offset(chamber).equals(site.masterSpot())
                    && SchoolSite.masterMarker(site.school()).equals(markers.get(0).nbt().getString("metadata")),
                    "the master's marker is not in the master's chamber of " + site.school());
            expect(helper, school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.QUEST_BOARD.get()).size() == 1, "one quest board");
            expect(helper, school.filterBlocks(BlockPos.ZERO, settings, Blocks.BEACON).size() == 1, "one beacon on the roof");
            List<StructureTemplate.StructureBlockInfo> vaults = school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.SCHOOL_VAULT.get());
            expect(helper, vaults.size() == 1 && site.origin().offset(vaults.get(0).pos()).equals(site.vaultPos()),
                    "the vault is not in the basement where the site says for " + site.school());
            if (site.bridge().templated()) {
                StructureTemplate bridge = helper.getLevel().getStructureManager().get(site.bridge().template()).orElseThrow();
                expect(helper, bridge.getSize().getX() == site.bridge().length(), "the bridge is " + bridge.getSize().getX() + " long");
            }
        }
        helper.succeed();
    }

    public static void schoolIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (SchoolSite site : List.of(SchoolSite.ARCANUM, SchoolSite.IGNIS)) {
            SchoolSites.place(level, site);

            BlockPos board = site.masterSpot().offset(1, 0, -SchoolSite.TOWER_HALF + 1);
            expect(helper, level.getBlockState(board).is(ModBlocks.QUEST_BOARD.get()), "the quest board stands in the master's chamber");
            expect(helper, level.getBlockState(site.masterSpot()).isAir(), "the master's marker is cleared");
            expect(helper, level.getBlockState(site.masterSpot().below()).isSolid(), "the chamber has a floor");
            if (site.bridge().templated()) {
                BlockPos deck = site.bridge().templateOrigin().offset(site.bridge().length() / 2, 0, 2);
                expect(helper, level.getBlockState(deck).is(Blocks.PURPLE_CONCRETE), "the bridge's purple middle is at " + deck);
            } else {
                // A diagonal bridge is laid along its segment: the deck's first block is its start,
                // with the walls one block further out on each side.
                BlockPos start = site.bridge().start();
                expect(helper, level.getBlockState(start).is(Blocks.RED_CONCRETE), "the diagonal bridge deck starts at " + start);
                expect(helper, level.getBlockState(start.offset(-2, 0, 0)).is(Blocks.POLISHED_BLACKSTONE),
                        "the diagonal bridge wall stands beside " + start);
            }
            expect(helper, level.getBlockState(site.doorPos()).is(Blocks.DARK_OAK_DOOR), "the tower door faces the bridge");
        }
        helper.succeed();
    }

    // --- The arena (M7c) ----------------------------------------------------------------------

    public static void arenaTemplateMatchesTheSite(GameTestHelper helper) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        for (ArenaSite site : List.of(ArenaSite.ARCANUM, ArenaSite.IGNIS)) {
            StructureTemplate arena = helper.getLevel().getStructureManager().get(site.template()).orElseThrow();
            List<StructureTemplate.StructureBlockInfo> altars = arena.filterBlocks(BlockPos.ZERO, settings, ModBlocks.ARENA_ALTAR.get());
            expect(helper, altars.size() == 1 && site.origin().offset(altars.get(0).pos()).equals(site.altar()),
                    "the altar is not where the site says for " + site.school());
            StructureTemplate bridge = helper.getLevel().getStructureManager().get(site.bridge().template()).orElseThrow();
            expect(helper, bridge.getSize().getX() == site.bridge().length(), "the arena bridge is " + bridge.getSize().getX() + " long");
        }
        StructureTemplate arcanum = helper.getLevel().getStructureManager().get(ArenaSite.ARCANUM.template()).orElseThrow();
        expect(helper, arcanum.filterBlocks(BlockPos.ZERO, settings, Blocks.PURPUR_PILLAR).size() == 6 * ArenaSite.WALL_HEIGHT, "six pillars");
        StructureTemplate school = helper.getLevel().getStructureManager().get(SchoolSite.ARCANUM.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> vaults = school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.SCHOOL_VAULT.get());
        expect(helper, vaults.size() == 1 && SchoolSite.ARCANUM.origin().offset(vaults.get(0).pos()).equals(SchoolSite.ARCANUM.vaultPos()),
                "the vault is not in the basement where the site says");
        helper.succeed();
    }

    public static void arenaIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArenaSite site = ArenaSite.ARCANUM;

        ArenaService.place(level, site);

        expect(helper, level.getBlockState(site.altar()).is(ModBlocks.ARENA_ALTAR.get()), "the altar stands by the arch");
        for (BlockPos arch : site.arch()) {
            expect(helper, level.getBlockState(arch).isAir(), "the arch is open at " + arch);
        }
        expect(helper, level.getBlockState(site.center().offset(ArenaSite.FLOOR_RADIUS + 1, 3, 0)).isSolid(), "the arch has a lintel");
        expect(helper, level.getBlockState(site.center().offset(0, ArenaSite.WALL_HEIGHT, ArenaSite.FLOOR_RADIUS + 1)).isSolid(), "the wall is three high");
        expect(helper, level.getBlockState(site.center().offset(0, ArenaSite.WALL_HEIGHT + 1, ArenaSite.FLOOR_RADIUS + 1)).isAir(), "and no higher");
        BlockPos deck = site.bridge().templateOrigin().offset(site.bridge().length() / 2, 0, 2);
        expect(helper, level.getBlockState(deck).is(Blocks.PURPLE_CONCRETE), "the arena bridge's purple middle is at " + deck);
        helper.succeed();
    }

    public static void arenaBlocksAreProtectedLikeTheSchool(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        expect(helper, !SchoolSites.isProtected(helper.getLevel(), ArenaSite.ARCANUM.center(), player),
                "outside the Regnum the arena's coordinates are not protected");
        expect(helper, ArenaSite.ARCANUM.protects(ArenaSite.ARCANUM.altar()), "the altar is part of the arena");
        leave(player);
        helper.succeed();
    }

    // --- The vault (M7c) ----------------------------------------------------------------------

    public static void vaultOpensOncePerPlayer(GameTestHelper helper) {
        BlockPos vault = new BlockPos(3, 2, 6);
        helper.setBlock(vault, ModBlocks.SCHOOL_VAULT.get());
        ServerPlayer player = caster(helper);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(SchoolItems.SCHOOL_KEY_ARCANUM.get()));

        helper.useBlock(vault, player);

        expect(helper, player.getInventory().countItem(com.magicboom.item.ModItems.GOLD_SPELL_BOOK.get()) == 1, "the vault gives a gold spell book");
        int amethyst = player.getInventory().countItem(net.minecraft.world.item.Items.AMETHYST_SHARD);
        expect(helper, amethyst >= 4 && amethyst <= 8, "the vault gives 4 to 8 amethyst shards, gave " + amethyst);
        expect(helper, player.getInventory().countItem(SchoolItems.SCHOOL_KEY_ARCANUM.get()) == 1, "the key is kept");
        expect(helper, data(player).hasOpenedVault(SpellSchool.ARCANUM), "the opening is remembered");

        helper.useBlock(vault, player);

        expect(helper, player.getInventory().countItem(com.magicboom.item.ModItems.GOLD_SPELL_BOOK.get()) == 1, "a second opening gives nothing");
        leave(player);
        helper.succeed();
    }

    public static void vaultRefusesWithoutTheKey(GameTestHelper helper) {
        BlockPos vault = new BlockPos(3, 2, 6);
        helper.setBlock(vault, ModBlocks.SCHOOL_VAULT.get());
        ServerPlayer player = caster(helper);

        helper.useBlock(vault, player);

        expect(helper, player.getInventory().countItem(com.magicboom.item.ModItems.GOLD_SPELL_BOOK.get()) == 0, "no key, no loot");
        expect(helper, !data(player).hasOpenedVault(SpellSchool.ARCANUM), "nothing is remembered");
        leave(player);
        helper.succeed();
    }

    // --- The Thread Weaver (M7c) --------------------------------------------------------------

    public static void weaverBindsAndPulls(GameTestHelper helper) {
        com.magicboom.entity.ThreadWeaver weaver = helper.spawnWithNoFreeWill(ModEntities.THREAD_WEAVER.get(), 12.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        double before = player.distanceTo(weaver);

        expect(helper, weaver.bind(player), "the Weaver binds a player in reach, at " + player.distanceTo(weaver));

        expect(helper, player.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN)
                && player.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 9
                && player.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN).getDuration() <= 40,
                "the player is tied in place for 2 s");
        expect(helper, before - player.distanceTo(weaver) > 2.5, "the player is pulled 3 blocks closer, from " + before + " to " + player.distanceTo(weaver));
        leave(player);
        helper.succeed();
    }

    public static void weaverDoesNotBindFromAfar(GameTestHelper helper) {
        com.magicboom.entity.ThreadWeaver weaver = helper.spawnWithNoFreeWill(ModEntities.THREAD_WEAVER.get(), 1.5F, 2.0F, 1.5F);
        ServerPlayer player = caster(helper);
        player.teleportTo(player.getX() + 20.0, player.getY(), player.getZ());

        expect(helper, !weaver.bind(player), "a player more than 12 blocks away is out of reach");
        leave(player);
        helper.succeed();
    }

    public static void weaverHasEliteStatsAndCannotBeMoved(GameTestHelper helper) {
        com.magicboom.entity.ThreadWeaver weaver = helper.spawnWithNoFreeWill(ModEntities.THREAD_WEAVER.get(), 4.5F, 2.0F, 4.5F);
        expect(helper, weaver.getMaxHealth() == 30.0F, "the Weaver has 30 health");
        expect(helper, weaver.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) == 6.0, "and hits for 6");
        expect(helper, com.magicboom.spell.effect.Targets.isFixed(weaver), "spells cannot swap, polymorph, or confuse an elite");
        expect(helper, weaver.getType().is(SchoolSites.creatures(SpellSchool.ARCANUM)), "it is an Arcanum creature");
        helper.succeed();
    }

    public static void arcanumSpawnerKeepsItsMix(GameTestHelper helper) {
        SchoolSites.SpawnTable table = SchoolSites.spawnTable(SpellSchool.ARCANUM);
        expect(helper, table.pick(0.01, false).type() == ModEntities.THREAD_WEAVER.get(), "a 1% roll is a Weaver");
        expect(helper, table.pick(0.01, true).type() != ModEntities.THREAD_WEAVER.get(), "but never a second one");
        expect(helper, table.pick(0.06, false).type() == ModEntities.RUNE_CONSTRUCT.get(), "a 6% roll is a construct");
        expect(helper, table.pick(0.80, false).type() == ModEntities.MIRROR_WISP.get(), "an 80% roll is a wisp");
        expect(helper, table.pick(0.80, false).height() == 1 + 2, "a wisp still floats two blocks above the ground");
        helper.succeed();
    }

    public static void ignisSpawnerMakesItsCreatures(GameTestHelper helper) {
        SchoolSites.SpawnTable table = SchoolSites.spawnTable(SpellSchool.IGNIS);
        expect(helper, table.pick(0.01, false).type() == ModEntities.FLAME_WARDEN.get(), "a 1% roll is a Flame Warden");
        expect(helper, table.pick(0.01, true).type() != ModEntities.FLAME_WARDEN.get(), "but never a second one");
        expect(helper, table.pick(0.06, false).type() == ModEntities.CINDER_HOUND.get(), "a 6% roll is a Cinder Hound");
        expect(helper, table.pick(0.80, false).type() == ModEntities.EMBER_IMP.get(), "an 80% roll is an Ember Imp");
        expect(helper, table.pick(0.80, false).height() == 1 + 2, "the imp floats two blocks above the ground");
        expect(helper, SchoolSites.creatureTypes(SpellSchool.IGNIS).size() == 3
                        && ModEntities.EMBER_IMP.get().is(SchoolSites.creatures(SpellSchool.IGNIS))
                        && ModEntities.CINDER_HOUND.get().is(SchoolSites.creatures(SpellSchool.IGNIS))
                        && ModEntities.FLAME_WARDEN.get().is(SchoolSites.creatures(SpellSchool.IGNIS)),
                "all three are Ignis creatures");
        helper.succeed();
    }

    public static void flameWardenWavesFire(GameTestHelper helper) {
        com.magicboom.entity.FlameWarden warden = helper.spawnWithNoFreeWill(ModEntities.FLAME_WARDEN.get(), 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        expect(helper, warden.getMaxHealth() == 30.0F, "the Warden has 30 health");
        expect(helper, warden.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) == 6.0, "and hits for 6");
        expect(helper, com.magicboom.spell.effect.Targets.isFixed(warden), "spells cannot swap, polymorph, or confuse an elite");

        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            float before = player.getHealth();
            expect(helper, warden.flameWave() == 1, "the wave hits a player within 4 blocks");
            expect(helper, player.getHealth() == before - 4.0F, "for 4 damage, health " + player.getHealth());
            expect(helper, player.getRemainingFireTicks() >= 40, "and 3 s of fire, " + player.getRemainingFireTicks());

            player.teleportTo(player.getX() + 8.0, player.getY(), player.getZ());
            float after = player.getHealth();
            expect(helper, warden.flameWave() == 0 && player.getHealth() == after, "a player out of range is not hit");
            leave(player);
            helper.succeed();
        });
    }

    // --- Aetheron (M7c) -----------------------------------------------------------------------

    private static com.magicboom.entity.Aetheron aetheron(GameTestHelper helper, float x, float z) {
        return helper.spawnWithNoFreeWill(ModEntities.AETHERON.get(), x, 2.0F, z);
    }

    public static void aetheronHasBossStatsAndCannotBeMoved(GameTestHelper helper) {
        com.magicboom.entity.Aetheron boss = aetheron(helper, 8.5F, 6.5F);
        expect(helper, boss.getMaxHealth() == 200.0F, "Aetheron has 200 health");
        expect(helper, boss.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) == 7.0, "and hits for 7");
        expect(helper, com.magicboom.spell.effect.Targets.isBoss(boss), "he is a boss");
        expect(helper, boss.phase() == 1, "he starts in phase 1");
        helper.succeed();
    }

    public static void aetheronPhaseChangeIsInvulnerable(GameTestHelper helper) {
        com.magicboom.entity.Aetheron boss = aetheron(helper, 8.5F, 6.5F);
        ServerPlayer player = caster(helper);
        boss.setHealth(120.0F);

        boss.bossTick();

        expect(helper, boss.phase() == 2, "below 66% he enters phase 2, is in " + boss.phase());
        expect(helper, boss.changingPhase(), "the change takes a moment");
        expect(helper, !boss.hurt(helper.getLevel().damageSources().playerAttack(player), 5.0F) && boss.getHealth() == 120.0F,
                "he cannot be hurt while the phase changes");
        for (int i = 0; i < com.magicboom.entity.BossPhases.PHASE_CHANGE_TICKS; i++) {
            boss.bossTick();
        }
        expect(helper, !boss.changingPhase(), "after 2 s the change is over");
        expect(helper, boss.hurt(helper.getLevel().damageSources().playerAttack(player), 5.0F), "then he can be hurt again");
        leave(player);
        helper.succeed();
    }

    public static void aetheronMirrorReflectsSpellDamage(GameTestHelper helper) {
        com.magicboom.entity.Aetheron boss = aetheron(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            boss.useAbility(com.magicboom.entity.BossPhases.Ability.MIRROR);
            expect(helper, boss.mirroring(), "the mirror is up");
            float bossBefore = boss.getHealth();
            float playerBefore = player.getHealth();

            boolean took = boss.hurt(com.magicboom.spell.effect.SpellDamage.spell(helper.getLevel(), player, player), 6.0F);

            expect(helper, !took && boss.getHealth() == bossBefore, "the mirror turns spell damage away");
            expect(helper, player.getHealth() < playerBefore, "and sends it back to the caster");
            expect(helper, boss.hurt(helper.getLevel().damageSources().playerAttack(player), 3.0F), "melee still hurts him");
            leave(player);
            helper.succeed();
        });
    }

    public static void aetheronSwapTradesPlaces(GameTestHelper helper) {
        com.magicboom.entity.Aetheron boss = aetheron(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper);
        net.minecraft.world.phys.Vec3 bossBefore = boss.position();
        net.minecraft.world.phys.Vec3 playerBefore = player.position();

        boss.swapWith(player);

        expect(helper, player.position().distanceTo(bossBefore) < 0.5, "the player stands where Aetheron stood");
        expect(helper, boss.position().distanceTo(playerBefore) < 0.5, "Aetheron stands where the player stood");
        leave(player);
        helper.succeed();
    }

    public static void aetheronBarrageFiresFive(GameTestHelper helper) {
        com.magicboom.entity.Aetheron boss = aetheron(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper);

        boss.useAbility(com.magicboom.entity.BossPhases.Ability.BARRAGE);

        long bolts = helper.getLevel().getEntitiesOfClass(com.magicboom.entity.SpellProjectile.class, boss.getBoundingBox().inflate(4.0),
                bolt -> bolt.getOwner() == boss).size();
        expect(helper, bolts == 5, "the barrage fires five bolts, fired " + bolts);
        leave(player);
        helper.succeed();
    }

    public static void aetheronBossBarOnlyNearby(GameTestHelper helper) {
        com.magicboom.entity.Aetheron boss = aetheron(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper);

        boss.bossTick();
        expect(helper, boss.bossBarPlayers().contains(player), "a player near Aetheron sees his bar");
        player.teleportTo(player.getX() + 60.0, player.getY(), player.getZ());
        boss.bossTick();
        expect(helper, !boss.bossBarPlayers().contains(player), "a player far away does not");
        leave(player);
        helper.succeed();
    }

    // --- Creature toughness against books (owner tuning, 2026-12-01) ---------------------------

    public static void netheriteBoltKillsAWispInOneShot(GameTestHelper helper) {
        MirrorWisp wisp = helper.spawnWithNoFreeWill(ModEntities.MIRROR_WISP.get(), 5.5F, 3.2F, 6.5F);
        ServerPlayer player = caster(helper);
        MagicBoomGameTests.holdBook(player, "netherite");

        expect(helper, SpellCaster.castBook(player, net.minecraft.world.InteractionHand.MAIN_HAND) == CastResult.SUCCESS, "the book casts bolt");

        helper.runAfterDelay(15, () -> {
            expect(helper, !wisp.isAlive(), "one netherite bolt kills a Mirror Wisp, health left " + wisp.getHealth());
            leave(player);
            helper.succeed();
        });
    }

    public static void netheriteBoltKillsAConstructInTwoShots(GameTestHelper helper) {
        RuneConstruct construct = helper.spawnWithNoFreeWill(ModEntities.RUNE_CONSTRUCT.get(), 5.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        MagicBoomGameTests.holdBook(player, "netherite");

        SpellCaster.castBook(player, net.minecraft.world.InteractionHand.MAIN_HAND);

        helper.runAfterDelay(25, () -> {
            expect(helper, construct.isAlive(), "a Rune Construct survives one netherite bolt");
            expect(helper, SpellCaster.castBook(player, net.minecraft.world.InteractionHand.MAIN_HAND) == CastResult.SUCCESS, "the second bolt is cast");
            helper.runAfterDelay(15, () -> {
                expect(helper, !construct.isAlive(), "two netherite bolts kill it, health left " + construct.getHealth());
                leave(player);
                helper.succeed();
            });
        });
    }

    // --- Pyraxis, Ignis arena, and vaults (M8) -------------------------------------------------

    private static com.magicboom.entity.Pyraxis pyraxis(GameTestHelper helper, float x, float z) {
        return helper.spawnWithNoFreeWill(ModEntities.PYRAXIS.get(), x, 2.0F, z);
    }

    public static void pyraxisPhasesAndAbilities(GameTestHelper helper) {
        com.magicboom.entity.Pyraxis boss = pyraxis(helper, 7.5F, 6.5F);
        ServerPlayer player = caster(helper);
        expect(helper, boss.getMaxHealth() == 200.0F, "Pyraxis has 200 health");
        expect(helper, boss.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) == 7.0, "and hits for 7");
        expect(helper, com.magicboom.spell.effect.Targets.isBoss(boss), "he is a boss");
        expect(helper, boss.phase() == 1, "he starts in phase 1");

        boss.setHealth(120.0F);
        boss.bossTick();
        expect(helper, boss.phase() == 2 && boss.changingPhase(), "below 66% he enters phase 2 with immunity");
        expect(helper, !boss.hurt(helper.getLevel().damageSources().playerAttack(player), 5.0F) && boss.getHealth() == 120.0F,
                "he cannot be hurt while the phase changes");
        for (int i = 0; i < com.magicboom.entity.BossPhases.PHASE_CHANGE_TICKS; i++) {
            boss.bossTick();
        }
        expect(helper, !boss.changingPhase(), "after 2 s the change is over");

        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            player.teleportTo(boss.getX() + 2.0, boss.getY(), boss.getZ());
            float beforeNova = player.getHealth();
            boss.useAbility(com.magicboom.entity.BossPhases.IgnisAbility.FIRE_NOVA);
            expect(helper, player.getHealth() < beforeNova && player.isOnFire(), "Fire nova hurts and ignites nearby players");

            player.setHealth(player.getMaxHealth());
            player.clearFire();
            player.invulnerableTime = 0;
            boss.useAbility(com.magicboom.entity.BossPhases.IgnisAbility.FLAME_TRAIL);
            expect(helper, boss.trailing(), "Flame trail activates");
            player.teleportTo(boss.getX() + 0.5, boss.getY(), boss.getZ());
            for (int i = 0; i < 5; i++) {
                boss.bossTick();
            }
            expect(helper, player.getHealth() < player.getMaxHealth(), "Flame trail hurts a player close to Pyraxis");

            player.setHealth(player.getMaxHealth());
            player.clearFire();
            player.invulnerableTime = 0;
            boss.useAbility(com.magicboom.entity.BossPhases.IgnisAbility.METEOR_RAIN);
            expect(helper, player.getHealth() < player.getMaxHealth() && player.isOnFire(), "Meteor rain hurts and ignites players");
            leave(player);
            helper.succeed();
        });
    }

    public static void pyraxisVentsFromPhaseTwo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(7, 1, 7));
        com.magicboom.arena.ArenaSite standIn = new com.magicboom.arena.ArenaSite(
                SpellSchool.IGNIS, center, 18, com.magicboom.arena.ArenaSite.IGNIS.template(),
                com.magicboom.arena.ArenaSite.IGNIS.templateCenter(), com.magicboom.arena.ArenaSite.IGNIS.bridge(),
                net.minecraft.core.Direction.WEST);
        for (BlockPos spot : standIn.hazardSpots()) {
            level.setBlock(spot, net.minecraft.world.level.block.Blocks.BASALT.defaultBlockState(),
                    net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
        com.magicboom.entity.Pyraxis boss = pyraxis(helper, 7.5F, 7.5F);
        boss.setArena(standIn, center.above());
        boss.setHealth(120.0F);
        boss.bossTick();

        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(com.magicboom.block.ModBlocks.ARENA_VENT.get()),
                    "phase 2 opens a lava vent at " + spot);
        }

        ServerPlayer player = caster(helper);
        BlockPos vent = standIn.hazardSpots().get(0);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            player.teleportTo(vent.getX() + 0.5, vent.getY() + 1.0, vent.getZ() + 0.5);
            player.invulnerableTime = 0;
            float before = player.getHealth();
            com.magicboom.arena.ArenaService.eruptVents(level, standIn);
            expect(helper, player.getHealth() < before && player.getRemainingFireTicks() > 0,
                    "erupting vents burn players within 2 blocks (health " + player.getHealth() + "/" + before
                            + ", fire " + player.getRemainingFireTicks() + ")");

            com.magicboom.arena.ArenaService.reset(level, standIn);
            for (BlockPos spot : standIn.hazardSpots()) {
                expect(helper, level.getBlockState(spot).is(net.minecraft.world.level.block.Blocks.BASALT),
                        "resetting the Ignis arena restores basalt");
            }
            leave(player);
            helper.succeed();
        });
    }

    public static void ignisArenaSpawnsPyraxisAndCredits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(new BlockPos(7, 1, 7));
        com.magicboom.arena.ArenaSite standIn = new com.magicboom.arena.ArenaSite(
                SpellSchool.IGNIS, center, 18, com.magicboom.arena.ArenaSite.IGNIS.template(),
                com.magicboom.arena.ArenaSite.IGNIS.templateCenter(), com.magicboom.arena.ArenaSite.IGNIS.bridge(),
                net.minecraft.core.Direction.WEST);
        ServerPlayer player = caster(helper);
        player.teleportTo(center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5);

        long now = level.getGameTime();
        com.magicboom.arena.ArenaService.startBoss(level, standIn, now);
        com.magicboom.arena.ArenaService.tick(level, standIn, now + 1);

        List<com.magicboom.entity.Pyraxis> spawned = level.getEntitiesOfClass(com.magicboom.entity.Pyraxis.class, standIn.area(),
                boss -> com.magicboom.arena.ArenaService.belongsTo(boss, standIn));
        expect(helper, spawned.size() == 1, "starting the Ignis boss stage spawns Pyraxis");

        spawned.get(0).discard();
        com.magicboom.arena.ArenaService.tick(level, standIn, now + 2);
        expect(helper, PlayerDataStore.get(level, player.getUUID()).bossKills().contains(MagicBoom.id("pyraxis")),
                "clearing the Ignis arena records Pyraxis' kill");
        expect(helper, player.getInventory().countItem(SchoolItems.ARTIFACT_IGNIS.get()) == 1,
                "first clear awards the Ignis artifact");
        com.magicboom.arena.ArenaService.reset(level, standIn);
        leave(player);
        helper.succeed();
    }

    public static void vaultOpensOncePerSchool(GameTestHelper helper) {
        expect(helper, com.magicboom.block.SchoolVaultBlock.schoolAt(SchoolSite.ARCANUM.vaultPos()) == SpellSchool.ARCANUM,
                "Arcanum vault position maps to Arcanum");
        expect(helper, com.magicboom.block.SchoolVaultBlock.schoolAt(SchoolSite.IGNIS.vaultPos()) == SpellSchool.IGNIS,
                "Ignis vault position maps to Ignis");

        ServerPlayer player = caster(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(5, 2, 5));
        expect(helper, com.magicboom.block.SchoolVaultBlock.open(player, SpellSchool.IGNIS, pos),
                "Ignis vault opens the first time");
        expect(helper, !com.magicboom.block.SchoolVaultBlock.open(player, SpellSchool.IGNIS, pos),
                "Ignis vault does not open twice for the same player");
        expect(helper, com.magicboom.block.SchoolVaultBlock.open(player, SpellSchool.ARCANUM, pos),
                "Arcanum vault still opens independently");
        expect(helper, player.getInventory().countItem(com.magicboom.item.ModItems.GOLD_SPELL_BOOK.get()) == 2,
                "each vault gives a gold spell book");
        leave(player);
        helper.succeed();
    }
}
