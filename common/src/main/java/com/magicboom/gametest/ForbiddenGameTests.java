package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.block.DarkAltarBlock;
import com.magicboom.block.ModBlocks;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.DreadEnemy;
import com.magicboom.entity.Familiar;
import com.magicboom.progression.DreadFight;
import com.magicboom.entity.ModEntities;
import com.magicboom.mana.ManaService;
import com.magicboom.progression.ForbiddenPoints;
import com.magicboom.progression.ForbiddenRitual;
import com.magicboom.quest.QuestProgress;
import com.magicboom.quest.QuestStage;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellSchool;
import com.magicboom.spell.cast.CastResult;
import com.magicboom.world.ForbiddenDistrict;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static com.magicboom.gametest.MagicBoomGameTests.caster;
import static com.magicboom.gametest.MagicBoomGameTests.changed;
import static com.magicboom.gametest.MagicBoomGameTests.expect;
import static com.magicboom.gametest.MagicBoomGameTests.leave;
import static com.magicboom.gametest.MagicBoomGameTests.now;

/**
 * GameTest bodies for the forbidden magic (M8): the twelve spells, the dark pact, and the hidden
 * district. Run {@code python tools/world_gametests.py} after adding one.
 */
public final class ForbiddenGameTests {
    private ForbiddenGameTests() {
    }

    private static Spell spell(String id) {
        return SpellRegistry.INSTANCE.get(MagicBoom.id(id)).orElseThrow();
    }

    private static CastResult apply(GameTestHelper helper, ServerPlayer player, String id) {
        return SpellCaster.applySpell(player, spell(id), now(helper), 1.0, 1.0);
    }

    public static void everyForbiddenSpellExistsWithItsPoints(GameTestHelper helper) {
        String[] ids = {"soul_drain", "raise_dead", "curse", "dominate", "plague", "blood_pact", "oblivion",
                "soul_steal", "nightmare", "demon", "withering", "unmake"};
        int[] points = {1, 2, 2, 3, 3, 1, 5, 3, 2, 4, 4, 4};
        for (int i = 0; i < ids.length; i++) {
            Spell spell = spell(ids[i]);
            expect(helper, spell.forbidden() && spell.forbiddenPoints() == points[i] && spell.school() == SpellSchool.UMBRA,
                    ids[i] + " is a forbidden Umbra spell worth " + points[i]);
        }
        helper.succeed();
    }

    public static void soulDrainHealsTheCaster(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        player.setHealth(10.0F);
        expect(helper, apply(helper, player, "soul_drain") == CastResult.SUCCESS, "the drain lands");
        expect(helper, cow.getHealth() == 4.0F, "the cow loses 6, health " + cow.getHealth());
        expect(helper, player.getHealth() == 16.0F, "the caster gains 6, health " + player.getHealth());
        expect(helper, ForbiddenPoints.get(player) == 1, "and earns a forbidden point, points " + ForbiddenPoints.get(player));
        leave(player);
        helper.succeed();
    }

    public static void forbiddenSpellsHitOnPlayersCountDouble(GameTestHelper helper) {
        ServerPlayer target = com.magicboom.gametest.MagicBoomGameTests.casterAt(helper, 4.5, 6.5, 90.0F);
        ServerPlayer player = caster(helper);
        expect(helper, apply(helper, player, "soul_drain") == CastResult.SUCCESS, "the drain lands on the player");
        expect(helper, ForbiddenPoints.get(player) == 2, "1 for casting and 1 more for hitting a player, points " + ForbiddenPoints.get(player));
        leave(target);
        leave(player);
        helper.succeed();
    }

