package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.block.ModBlocks;
import com.magicboom.block.SchoolVaultBlock;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.BossPhases;
import com.magicboom.entity.GaleWisp;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.TempestHerald;
import com.magicboom.entity.Zephyros;
import com.magicboom.item.SchoolArtifacts;
import com.magicboom.item.SchoolItems;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.effect.WaterWalkEffect;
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
 * GameTest bodies for the Aer school (M8), on the {@code magicboom:empty} template: its eight
 * spells, quests, uniform, artifact, creatures, Aermach, arena, and vault. Run
 * {@code python tools/world_gametests.py} after adding one: it rewrites the loader classes that
 * declare them. The caster stands at helper (1.5, 2, 6.5) looking east (+X).
 */
public final class AerGameTests {
    private AerGameTests() {
    }

    private static PlayerData data(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID());
    }

    private static QuestProgress aer(ServerPlayer player) {
        return data(player).quest(SpellSchool.AER);
    }

    private static boolean knows(ServerPlayer player, String spell) {
        return data(player).hasLearned(MagicBoom.id(spell));
    }

    // --- Spells -------------------------------------------------------------------------------

    public static void featherSlowsTheFall(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "feather");
        CastResult result = SpellCaster.castVerbal(player, "Penna");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.hasEffect(MobEffects.SLOW_FALLING), "the caster falls slowly");
        expect(helper, ManaService.get(player).current() == 7.0, "Penna costs 3, mana " + ManaService.get(player).current());
        leave(player);
        helper.succeed();
    }

    public static void frostHurtsAndSlows(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "frost");
        CastResult result = SpellCaster.castVerbal(player, "Pruina");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        helper.runAfterDelay(10, () -> {
            expect(helper, cow.getHealth() == 6.0F, "the bolt does 4, health " + cow.getHealth());
            expect(helper, cow.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and slows");
            leave(player);
            helper.succeed();
        });
    }

    public static void telekinesisDrawsCreaturesToTheCaster(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 7.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "telekinesis");
        CastResult result = SpellCaster.castVerbal(player, "Telekinesis");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, cow.getDeltaMovement().x < -0.3, "the cow is drawn toward the caster, dx " + cow.getDeltaMovement().x);
        leave(player);
        helper.succeed();
    }

    public static void telekinesisWithNothingAheadStillCasts(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "telekinesis");
        CastResult result = SpellCaster.castVerbal(player, "Telekinesis");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ManaService.get(player).current() < 10.0, "an empty area spell is still paid for");
        leave(player);
        helper.succeed();
    }

    public static void dashHurlsTheCasterForward(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "dash");
        CastResult result = SpellCaster.castVerbal(player, "Lineola");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.getDeltaMovement().x > 1.0, "the caster is thrown east, dx " + player.getDeltaMovement().x);
        leave(player);
        helper.succeed();
    }

    public static void waterWalkHoldsTheCasterOnTheSurface(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "water_walk");
        CastResult result = SpellCaster.castVerbal(player, "Ambula");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, WaterWalkEffect.active(player), "the walk is on");
        BlockPos below = player.blockPosition().below();
        helper.getLevel().setBlockAndUpdate(below, Blocks.WATER.defaultBlockState());
        WaterWalkEffect.hold(player);
        double top = below.getY() + helper.getLevel().getFluidState(below).getHeight(helper.getLevel(), below);
        expect(helper, Math.abs(player.getY() - top) < 0.01 && player.onGround(), "the caster stands on the water, y " + player.getY() + " top " + top);
        helper.getLevel().setBlockAndUpdate(below, Blocks.STONE.defaultBlockState());
        leave(player);
        helper.succeed();
    }

    public static void whirlwindHurtsAndLifts(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 3.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "whirlwind");
        float health = player.getHealth();
        CastResult result = SpellCaster.castVerbal(player, "Turbo");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, cow.getHealth() == 2.0F, "the cow should lose 8, health " + cow.getHealth());
        expect(helper, cow.getDeltaMovement().y > 0.5, "and be lifted, dy " + cow.getDeltaMovement().y);
        expect(helper, player.getHealth() == health, "the caster is never hit");
        leave(player);
        helper.succeed();
    }

    public static void whirlwindWithNobodyInRangeStillCasts(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "whirlwind");
        CastResult result = SpellCaster.castVerbal(player, "Turbo");
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ManaService.get(player).current() < 10.0, "an empty area spell is still paid for");
        leave(player);
        helper.succeed();
    }

    // --- Quests -------------------------------------------------------------------------------

    private static SchoolMasterEntity aerMaster(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(ModEntities.MASTER_AER.get(), 3.5F, 2.0F, 6.5F);
    }

    public static void aerEntryFromGreetingToTurnIn(GameTestHelper helper) {
        SchoolMasterEntity master = aerMaster(helper);
        ServerPlayer player = caster(helper);
        MasterService.interact(player, master);
        expect(helper, aer(player).stage() == QuestStage.ENTRY, "meeting the master starts the Aer Trial of Entry");
        MasterService.choose(player, master.getId(), MasterDialogue.CONTINUE);
        for (int i = 0; i < 14; i++) {
            GaleWisp wisp = helper.spawnWithNoFreeWill(ModEntities.GALE_WISP.get(), 8.5F, 2.0F, 8.5F);
            wisp.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        }
        expect(helper, aer(player).kills() == 14, "enough kills should count, counted " + aer(player).kills());
        player.getInventory().add(new ItemStack(SchoolItems.STORM_FEATHER.get(), 4));
        expect(helper, MasterService.ready(player, SpellSchool.AER), "enough kills and four feathers are enough");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);
        expect(helper, aer(player).equals(new QuestProgress(QuestStage.KNOWLEDGE, 0, 0)), "the Aer Trial of Knowledge begins");
        expect(helper, player.getInventory().countItem(SchoolItems.STORM_FEATHER.get()) == 1, "exactly four feathers are taken");
        expect(helper, player.getInventory().countItem(SchoolItems.AER_HOOD.get()) == 1, "the hood is the reward");
        for (String spell : List.of("force_push", "levitate", "feather")) {
            expect(helper, knows(player, spell), "the Aer Trial of Entry teaches " + spell);
        }
        expect(helper, !knows(player, "frost"), "the second group is not taught yet");
        leave(player);
        helper.succeed();
    }

    public static void aerKnowledgeCountsImpelle(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "force_push");
        helper.spawnWithNoFreeWill(EntityType.COW, 6.5F, 2.0F, 6.5F);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.AER, new QuestProgress(QuestStage.ENTRY, 0, 0));
        SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("force_push")).orElseThrow(), now(helper), 1.0, 1.0);
        expect(helper, aer(player).casts() == 0, "casts do not count during the Trial of Entry");
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.AER, new QuestProgress(QuestStage.KNOWLEDGE, 0, 0));
        player.setOnGround(true);
        SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("force_push")).orElseThrow(), now(helper), 1.0, 1.0);
        expect(helper, aer(player).casts() == 0, "a cast made the wrong way does not count");
        player.setOnGround(false);
        SpellCaster.applySpell(player, SpellRegistry.INSTANCE.get(MagicBoom.id("force_push")).orElseThrow(), now(helper), 1.0, 1.0);
        expect(helper, aer(player).casts() == 1, "Impelle counts for the Aer Trial of Knowledge, counted " + aer(player).casts());
        leave(player);
        helper.succeed();
    }

    public static void aerMasteryNeedsZephyros(GameTestHelper helper) {
        SchoolMasterEntity master = aerMaster(helper);
        ServerPlayer player = caster(helper);
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.AER, new QuestProgress(QuestStage.MASTERY, 0, 0, 5));
        expect(helper, !MasterService.ready(player, SpellSchool.AER), "the Aer Trial of Mastery needs Zephyros's defeat");
        PlayerDataStore.addBossKill(player.serverLevel(), player.getUUID(), MagicBoom.id("zephyros"));
        expect(helper, MasterService.ready(player, SpellSchool.AER), "Zephyros's defeat makes the trial ready");
        MasterService.interact(player, master);
        MasterService.choose(player, master.getId(), MasterDialogue.TURN_IN);
        expect(helper, aer(player).stage() == QuestStage.MASTERED, "the Aer school is mastered, was " + aer(player).stage());
        expect(helper, player.getInventory().countItem(SchoolItems.AER_LEGGINGS.get()) == 1, "the leggings are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.AER_BOOTS.get()) == 1, "the boots are a reward");
        expect(helper, player.getInventory().countItem(SchoolItems.SCHOOL_KEY_AER.get()) == 1, "the Aer key is a reward");
        for (String spell : List.of("water_walk", "whirlwind")) {
            expect(helper, knows(player, spell), "the Aer Trial of Mastery teaches " + spell);
        }
        leave(player);
        helper.succeed();
    }

    // --- Uniform and artifact -----------------------------------------------------------------

    private static void wearAer(ServerPlayer player, int pieces) {
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (int i = 0; i < pieces; i++) {
            Item piece = SchoolItems.AER_UNIFORM_PIECES.get(i).get();
            player.setItemSlot(slots.get(i), new ItemStack(piece));
        }
    }

    public static void aerUniformRaisesAerPowerAndGivesSlowFalling(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "whirlwind");
        Spell whirlwind = SpellRegistry.INSTANCE.get(MagicBoom.id("whirlwind")).orElseThrow();
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 3.5F, 2.0F, 6.5F);
        SpellCaster.applySpell(player, whirlwind, now(helper), 1.0, 1.0);
        float plainLoss = 10.0F - cow.getHealth();
        // The whirlwind lifts the cow; keep it afloat and still so it is not hurt by the fall.
        cow.setNoGravity(true);
        cow.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        cow.setHealth(10.0F);
        wearAer(player, 4);
        helper.runAfterDelay(21, () -> {
            SpellCaster.applySpell(player, whirlwind, now(helper), 1.0, 1.0);
            float dressedLoss = 10.0F - cow.getHealth();
            expect(helper, Math.abs(plainLoss - 8.0F) < 0.001F, "a bare caster deals 8, dealt " + plainLoss);
            expect(helper, Math.abs(dressedLoss - 8.64F) < 0.001F, "four Aer pieces raise the power 8%, dealt " + dressedLoss);
            expect(helper, player.hasEffect(MobEffects.SLOW_FALLING), "the full set keeps slow falling on");
            leave(player);
            helper.succeed();
        });
    }

    public static void aerArtifactStopsFallDamageOnlyWhileCarried(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        // A few ticks of margin: the player's own spawn protection can end a tick late.
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS + 5, () -> {
            // Another test's mock player may have left an artifact in the hotbar.
            player.getInventory().clearContent();
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(SchoolItems.ARTIFACT_AER.get()));
            float health = player.getHealth();
            player.hurt(helper.getLevel().damageSources().fall(), 4.0F);
            expect(helper, player.getHealth() == health, "the carrier takes no fall damage, health " + player.getHealth());
            player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            player.invulnerableTime = 0;
            player.hurt(helper.getLevel().damageSources().fall(), 4.0F);
            expect(helper, player.getHealth() < health, "without the artifact the fall hurts");
            leave(player);
            helper.succeed();
        });
    }

    // --- Creatures ----------------------------------------------------------------------------

    public static void aerSpawnerMakesItsCreatures(GameTestHelper helper) {
        SchoolSites.SpawnTable table = SchoolSites.spawnTable(SpellSchool.AER);
        expect(helper, table.pick(0.01, false).type() == ModEntities.TEMPEST_HERALD.get(), "a 1% roll is a Tempest Herald");
        expect(helper, table.pick(0.01, true).type() != ModEntities.TEMPEST_HERALD.get(), "but never a second one");
        expect(helper, table.pick(0.06, false).type() == ModEntities.GALE_WISP.get(), "a 6% roll is a Gale Wisp");
        expect(helper, table.pick(0.80, false).type() == ModEntities.STORM_FALCON.get(), "an 80% roll is a Storm Falcon");
        expect(helper, SchoolSites.creatureTypes(SpellSchool.AER).size() == 3
                        && ModEntities.GALE_WISP.get().is(SchoolSites.creatures(SpellSchool.AER))
                        && ModEntities.STORM_FALCON.get().is(SchoolSites.creatures(SpellSchool.AER))
                        && ModEntities.TEMPEST_HERALD.get().is(SchoolSites.creatures(SpellSchool.AER)),
                "all three are Aer creatures");
        helper.succeed();
    }

    public static void tempestHeraldRingsTheGround(GameTestHelper helper) {
        TempestHerald herald = helper.spawnWithNoFreeWill(ModEntities.TEMPEST_HERALD.get(), 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        expect(helper, herald.getMaxHealth() == 30.0F, "the Herald has 30 health");
        expect(helper, herald.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6.0, "and hits for 6");
        expect(helper, com.magicboom.spell.effect.Targets.isFixed(herald), "spells cannot swap, polymorph, or confuse an elite");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            float before = player.getHealth();
            expect(helper, herald.gustRing() == 1, "the ring hits a player within 5 blocks");
            expect(helper, player.getHealth() == before - 4.0F, "for 4 damage, health " + player.getHealth() + " of " + before);
            expect(helper, player.getDeltaMovement().x < -0.5 || player.getDeltaMovement().x > 0.5, "and throws them back");
            player.teleportTo(player.getX() + 9.0, player.getY(), player.getZ());
            player.invulnerableTime = 0;
            float after = player.getHealth();
            expect(helper, herald.gustRing() == 0 && player.getHealth() == after, "a player out of range is not hit");
            leave(player);
            helper.succeed();
        });
    }

    public static void aerCreaturesAreFragileFliers(GameTestHelper helper) {
        GaleWisp wisp = helper.spawnWithNoFreeWill(ModEntities.GALE_WISP.get(), 4.5F, 3.0F, 6.5F);
        expect(helper, wisp.getMaxHealth() == 10.0F && wisp.isNoGravity(), "a Gale Wisp has 10 health and flies");
        net.minecraft.world.entity.Mob falcon = helper.spawnWithNoFreeWill(ModEntities.STORM_FALCON.get(), 6.5F, 3.0F, 6.5F);
        expect(helper, falcon.getMaxHealth() == 10.0F && falcon.isNoGravity()
                && falcon.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4.0, "a Storm Falcon has 10 health, flies, and hits for 4");
        helper.succeed();
    }

    // --- Zephyros and the arena ---------------------------------------------------------------

    private static ArenaSite standIn(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(new BlockPos(7, 1, 7));
        return new ArenaSite(SpellSchool.AER, center, 18, ArenaSite.AER.template(),
                ArenaSite.AER.templateCenter(), ArenaSite.AER.bridge(), Direction.WEST);
    }

    public static void zephyrosPhasesAndAbilities(GameTestHelper helper) {
        Zephyros boss = helper.spawnWithNoFreeWill(ModEntities.ZEPHYROS.get(), 7.5F, 2.0F, 6.5F);
        // An arena of his own, so his abilities only reach this test's player and not the mock
        // players of the tests running beside it.
        ArenaSite arena = standIn(helper);
        boss.setArena(arena, arena.center().above());
        ServerPlayer player = caster(helper);
        expect(helper, boss.getMaxHealth() == 200.0F, "Zephyros has 200 health");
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
            player.teleportTo(boss.getX() + 4.0, boss.getY(), boss.getZ());
            float before = player.getHealth();
            boss.useAbility(BossPhases.AerAbility.TORNADO_PULL);
            expect(helper, player.getHealth() == before - 3.0F, "Tornado pull hurts for 3, health " + player.getHealth());
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            player.teleportTo(boss.getX() + 12.0, boss.getY(), boss.getZ());
            // The dash goes to the farthest player in the arena, and a neighbouring test's mock player may stand
            // inside it: lift those out of the arena for this one call (mock players always count as survival).
            java.util.Map<ServerPlayer, net.minecraft.world.phys.Vec3> aside = new java.util.HashMap<>();
            for (ServerPlayer other : helper.getLevel().players()) {
                if (other != player && arena.inside(other.position())) {
                    aside.put(other, other.position());
                    other.teleportTo(other.getX(), other.getY() + 100.0, other.getZ());
                }
            }
            boss.useAbility(BossPhases.AerAbility.LIGHTNING_DASH);
            aside.forEach((other, at) -> other.teleportTo(at.x, at.y, at.z));
            expect(helper, player.getHealth() == player.getMaxHealth() - 6.0F, "Lightning dash hurts for 6, health " + player.getHealth());
            expect(helper, boss.distanceTo(player) < 4.0, "and lands beside the target, distance " + boss.distanceTo(player));
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            boss.useAbility(BossPhases.AerAbility.WIND_WALL);
            expect(helper, player.getHealth() == player.getMaxHealth() - 4.0F, "Wind wall hurts for 4, health " + player.getHealth());
            leave(player);
            helper.succeed();
        });
    }

    public static void zephyrosOpensGustVentsFromPhaseTwo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArenaSite standIn = standIn(helper);
        for (BlockPos spot : standIn.hazardSpots()) {
            level.setBlock(spot, Blocks.QUARTZ_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        }
        Zephyros boss = helper.spawnWithNoFreeWill(ModEntities.ZEPHYROS.get(), 7.5F, 2.0F, 7.5F);
        boss.setArena(standIn, standIn.center().above());
        boss.setHealth(120.0F);
        boss.bossTick();
        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(ModBlocks.ARENA_GUST.get()), "phase 2 opens a gust vent at " + spot);
        }
        ServerPlayer player = caster(helper);
        BlockPos vent = standIn.hazardSpots().get(0);
        player.teleportTo(vent.getX() + 0.5, vent.getY() + 1.0, vent.getZ() + 1.5);
        expect(helper, ArenaService.blowGusts(level, standIn) >= 1, "a vent throws a player standing by it");
        expect(helper, player.getDeltaMovement().horizontalDistance() > 0.5, "outward, dx " + player.getDeltaMovement().x);
        ArenaService.reset(level, standIn);
        for (BlockPos spot : standIn.hazardSpots()) {
            expect(helper, level.getBlockState(spot).is(Blocks.QUARTZ_BLOCK), "resetting the Aer arena restores quartz");
        }
        leave(player);
        helper.succeed();
    }

    public static void aerArenaSpawnsZephyrosAndCredits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArenaSite standIn = standIn(helper);
        BlockPos center = standIn.center();
        ServerPlayer player = caster(helper);
        player.teleportTo(center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5);
        long now = level.getGameTime();
        ArenaService.startBoss(level, standIn, now);
        ArenaService.tick(level, standIn, now + 1);
        List<Zephyros> spawned = level.getEntitiesOfClass(Zephyros.class, standIn.area(), boss -> ArenaService.belongsTo(boss, standIn));
        expect(helper, spawned.size() == 1, "starting the Aer boss stage spawns Zephyros");
        spawned.get(0).discard();
        ArenaService.tick(level, standIn, now + 2);
        expect(helper, PlayerDataStore.get(level, player.getUUID()).bossKills().contains(MagicBoom.id("zephyros")),
                "clearing the Aer arena records Zephyros's kill");
        expect(helper, player.getInventory().countItem(SchoolItems.ARTIFACT_AER.get()) == 1, "first clear awards the Aer artifact");
        ArenaService.reset(level, standIn);
        leave(player);
        helper.succeed();
    }

    // --- Templates and placement ----------------------------------------------------------------

    public static void aerTemplatesMatchTheSites(GameTestHelper helper) {
        StructurePlaceSettings settings = new StructurePlaceSettings();
        SchoolSite site = SchoolSite.AER;
        StructureTemplate school = helper.getLevel().getStructureManager().get(site.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> markers = school.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK);
        BlockPos chamber = site.templateCenter().above(site.masterLevel() * SchoolSite.LEVEL_HEIGHT + 1);
        expect(helper, markers.size() == 1 && markers.get(0).pos().equals(chamber)
                        && SchoolSite.masterMarker(SpellSchool.AER).equals(markers.get(0).nbt().getString("metadata")),
                "the master's marker is not in the master's chamber");
        expect(helper, school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.QUEST_BOARD.get()).size() == 1, "one quest board");
        expect(helper, school.filterBlocks(BlockPos.ZERO, settings, Blocks.BEACON).size() == 1, "one beacon on the roof");
        List<StructureTemplate.StructureBlockInfo> vaults = school.filterBlocks(BlockPos.ZERO, settings, ModBlocks.SCHOOL_VAULT.get());
        expect(helper, vaults.size() == 1 && site.origin().offset(vaults.get(0).pos()).equals(site.vaultPos()),
                "the vault is not in the basement where the site says");
        ArenaSite arenaSite = ArenaSite.AER;
        StructureTemplate arena = helper.getLevel().getStructureManager().get(arenaSite.template()).orElseThrow();
        List<StructureTemplate.StructureBlockInfo> altars = arena.filterBlocks(BlockPos.ZERO, settings, ModBlocks.ARENA_ALTAR.get());
        expect(helper, altars.size() == 1 && arenaSite.origin().offset(altars.get(0).pos()).equals(arenaSite.altar()),
                "the altar is not where the site says");
        StructureTemplate arenaBridge = helper.getLevel().getStructureManager().get(arenaSite.bridge().template()).orElseThrow();
        expect(helper, arenaBridge.getSize().getX() == arenaSite.bridge().length(), "the arena bridge is " + arenaBridge.getSize().getX() + " long");
        helper.succeed();
    }

    public static void aerIsPlacedInTheRegnumLayout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SchoolSite site = SchoolSite.AER;
        SchoolSites.place(level, site);
        BlockPos board = site.masterSpot().offset(1, 0, -SchoolSite.TOWER_HALF + 1);
        expect(helper, level.getBlockState(board).is(ModBlocks.QUEST_BOARD.get()), "the quest board stands in the master's chamber");
        expect(helper, level.getBlockState(site.masterSpot()).isAir(), "the master's marker is cleared");
        expect(helper, level.getBlockState(site.doorPos()).is(Blocks.BIRCH_DOOR), "the tower door faces south");
        ArenaSite arena = ArenaSite.AER;
        ArenaService.place(level, arena);
        expect(helper, level.getBlockState(arena.altar()).is(ModBlocks.ARENA_ALTAR.get()), "the altar stands by the arch");
        for (BlockPos arch : arena.arch()) {
            expect(helper, level.getBlockState(arch).isAir(), "the arch is open at " + arch);
        }
        helper.succeed();
    }

    public static void aerVaultOpensOncePerPlayer(GameTestHelper helper) {
        expect(helper, SchoolVaultBlock.schoolAt(SchoolSite.AER.vaultPos()) == SpellSchool.AER, "the Aer vault position maps to Aer");
        ServerPlayer player = caster(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(5, 2, 5));
        expect(helper, SchoolVaultBlock.open(player, SpellSchool.AER, pos), "the Aer vault opens the first time");
        expect(helper, !SchoolVaultBlock.open(player, SpellSchool.AER, pos), "and not twice for the same player");
        expect(helper, player.getInventory().countItem(com.magicboom.item.ModItems.GOLD_SPELL_BOOK.get()) == 1, "it gives a gold spell book");
        leave(player);
        helper.succeed();
    }
}
