package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.block.ModBlocks;
import com.magicboom.block.SchoolVaultBlock;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.BossPhases;
import com.magicboom.entity.DawnSentinel;
import com.magicboom.entity.LightWarden;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.RadiantMoth;
import com.magicboom.entity.Solara;
import com.magicboom.item.SchoolArtifacts;
import com.magicboom.item.SchoolItems;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.effect.AegisEffect;
import com.magicboom.spell.effect.LastStandEffect;
import com.magicboom.spell.effect.SanctuaryEffect;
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
 * GameTest bodies for the Lumen school (M8), on the {@code magicboom:empty} template: its eight
 * spells, quests, uniform, artifact, creatures, Lumenmach, arena, and vault. Run
 * {@code python tools/world_gametests.py} after adding one: it rewrites the loader classes that
 * declare them. The caster stands at helper (1.5, 2, 6.5) looking east (+X).
 */
public final class LumenGameTests {
    private LumenGameTests() {
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID());
    }

    private static QuestProgress lumen(ServerPlayer player) {
        return data(player).quest(SpellSchool.LUMEN);
    }

    private static boolean knows(ServerPlayer player, String spell) {
        return data(player).hasLearned(MagicBoom.id(spell));
    }

    // --- Spells -------------------------------------------------------------------------------

    public static void reflectRaisesAMirror(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "reflect");
        CastResult result = SpellCaster.castVerbal(player, "Recole");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ManaService.get(player).current() == 4.0, "Recole costs 6, mana " + ManaService.get(player).current());
        expect(helper, !player.getActiveEffects().isEmpty(), "the mirror is on the caster");
        leave(player);
        helper.succeed();
    }

    public static void nightEyeLetsTheCasterSee(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "night_eye");
        CastResult result = SpellCaster.castVerbal(player, "Oculus");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.hasEffect(MobEffects.NIGHT_VISION), "the caster sees in the dark");
        leave(player);
        helper.succeed();
    }

    public static void dispelStripsEveryEffect(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        cow.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.POISON, 200, 0));
        cow.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 3));
        ServerPlayer player = caster(helper, "dispel");
        CastResult result = SpellCaster.castVerbal(player, "Abigo");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, cow.getActiveEffects().isEmpty(), "every effect is gone");
        CastResult second = SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("dispel")).orElseThrow(), now(helper), 1.0, 1.0);
        expect(helper, second == CastResult.NO_TARGET, "a target with no effect is a miss, got " + second);
        leave(player);
        helper.succeed();
    }

    public static void aegisMakesTheCasterImmune(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "aegis");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            Spell longer = changed("aegis", json -> json.addProperty("duration_ticks", 200));
            CastResult result = SpellCaster.applySpell(player, longer, now(helper), 1.0, 1.0);
            expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
            expect(helper, AegisEffect.active(player), "the immunity is on");
            float health = player.getHealth();
            player.hurt(helper.getLevel().damageSources().generic(), 6.0F);
            expect(helper, player.getHealth() == health, "no damage gets through, health " + player.getHealth());
            leave(player);
            helper.succeed();
        });
    }

    public static void sanctuaryPushesHostilesOut(GameTestHelper helper) {
        net.minecraft.world.entity.monster.Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "sanctuary");
        double before = zombie.distanceTo(player);
        CastResult result = SpellCaster.castVerbal(player, "Templum");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, SanctuaryEffect.covers(helper.getLevel(), player.blockPosition()), "the caster stands in the sanctuary");
        helper.runAfterDelay(12, () -> {
            expect(helper, zombie.distanceTo(player) > before + 0.5, "the zombie is pushed out, " + before + " to " + zombie.distanceTo(player));
            leave(player);
            helper.succeed();
        });
    }

    public static void lastStandSavesFromADeathBlow(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "last_stand");
        CastResult result = SpellCaster.castVerbal(player, "Asto");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, LastStandEffect.armed(player), "the stand is armed");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            player.hurt(helper.getLevel().damageSources().generic(), 100.0F);
            expect(helper, player.isAlive() && player.getHealth() == 1.0F, "the blow leaves 1 health, health " + player.getHealth());
            expect(helper, !LastStandEffect.armed(player), "and the stand is spent");
            leave(player);
            helper.succeed();
        });
    }

    // --- Quests -------------------------------------------------------------------------------

    private static SchoolMasterEntity lumenMaster(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(ModEntities.MASTER_LUMEN.get(), 3.5F, 2.0F, 6.5F);
    }

    public static void lumenEntryFromGreetingToTurnIn(GameTestHelper helper) {
        SchoolMasterEntity master = lumenMaster(helper);
        ServerPlayer player = caster(helper);
        MasterService.interact(player, master);
        expect(helper, lumen(player).stage() == QuestStage.ENTRY, "meeting the master starts the Lumen Trial of Entry");
        MasterService.choose(player, master.getId(), MasterDialogue.CONTINUE);
        for (int i = 0; i < 6; i++) {
            RadiantMoth moth = helper.spawnWithNoFreeWill(ModEntities.RADIANT_MOTH.get(), 8.5F, 2.0F, 8.5F);
            moth.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        }
        expect(helper, lumen(player).kills() == 6, "enough kills should count, counted " + lumen(player).kills());
        player.getInventory().add(new ItemStack(SchoolItems.LIGHT_SHARD.get(), 9));
        expect(helper, MasterService.ready(player, SpellSchool.LUMEN), "enough kills and four shards are enough");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);
        expect(helper, lumen(player).equals(new QuestProgress(QuestStage.KNOWLEDGE, 0, 0)), "the Lumen Trial of Knowledge begins");
        expect(helper, player.getInventory().countItem(SchoolItems.LIGHT_SHARD.get()) == 1, "exactly four shards are taken");
        expect(helper, player.getInventory().countItem(SchoolItems.LUMEN_HOOD.get()) == 1, "the hood is the reward");
        for (String spell : List.of("ward", "mend", "cleanse")) {
            expect(helper, knows(player, spell), "the Lumen Trial of Entry teaches " + spell);
        }
        expect(helper, !knows(player, "reflect"), "the second group is not taught yet");
        leave(player);
        helper.succeed();
    }

    public static void lumenKnowledgeCountsCustodia(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "ward");
        Spell ward = SpellRegistry.INSTANCE.get(MagicBoom.id("ward")).orElseThrow();
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.LUMEN, new QuestProgress(QuestStage.ENTRY, 0, 0));
        SpellCaster.applySpell(player, ward, now(helper), 1.0, 1.0);
        expect(helper, lumen(player).casts() == 0, "casts do not count during the Trial of Entry");
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.LUMEN, new QuestProgress(QuestStage.KNOWLEDGE, 0, 0));
        SpellCaster.applySpell(player, ward, now(helper), 1.0, 1.0);
        expect(helper, lumen(player).casts() == 0, "a cast made the wrong way does not count");
        player.setHealth(player.getMaxHealth() - 4.0F);
        SpellCaster.applySpell(player, ward, now(helper), 1.0, 1.0);
        expect(helper, lumen(player).casts() == 1, "Custodia counts for the Lumen Trial of Knowledge, counted " + lumen(player).casts());
        leave(player);
        helper.succeed();
    }

    public static void lumenMasteryNeedsSolara(GameTestHelper helper) {
        SchoolMasterEntity master = lumenMaster(helper);
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.LUMEN, new QuestProgress(QuestStage.MASTERY, 0, 0, 8));
        expect(helper, !MasterService.ready(player, SpellSchool.LUMEN), "the Lumen Trial of Mastery needs Solara's defeat");
        PlayerDataStore.addBossKill(player.serverLevel(), player.getUUID(), MagicBoom.id("solara"));
        expect(helper, MasterService.ready(player, SpellSchool.LUMEN), "Solara's defeat makes the trial ready");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);
        expect(helper, lumen(player).stage() == QuestStage.MASTERED, "the Lumen school is mastered, was " + lumen(player).stage());
        expect(helper, player.getInventory().countItem(SchoolItems.LUMEN_LEGGINGS.get()) == 1, "the leggings are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.LUMEN_BOOTS.get()) == 1, "the boots are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.SCHOOL_KEY_LUMEN.get()) == 1, "the Lumen key is a reward");
        for (String spell : List.of("aegis", "sanctuary", "last_stand")) {
            expect(helper, knows(player, spell), "the Lumen Trial of Mastery teaches " + spell);
        }
        leave(player);
        helper.succeed();
    }

    // --- Uniform and artifact -----------------------------------------------------------------

    private static void wearLumen(ServerPlayer player, int pieces) {
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < pieces; i++) {
            Item piece = SchoolItems.LUMEN_UNIFORM_PIECES.get(i).get();
            player.setItemSlot(slots.get(i), new ItemStack(piece));
        }
    }

    public static void lumenUniformRaisesHealingAndRegeneratesOutOfCombat(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        Spell mend = SpellRegistry.INSTANCE.get(MagicBoom.id("mend")).orElseThrow();
        player.setHealth(2.0F);
        SpellCaster.applySpell(player, mend, now(helper), 1.0, 1.0);
        float plain = player.getHealth() - 2.0F;
        player.setHealth(2.0F);
        player.tickCount = 1000;
        wearLumen(player, 4);
        helper.runAfterDelay(21, () -> {
            expect(helper, player.hasEffect(MobEffects.REGENERATION), "the full set regenerates its wearer out of combat");
            player.removeEffect(MobEffects.REGENERATION);
            player.setHealth(2.0F);
            SpellCaster.applySpell(player, mend, now(helper), 1.0, 1.0);
            float dressed = player.getHealth() - 2.0F;
            expect(helper, Math.abs(plain - 4.0F) < 0.001F, "a bare caster heals 4, healed " + plain);
            expect(helper, Math.abs(dressed - 4.32F) < 0.001F, "four Lumen pieces raise the healing 8%, healed " + dressed);
            leave(player);
            helper.succeed();
        });
    }

    public static void lumenArtifactRaisesHealingOnlyWhileCarried(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        Spell mend = SpellRegistry.INSTANCE.get(MagicBoom.id("mend")).orElseThrow();
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(SchoolItems.ARTIFACT_LUMEN.get()));
        player.setHealth(2.0F);
        SpellCaster.applySpell(player, mend, now(helper), 1.0, 1.0);
        expect(helper, Math.abs(player.getHealth() - 6.8F) < 0.001F, "the carrier heals 4.8, health " + player.getHealth());
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        player.setHealth(2.0F);
        SpellCaster.applySpell(player, mend, now(helper), 1.0, 1.0);
        expect(helper, Math.abs(player.getHealth() - 6.0F) < 0.001F, "without the artifact it heals 4, health " + player.getHealth());
        leave(player);
        helper.succeed();
    }

    // --- Creatures ----------------------------------------------------------------------------

    public static void lumenSpawnerMakesItsCreatures(GameTestHelper helper) {
        SchoolSites.SpawnTable table = SchoolSites.spawnTable(SpellSchool.LUMEN);
        expect(helper, table.pick(0.01, false).type() == ModEntities.LIGHT_WARDEN.get(), "a 1% roll is a Light Warden");
        expect(helper, table.pick(0.01, true).type() != ModEntities.LIGHT_WARDEN.get(), "but never a second one");
        expect(helper, table.pick(0.06, false).type() == ModEntities.RADIANT_MOTH.get(), "a 6% roll is a Radiant Moth");
        expect(helper, table.pick(0.80, false).type() == ModEntities.DAWN_SENTINEL.get(), "an 80% roll is a Dawn Sentinel");
        expect(helper, SchoolSites.creatureTypes(SpellSchool.LUMEN).size() == 3
                        && ModEntities.RADIANT_MOTH.get().is(SchoolSites.creatures(SpellSchool.LUMEN))
                        && ModEntities.DAWN_SENTINEL.get().is(SchoolSites.creatures(SpellSchool.LUMEN))
                        && ModEntities.LIGHT_WARDEN.get().is(SchoolSites.creatures(SpellSchool.LUMEN)),
                "all three are Lumen creatures");
        helper.succeed();
    }

    public static void lightWardenPulsesLight(GameTestHelper helper) {
        LightWarden warden = helper.spawnWithNoFreeWill(ModEntities.LIGHT_WARDEN.get(), 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        expect(helper, warden.getMaxHealth() == 30.0F, "the Warden has 30 health");
        expect(helper, warden.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6.0, "and hits for 6");
        expect(helper, com.magicboom.spell.effect.Targets.isFixed(warden), "spells cannot swap, polymorph, or confuse an elite");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            float before = player.getHealth();
            expect(helper, warden.radiantPulse() == 1, "the pulse hits a player within 5 blocks");
            expect(helper, player.getHealth() == before - 4.0F, "for 4 damage, health " + player.getHealth() + " of " + before);
            expect(helper, player.hasEffect(MobEffects.BLINDNESS), "and dazzles them");
            player.teleportTo(player.getX() + 9.0, player.getY(), player.getZ());
            player.invulnerableTime = 0;
            float after = player.getHealth();
            expect(helper, warden.radiantPulse() == 0 && player.getHealth() == after, "a player out of range is not hit");
            leave(player);
            helper.succeed();
        });
    }

    public static void lumenCreaturesHaveTheirStats(GameTestHelper helper) {
        RadiantMoth moth = helper.spawnWithNoFreeWill(ModEntities.RADIANT_MOTH.get(), 4.5F, 3.0F, 6.5F);
        expect(helper, moth.getMaxHealth() == 10.0F && moth.isNoGravity(), "a Radiant Moth has 10 health and flies");
        DawnSentinel sentinel = helper.spawnWithNoFreeWill(ModEntities.DAWN_SENTINEL.get(), 6.5F, 2.0F, 6.5F);
        expect(helper, sentinel.getMaxHealth() == 18.0F && sentinel.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4.0,
                "a Dawn Sentinel has 18 health and hits for 4");
        helper.succeed();
    }

    // --- Solara and the arena -------------------------------------------------------------------

    private static ArenaSite standIn(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(new BlockPos(7, 1, 7));
        return new ArenaSite(SpellSchool.LUMEN, center, 18, ArenaSite.LUMEN.template(),
                ArenaSite.LUMEN.templateCenter(), ArenaSite.LUMEN.bridge(), Direction.EAST);
    }

    public static void solaraPhasesAndAbilities(GameTestHelper helper) {
        Solara boss = helper.spawnWithNoFreeWill(ModEntities.SOLARA.get(), 7.5F, 2.0F, 6.5F);
        // An arena of his own, so her abilities only reach this test's player and not the mock
        // players of the tests running beside it.
        ArenaSite arena = standIn(helper);
        boss.setArena(arena, arena.center().above());
        ServerPlayer player = caster(helper);
        expect(helper, boss.getMaxHealth() == 200.0F, "Solara has 200 health");
        expect(helper, boss.getAttributeValue(Attributes.ATTACK_DAMAGE) == 7.0, "and hits for 7");
        expect(helper, com.magicboom.spell.effect.Targets.isBoss(boss), "she is a boss");
        boss.setHealth(120.0F);
        boss.bossTick();
        expect(helper, boss.phase() == 2 && boss.changingPhase(), "below 66% she enters phase 2 with immunity");
        for (int i = 0; i < BossPhases.PHASE_CHANGE_TICKS; i++) {
            boss.bossTick();
        }
        expect(helper, !boss.changingPhase(), "after 2 s the change is over");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            player.teleportTo(boss.getX() + 4.0, boss.getY(), boss.getZ());
            float before = player.getHealth();
            boss.useAbility(BossPhases.LumenAbility.LIGHT_SPEARS);
            expect(helper, player.getHealth() == before - 5.0F, "Light spears hurt for 5, health " + player.getHealth());
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            boss.setHealth(100.0F);
            boss.useAbility(BossPhases.LumenAbility.HEALING_PULSE);
            expect(helper, boss.getHealth() == 110.0F, "Healing pulse mends 10, health " + boss.getHealth());
            boss.useAbility(BossPhases.LumenAbility.BLINDING_FLASH);
            expect(helper, player.getHealth() == player.getMaxHealth() - 2.0F && player.hasEffect(MobEffects.BLINDNESS),
                    "Blinding flash hurts for 2 and blinds, health " + player.getHealth());
            leave(player);
            helper.succeed();
        });
    }

    public static void solaraOpensFlashLampsFromPhaseTwo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArenaSite standIn = standIn(helper);
        for (BlockPos spot : standIn.hazardSpots()) {
            level.setBlock(spot, Blocks.CALCITE.defaultBlockState(), Block.UPDATE_ALL);
        }
        Solara boss = helper.spawnWithNoFreeWill(ModEntities.SOLARA.get(), 7.5F, 2.0F, 7.5F);
        boss.setArena(standIn, standIn.center().above());
        boss.setHealth(120.0F);
        boss.bossTick();
        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(ModBlocks.ARENA_FLASH.get()), "phase 2 lights a flash lamp at " + spot);
        }
        ServerPlayer player = caster(helper);
        BlockPos lamp = standIn.hazardSpots().get(0);
        player.teleportTo(lamp.getX() + 0.5, lamp.getY() + 1.0, lamp.getZ() + 1.5);
        expect(helper, ArenaService.flash(level, standIn) >= 1, "a lamp blinds a player standing by it");
        expect(helper, player.hasEffect(MobEffects.BLINDNESS), "the player is blind");
        ArenaService.reset(level, standIn);
        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(Blocks.CALCITE), "resetting the Lumen arena restores calcite");
        }
        leave(player);
        helper.succeed();
    }

    public static void lumenArenaSpawnsSolaraAndCredits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArenaSite standIn = standIn(helper);
        BlockPos center = standIn.center();
        ServerPlayer player = caster(helper);
        player.teleportTo(center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5);
        long now = level.getGameTime();
        ArenaService.startBoss(level, standIn, now);
        ArenaService.tick(level, standIn, now + 1);
        List<Solara> spawned = level.getEntitiesOfClass(Solara.class, standIn.area(), boss -> ArenaService.belongsTo(boss, standIn));
        expect(helper, spawned.size() == 1, "starting the Lumen boss stage spawns Solara");
        spawned.get(0).discard();
        ArenaService.tick(level, standIn, now + 2);
        expect(helper, PlayerDataStore.get(level, player.getUUID()).bossKills().contains(MagicBoom.id("solara")),
                "clearing the Lumen arena records Solara's kill");
        expect(helper, player.getInventory().countItem(SchoolItems.ARTIFACT_LUMEN.get()) == 1, "first clear awards the Lumen artifact");
        ArenaService.reset(level, standIn);
        leave(player);
        helper.succeed();
    }

    // --- Templates and placement ----------------------------------------------------------------

    public static void lumenTemplatesMatchTheSites(GameTestHelper helper) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        SchoolSite site = SchoolSite.LUMEN;
        StructureTemplate school = helper.getLevel().getStructureManager().get(site.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> markers = school.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK);
        BlockPos chamber = site.templateCenter().above(SchoolSite.MASTER_LEVEL * SchoolSite.LEVEL_HEIGHT + 1);
        expect(helper, markers.size() == 1 && markers.get(0).pos().equals(chamber)
                        && SchoolSite.masterMarker(SpellSchool.LUMEN).equals(markers.get(0).nbt().getString("metadata")),
                "the master's marker is not in the master's chamber");
        expect(helper, school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.QUEST_BOARD.get()).size() == 1, "one quest board");
        expect(helper, school.filterBlocks(BlockPos.ZERO, settings, Blocks.BEACON).size() == 1, "one beacon on the roof");
        List<StructureTemplate.StructureBlockInfo> vaults = school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.SCHOOL_VAULT.get());
        expect(helper, vaults.size() == 1 && site.origin().offset(vaults.get(0).pos()).equals(site.vaultPos()),
                "the vault is not in the basement where the site says");
        ArenaSite arenaSite = ArenaSite.LUMEN;
        StructureTemplate arena = helper.getLevel().getStructureManager().get(arenaSite.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> altars = arena.filterBlocks(BlockPos.ZERO, settings, ModBlocks.ARENA_ALTAR.get());
        expect(helper, altars.size() == 1 && arenaSite.origin().offset(altars.get(0).pos()).equals(arenaSite.altar()),
                "the altar is not where the site says");
        StructureTemplate arenaBridge = helper.getLevel().getStructureManager().get(arenaSite.bridge().template()).orElseThrow();
        expect(helper, arenaBridge.getSize().getX() == arenaSite.bridge().length(), "the arena bridge is " + arenaBridge.getSize().getX() + " long");
        helper.succeed();
    }

    public static void lumenIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SchoolSite site = SchoolSite.LUMEN;
        SchoolSites.place(level, site);
        BlockPos board = site.masterSpot().offset(1, 0, -SchoolSite.TOWER_HALF + 1);
        expect(helper, level.getBlockState(board).is(ModBlocks.QUEST_BOARD.get()), "the quest board stands in the master's chamber");
        expect(helper, level.getBlockState(site.masterSpot()).isAir(), "the master's marker is cleared");
        expect(helper, level.getBlockState(site.doorPos()).is(Blocks.BIRCH_DOOR), "the tower door faces south");
        ArenaSite arena = ArenaSite.LUMEN;
        ArenaService.place(level, arena);
        expect(helper, level.getBlockState(arena.altar()).is(ModBlocks.ARENA_ALTAR.get()), "the altar stands by the arch");
        for (BlockPos arch : arena.arch()) {
            expect(helper, level.getBlockState(arch).isAir(), "the arch is open at " + arch);
        }
        helper.succeed();
    }

    public static void lumenVaultOpensOncePerPlayer(GameTestHelper helper) {
        expect(helper, SchoolVaultBlock.schoolAt(SchoolSite.LUMEN.vaultPos()) == SpellSchool.LUMEN, "the Lumen vault position maps to Lumen");
        ServerPlayer player = caster(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(5, 2, 5));
        expect(helper, SchoolVaultBlock.open(player, SpellSchool.LUMEN, pos), "the Lumen vault opens the first time");
        expect(helper, !SchoolVaultBlock.open(player, SpellSchool.LUMEN, pos), "and not twice for the same player");
        expect(helper, player.getInventory().countItem(com.magicboom.item.ModItems.GOLD_SPELL_BOOK.get()) == 1, "it gives a gold spell book");
        leave(player);
        helper.succeed();
    }
}