    public static void servantsComeInTheirNumbers(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        expect(helper, apply(helper, player, "raise_dead") == CastResult.SUCCESS, "raise_dead works");
        List<Familiar> dead = helper.getLevel().getEntitiesOfClass(Familiar.class, player.getBoundingBox().inflate(16.0));
        expect(helper, dead.size() == 2 && dead.get(0).getMaxHealth() == 20.0F, "two servants with 20 health, got " + dead.size());
        expect(helper, dead.get(0).getType() == com.magicboom.entity.ModEntities.RISEN_DEAD.get(), "they are the risen dead");
        dead.forEach(Familiar::discard);
        apply(helper, player, "demon");
        List<Familiar> demons = helper.getLevel().getEntitiesOfClass(Familiar.class, player.getBoundingBox().inflate(16.0));
        expect(helper, demons.size() == 1 && demons.get(0).getMaxHealth() == 60.0F, "one demon with 60 health");
        expect(helper, demons.get(0).getType() == com.magicboom.entity.ModEntities.DEMON_SERVANT.get(), "it is a demon");
        demons.forEach(Familiar::discard);
        leave(player);
        helper.succeed();
    }

    public static void curseAndPlagueAffectCreaturesAround(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 3.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        apply(helper, player, "curse");
        expect(helper, cow.hasEffect(MobEffects.WITHER) && cow.hasEffect(MobEffects.WEAKNESS), "the curse withers and weakens");
        apply(helper, player, "plague");
        expect(helper, cow.hasEffect(MobEffects.POISON) && cow.hasEffect(MobEffects.HUNGER), "the plague poisons and starves");
        // A creature that comes near the sick afterwards catches it.
        Cow late = helper.spawnWithNoFreeWill(EntityType.COW, 3.5F, 2.0F, 5.5F);
        helper.runAfterDelay(25, () -> {
            expect(helper, late.hasEffect(MobEffects.POISON), "the plague spreads");
            leave(player);
            helper.succeed();
        });
    }

    public static void dominateTurnsAMobOnItsNeighbor(GameTestHelper helper) {
        Zombie near = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 4.5F, 2.0F, 6.5F);
        Zombie far = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 8.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        expect(helper, apply(helper, player, "dominate") == CastResult.SUCCESS, "the spell lands");
        expect(helper, near.getTarget() == far, "the nearer zombie targets the farther one");
        leave(player);
        helper.succeed();
    }

    public static void bloodPactPaysHeartsForMana(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ManaService.set(player, 2.0);
        expect(helper, apply(helper, player, "blood_pact") == CastResult.SUCCESS, "the pact works");
        expect(helper, player.getHealth() == 16.0F, "it costs 2 hearts, health " + player.getHealth());
        expect(helper, ManaService.get(player).current() == 8.0, "and gives 6 mana, mana " + ManaService.get(player).current());
        expect(helper, player.hasEffect(MobEffects.DAMAGE_BOOST), "and strength");
        player.setHealth(4.0F);
        expect(helper, apply(helper, player, "blood_pact") != CastResult.SUCCESS && player.getHealth() == 4.0F,
                "a caster at 2 hearts is refused and loses nothing");
        leave(player);
        helper.succeed();
    }

    public static void oblivionKillsOnlyTheWeak(GameTestHelper helper) {
        Cow weak = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        weak.setHealth(1.5F);
        ServerPlayer player = caster(helper);
        apply(helper, player, "oblivion");
        expect(helper, !weak.isAlive(), "a cow below 20% health dies");
        Cow strong = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        apply(helper, player, "oblivion");
        expect(helper, strong.isAlive() && strong.getHealth() == 6.0F, "a healthy cow only takes 4, health " + strong.getHealth());
        leave(player);
        helper.succeed();
    }

    public static void stealingMaxHealthEnds(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        Spell brief = changed("soul_steal", json -> json.addProperty("duration_ticks", 10));
        SpellCaster.applySpell(player, brief, now(helper), 1.0, 1.0);
        expect(helper, cow.getMaxHealth() == 6.0F && player.getMaxHealth() == 24.0F,
                "the cow has 6 max health and the caster 24, got " + cow.getMaxHealth() + " and " + player.getMaxHealth());
        helper.runAfterDelay(40, () -> {
            expect(helper, cow.getMaxHealth() == 10.0F && player.getMaxHealth() == 20.0F, "both go back to normal");
            leave(player);
            helper.succeed();
        });
    }

    public static void witheringNeverKillsOutright(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        apply(helper, player, "withering");
        expect(helper, cow.getMaxHealth() == 2.0F && cow.isAlive(), "the cow keeps 2 max health, got " + cow.getMaxHealth());
        leave(player);
        helper.succeed();
    }

    public static void nightmareSickensTheTarget(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        apply(helper, player, "nightmare");
        expect(helper, cow.hasEffect(MobEffects.DARKNESS) && cow.hasEffect(MobEffects.CONFUSION) && cow.hasEffect(MobEffects.WITHER),
                "darkness, nausea and decay");
        leave(player);
        helper.succeed();
    }

    public static void unmakeErasesACube(GameTestHelper helper) {
        for (int x = 5; x <= 7; x++) {
            for (int y = 2; y <= 4; y++) {
                for (int z = 5; z <= 7; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        ServerPlayer player = caster(helper);
        expect(helper, apply(helper, player, "unmake") == CastResult.SUCCESS, "unmake lands");
        int left = 0;
        for (int x = 5; x <= 7; x++) {
            for (int y = 2; y <= 4; y++) {
                for (int z = 5; z <= 7; z++) {
                    left += helper.getBlockState(new BlockPos(x, y, z)).isAir() ? 0 : 1;
                }
            }
        }
        // The first block hit is on the near face (x 5), so only two of the three columns are inside the cube.
        expect(helper, left == 9, "18 of the 27 blocks are gone, " + left + " left");
        leave(player);
        helper.succeed();
    }

    // --- The dark pact ----------------------------------------------------------------------------

    private static BlockPos buildAltar(GameTestHelper helper, boolean charged) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.setBlock(new BlockPos(8 + dx, 2, 8 + dz), Blocks.POLISHED_BLACKSTONE);
            }
        }
        for (int dx = -1; dx <= 1; dx += 2) {
            for (int dz = -1; dz <= 1; dz += 2) {
                helper.setBlock(new BlockPos(8 + dx, 3, 8 + dz), Blocks.SOUL_TORCH);
            }
        }
        helper.setBlock(new BlockPos(8, 3, 8), ModBlocks.DARK_ALTAR.get().defaultBlockState().setValue(DarkAltarBlock.CHARGED, charged));
        return helper.absolutePos(new BlockPos(8, 3, 8));
    }

    private static void master(ServerPlayer player) {
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.UMBRA, new QuestProgress(QuestStage.MASTERED, 0, 0));
        PlayerDataStore.learnDarkLesson(player.serverLevel(), player.getUUID());
    }

    public static void ritualChecksEveryCondition(GameTestHelper helper) {
        BlockPos altar = buildAltar(helper, false);
        ServerPlayer player = caster(helper);
        player.teleportTo(altar.getX() - 2.0, altar.getY(), altar.getZ());
        expect(helper, ForbiddenRitual.check(player, altar) == ForbiddenRitual.Result.NOT_MASTER, "an unmastered player is refused");
        PlayerDataStore.setQuest(player.serverLevel(), player.getUUID(), SpellSchool.UMBRA, new QuestProgress(QuestStage.MASTERED, 0, 0));
        expect(helper, ForbiddenRitual.check(player, altar) == ForbiddenRitual.Result.NOT_TAUGHT, "without the Keeper's lesson the altar is silent");
        master(player);
        expect(helper, ForbiddenRitual.check(player, altar) == ForbiddenRitual.Result.NOT_CHARGED, "a cold altar is refused");
        helper.setBlock(new BlockPos(8, 3, 8), ModBlocks.DARK_ALTAR.get().defaultBlockState().setValue(DarkAltarBlock.CHARGED, true));
        expect(helper, ForbiddenRitual.check(player, altar) == ForbiddenRitual.Result.OK, "a charged altar on its platform is ready");
        helper.setBlock(new BlockPos(7, 3, 7), Blocks.AIR);
        expect(helper, ForbiddenRitual.check(player, altar) == ForbiddenRitual.Result.BAD_PLATFORM, "a missing torch breaks the platform");
        leave(player);
        helper.succeed();
    }

    public static void ritualTeachesOneSpellAtItsPrice(GameTestHelper helper) {
        BlockPos altar = buildAltar(helper, true);
        ServerPlayer player = caster(helper);
        player.teleportTo(altar.getX() - 2.0, altar.getY(), altar.getZ());
        master(player);
        ForbiddenRitual.open(player, altar);
        expect(helper, ForbiddenRitual.perform(player, MagicBoom.id("soul_drain")) == ForbiddenRitual.Result.NO_ITEMS,
                "without the shards and the echo shard nothing happens");
        player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 9));
        player.getInventory().add(new ItemStack(Items.ECHO_SHARD, 1));
        expect(helper, ForbiddenRitual.perform(player, MagicBoom.id("soul_drain")) == ForbiddenRitual.Result.OK, "the pact is sealed");
        expect(helper, PlayerDataStore.get(player.serverLevel(), player.getUUID()).hasLearned(MagicBoom.id("soul_drain")), "the spell is learned");
        expect(helper, player.getHealth() == 16.0F, "it cost 2 hearts, health " + player.getHealth());
        expect(helper, player.getInventory().countItem(Items.AMETHYST_SHARD) == 1 && player.getInventory().countItem(Items.ECHO_SHARD) == 0,
                "it took 8 shards and the echo shard");
        expect(helper, ForbiddenPoints.get(player) == 1, "and gave one forbidden point");
        expect(helper, !helper.getBlockState(new BlockPos(8, 3, 8)).getValue(DarkAltarBlock.CHARGED), "the altar went cold");
        expect(helper, ForbiddenRitual.perform(player, MagicBoom.id("curse")) == ForbiddenRitual.Result.NO_ALTAR, "one spell per ritual");
        leave(player);
        helper.succeed();
    }

    public static void ritualRefusesAWeakPlayer(GameTestHelper helper) {
        BlockPos altar = buildAltar(helper, true);
        ServerPlayer player = caster(helper);
        player.teleportTo(altar.getX() - 2.0, altar.getY(), altar.getZ());
        master(player);
        player.getInventory().add(new ItemStack(Items.AMETHYST_SHARD, 8));
        player.getInventory().add(new ItemStack(Items.ECHO_SHARD, 1));
        player.setHealth(4.0F);
        ForbiddenRitual.open(player, altar);
        expect(helper, ForbiddenRitual.perform(player, MagicBoom.id("curse")) == ForbiddenRitual.Result.TOO_WEAK, "2 hearts is too few");
        expect(helper, player.getInventory().countItem(Items.AMETHYST_SHARD) == 8 && player.getHealth() == 4.0F, "nothing was consumed");
        leave(player);
        helper.succeed();
    }

    // --- The hidden district ----------------------------------------------------------------------

    public static void districtIslandAndHiddenBridge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ForbiddenDistrict.placeIsland(level);
        BlockPos altar = ForbiddenDistrict.CENTER.above();
        expect(helper, level.getBlockState(altar).is(ModBlocks.DARK_ALTAR.get()), "the dark altar stands at the island's middle");
        expect(helper, ForbiddenRitual.platformValid(level, altar), "its platform and torches are in place");
        // The test world may keep an earlier run's bridge; take out the deck block that tells.
        level.removeBlock(ForbiddenDistrict.BRIDGE_ORIGIN.offset(ForbiddenDistrict.BRIDGE_LENGTH / 2, 0, 2), false);
        expect(helper, !ForbiddenDistrict.revealed(level), "the bridge is not there yet");
        expect(helper, ForbiddenDistrict.reveal(level) && ForbiddenDistrict.revealed(level), "revealing lays it");
        expect(helper, !ForbiddenDistrict.reveal(level), "and only once");
        expect(helper, ForbiddenDistrict.protects(altar) && !ForbiddenDistrict.protects(altar.offset(60, 0, 0)), "spells leave the district alone");
        helper.succeed();
    }

    // --- The daily forbidden fight ----------------------------------------------------------------

    private static List<DreadEnemy> dread(GameTestHelper helper, ServerPlayer player) {
        // Only this player's enemies: other tests in the batch run nearby and may leave theirs.
        return helper.getLevel().getEntitiesOfClass(DreadEnemy.class, player.getBoundingBox().inflate(40.0),
                enemy -> player.getUUID().equals(enemy.owner()));
    }

    public static void dreadEnemiesScaleWithTheTier(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        forbiddenArmorAbilities(helper, player);
        accessorySlots(helper);
        regenerationWaits(helper);
        int[] health = {30, 60, 100, 160};
        int[] damage = {4, 6, 8, 11};
        for (int tier = 1; tier <= 4; tier++) {
            DreadFight.start(player, tier);
            List<DreadEnemy> found = dread(helper, player);
            expect(helper, found.size() == 1 && found.get(0).getMaxHealth() == health[tier - 1]
                            && found.get(0).getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) == damage[tier - 1]
                            && player.getUUID().equals(found.get(0).owner()),
                    "tier " + tier + " has " + health[tier - 1] + " health and " + damage[tier - 1] + " damage");
            found.forEach(DreadEnemy::discard);
        }
        leave(player);
        helper.succeed();
    }

    /** Nothing comes back for a second after mana is spent. */
    private static void regenerationWaits(GameTestHelper helper) {
        var tracker = new com.magicboom.mana.ManaTracker(new com.magicboom.mana.ManaPool(10.0, 10.0));
        var regen = new com.magicboom.mana.ManaRegen(1.0, 0.2);
        tracker.regenDelay(20);
        tracker.spend(5.0);
        for (int tick = 0; tick < 20; tick++) {
            tracker.tick(regen);
        }
        expect(helper, tracker.pool().current() == 5.0, "nothing comes back for a second");
        tracker.tick(regen);
        expect(helper, tracker.pool().current() > 5.0, "then it does");
    }

    /** The slots take only accessories, count as carried, survive a save and fall on death. */
    private static void accessorySlots(GameTestHelper helper) {
        var item = com.magicboom.item.SchoolItems.ARTIFACT_ARCANUM.get();
        ServerPlayer player = caster(helper);
        var menu = new com.magicboom.menu.AccessoryMenu(1, player.getInventory(), com.magicboom.item.Accessories.of(player));
        expect(helper, !menu.slots.get(0).mayPlace(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE)), "no stones");
        player.getInventory().setItem(20, new net.minecraft.world.item.ItemStack(item));
        menu.quickMoveStack(player, java.util.stream.IntStream.range(4, menu.slots.size())
                .filter(i -> menu.slots.get(i).getItem().is(item)).findFirst().orElseThrow());
        expect(helper, com.magicboom.item.Accessories.worn(player, item) && player.getInventory().countItem(item) == 0
                && com.magicboom.item.SchoolArtifacts.cooldownMultiplier(player) < 1.0, "the worn artifact works");
        var saved = player.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        ServerPlayer other = caster(helper);
        other.load(saved);
        expect(helper, com.magicboom.item.Accessories.worn(other, item), "saved with the player");
        com.magicboom.item.Accessories.drop(player);
        var dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                player.getBoundingBox().inflate(3), entity -> entity.getItem().is(item));
        expect(helper, !com.magicboom.item.Accessories.worn(player, item) && !dropped.isEmpty(), "dropped on death");
        dropped.forEach(net.minecraft.world.entity.Entity::discard);
        leave(other);
        leave(player);
    }

    /** Asleep for the untaught; for the taught, sprinting boots run faster, cost mana, and stop when it is gone. */
    private static void forbiddenArmorAbilities(GameTestHelper helper, ServerPlayer player) {
        var feet = net.minecraft.world.entity.EquipmentSlot.FEET;
        var speed = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        player.setItemSlot(feet, new net.minecraft.world.item.ItemStack(com.magicboom.item.SchoolItems.FORBIDDEN_PIECES.get(3).get()));
        expect(helper, !com.magicboom.item.ForbiddenArmor.toggle(player, feet), "the untaught cannot wake the boots");
        ServerPlayer taught = caster(helper, "soul_drain");
        taught.setItemSlot(feet, new net.minecraft.world.item.ItemStack(com.magicboom.item.SchoolItems.FORBIDDEN_PIECES.get(3).get()));
        expect(helper, com.magicboom.item.ForbiddenArmor.toggle(taught, feet), "the taught can");
        taught.setSprinting(true);
        double before = com.magicboom.mana.ManaService.get(taught).current();
        double walking = speed.getValue();
        com.magicboom.item.ForbiddenArmor.tick(taught, true);
        double running = taught.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getValue();
        expect(helper, running > walking * 1.5 && com.magicboom.mana.ManaService.get(taught).current() < before, "faster and paid for");
        com.magicboom.mana.ManaService.set(taught, 0.0);
        // One payment short is enough: no free seconds.
        com.magicboom.mana.ManaService.set(taught, 0.0);
        com.magicboom.item.ForbiddenArmor.tick(taught, true);
        expect(helper, !com.magicboom.item.ForbiddenArmor.isOn(taught, feet)
                && com.magicboom.item.ForbiddenArmor.isSwitchedOn(taught, feet), "no mana rests the boots, still switched on");
        com.magicboom.mana.ManaService.set(taught, com.magicboom.mana.ManaService.get(taught).max());
        com.magicboom.item.ForbiddenArmor.tick(taught, false);
        expect(helper, com.magicboom.item.ForbiddenArmor.isOn(taught, feet), "full mana wakes them again");
        var costs = com.magicboom.config.ForbiddenArmorConfig.DEFAULTS;
        double drain = costs.sightMana() + costs.flightMana() + costs.leapMana() + costs.swiftMana() - 1.0;
        expect(helper, Math.abs(drain - 1.0) < 1.0E-9 && costs.flightMana() > costs.swiftMana() && costs.swiftMana() > costs.leapMana()
                && costs.leapMana() > costs.sightMana(), "2 a second in all, flight dearest and sight cheapest");
        var still = new net.minecraft.world.phys.Vec3(0, 80, 0);
        expect(helper, com.magicboom.item.ForbiddenArmor.hovering(still, still.add(0.1, 0, 0))
                && !com.magicboom.item.ForbiddenArmor.hovering(still, still.add(0, 2, 0))
                && costs.hoverMana() < costs.sightMana(), "hanging still is cheapest of all");
        var flight = com.magicboom.item.ForbiddenArmor.Knob.FLIGHT;
        expect(helper, Math.abs(flight.factor(400) - 3.0) < 1.0E-9 && Math.abs(flight.factor(200) - 2.0) < 1.0E-9, "flight cost is logarithmic");
        double jump = com.magicboom.item.ForbiddenArmor.jumpSpeed(10.0);
        double reached = 0.0;
        for (double step = jump; step > 0; step = (step - 0.08) * 0.98) {
            reached += step;
        }
        expect(helper, Math.abs(reached - 10.0) < 0.01 && Math.abs(com.magicboom.item.ForbiddenArmor.jumpSpeed(1.25) - 0.42) < 0.02,
                "the jump reaches the set height, and vanilla's jump comes out as vanilla's");
        double fast = speed.getValue();
        com.magicboom.item.ForbiddenArmor.tune(taught, feet, false, 999);
        expect(helper, com.magicboom.item.ForbiddenArmor.value(taught, com.magicboom.item.ForbiddenArmor.Knob.RUN) == 100
                && taught.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).getValue() > fast
                && com.magicboom.item.ForbiddenArmor.cost(costs.swiftMana(), 2.0) == costs.swiftMana() * 2, "stronger, clamped and dearer");
        var run = com.magicboom.item.ForbiddenArmor.Knob.RUN;
        expect(helper, Math.abs(run.factor(80) - 3.0) < 1.0E-9 && run.factor(15) == 0.75, "every setting is logarithmic past normal");
        // The passives need no lesson: boots take falls, the robe's thorns prick.
        var zombie = helper.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new net.minecraft.core.BlockPos(1, 2, 1));
        var bite = player.damageSources().mobAttack(zombie);
        player.invulnerableTime = 0;
        com.magicboom.item.ForbiddenArmor.hurt(player, bite);
        expect(helper, zombie.getHealth() == zombie.getMaxHealth()
                && com.magicboom.item.ForbiddenArmor.hurt(player, player.damageSources().fall()).interruptsFurtherEvaluation(), "boots stop the fall, no robe no thorns");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,
                new net.minecraft.world.item.ItemStack(com.magicboom.item.SchoolItems.FORBIDDEN_PIECES.get(1).get()));
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,
                new net.minecraft.world.item.ItemStack(com.magicboom.item.SchoolItems.FORBIDDEN_PIECES.get(2).get()));
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,
                new net.minecraft.world.item.ItemStack(com.magicboom.item.SchoolItems.FORBIDDEN_PIECES.get(0).get()));
        com.magicboom.item.ForbiddenArmor.hurt(player, bite);
        com.magicboom.item.ForbiddenArmor.tick(player, false);
        expect(helper, zombie.getHealth() < zombie.getMaxHealth(), "thorns");
        expect(helper, player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SUBMERGED_MINING_SPEED) >= 1.0 - 1.0E-6
                && player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) >= 0.5,
                "aqua affinity and steady legs");
        zombie.discard();
        expect(helper, com.magicboom.item.ForbiddenArmor.grantsFlight(true, false, false)
                && !com.magicboom.item.ForbiddenArmor.grantsFlight(true, true, false), "flight only for survival wearers");
        leave(taught);
    }

    public static void dawnCheckSendsTheFightAndWinningLowersPoints(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ForbiddenPoints.set(player, 3);
        ForbiddenPoints.checkDawn(player, 50L, DreadFight::start);
        List<DreadEnemy> found = dread(helper, player);
        expect(helper, found.size() == 1 && found.get(0).tier() == 2, "3 points send a tier 2 enemy");
        found.get(0).hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
        expect(helper, ForbiddenPoints.get(player) == 2, "killing it takes a point, points " + ForbiddenPoints.get(player));
        ForbiddenPoints.set(player, 0);
        ForbiddenPoints.checkDawn(player, 51L, DreadFight::start);
        expect(helper, dread(helper, player).stream().noneMatch(DreadEnemy::isAlive), "no points, no fight");
        // One sent yesterday leaves on its next tick; the day is rewritten, world time is shared.
        DreadFight.start(player, 1);
        DreadEnemy old = dread(helper, player).stream().filter(DreadEnemy::isAlive).findFirst().orElseThrow();
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        old.addAdditionalSaveData(tag);
        tag.putLong("Day", tag.getLong("Day") - 1);
        old.readAdditionalSaveData(tag);
        old.tick();
        expect(helper, old.isRemoved(), "yesterday's enemy leaves");
        leave(player);
        helper.succeed();
    }

    // --- The forbidden wand and tome --------------------------------------------------------------

    public static void forbiddenWandCastsItsSpellsOnce(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "soul_drain");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.magicboom.item.ModItems.FORBIDDEN_WAND.get()));
        var spells = com.magicboom.wand.WandParts.INSTANCE.spells((com.magicboom.wand.WandItem) com.magicboom.item.ModItems.FORBIDDEN_WAND.get());
        expect(helper, spells.stream().map(spell -> spell.orElseThrow().getPath()).toList().equals(List.of("soul_drain", "curse", "oblivion")),
                "the wand holds soul_drain, curse and oblivion, got " + spells);
        CastResult cast = SpellCaster.castWand(player, net.minecraft.world.InteractionHand.MAIN_HAND);
        expect(helper, cast == CastResult.SUCCESS, "the wand casts soul_drain, got " + cast);
        expect(helper, cow.getHealth() < 10.0F && ForbiddenPoints.get(player) == 1, "it hurts the cow and marks the caster");
        leave(player);
        helper.succeed();
    }

    public static void forbiddenTomeHoldsAllTwelveSpells(GameTestHelper helper) {
        var book = com.magicboom.book.SpellBookRegistry.INSTANCE.get(MagicBoom.id("forbidden_spell_book")).orElseThrow();
        expect(helper, book.entries().size() == 12, "the tome lists 12 spells, got " + book.entries().size());
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "soul_drain");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(com.magicboom.item.ModItems.FORBIDDEN_SPELL_BOOK.get()));
        expect(helper, SpellCaster.castBook(player, net.minecraft.world.InteractionHand.MAIN_HAND) == CastResult.SUCCESS, "the tome casts its first spell");
        expect(helper, cow.getHealth() < 10.0F, "it hurts the cow");
        leave(player);
        helper.succeed();
    }
}
