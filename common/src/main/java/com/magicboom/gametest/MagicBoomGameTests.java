package com.magicboom.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.magicboom.MagicBoom;
import com.magicboom.block.ModBlocks;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.SpellProjectile;
import com.magicboom.mana.ManaService;
import com.magicboom.plant.ModPlants;
import com.magicboom.plant.WandPlant;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.cast.CastResult;
import com.magicboom.spell.effect.PlaceLightEffect;
import com.magicboom.spell.effect.ProjectileDamageEffect;
import com.magicboom.spell.effect.SpellContext;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import com.magicboom.item.SpellBookItem;
import com.magicboom.item.ModDataComponents;
import com.magicboom.book.SpellBook;
import com.magicboom.book.SpellBookRegistry;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Consumer;

/**
 * GameTest bodies shared by both loaders. Each loader declares the tests in its own thin class,
 * because Fabric and NeoForge resolve the {@code @GameTest} template name differently; every
 * declaration there calls one method here. All tests use the {@code magicboom:empty} template:
 * a 12x6x12 box with a stone floor. In {@link GameTestHelper} coordinates the floor is the y = 1
 * layer, so a player stands at y = 2.
 */
public final class MagicBoomGameTests {
    /**
     * New players cannot be hurt for their first 60 ticks; tests that check damage wait this long.
     */
    public static final int SPAWN_PROTECTION_TICKS = 61;

    private MagicBoomGameTests() {
    }

    /**
     * A survival player standing on the floor (helper y = 2) near the west edge, looking east (+X), who has
     * learned the given spells.
     */
    // Mojang marks the mock player as deprecated, but 1.21.1 offers no other way to get a server
    // player inside a GameTest.
    @SuppressWarnings("removal")
    static ServerPlayer caster(GameTestHelper helper, String... learned) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(new Vec3(1.5, 2.0, 6.5));
        // Yaw -90 faces east (+X).
        player.moveTo(position.x, position.y, position.z, -90.0F, 0.0F);
        for (String spell : learned) {
            PlayerDataStore.learn(player.serverLevel(), player.getUUID(), MagicBoom.id(spell));
        }
        return player;
    }

    /** A wand plant's branch, the crafting table's size or texture input. */
    static Item branch(WandPlant plant) {
        return ModPlants.BRANCHES.get(plant).get();
    }

    /** A wand plant's planks, the repair table's input. */
    static Item planks(WandPlant plant) {
        return ModPlants.PLANKS.get(plant).get().asItem();
    }

    static void leave(ServerPlayer player) {
        player.server.getPlayerList().remove(player);
    }

    static void expect(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    static long now(GameTestHelper helper) {
        return helper.getLevel().getServer().overworld().getGameTime();
    }

    public static void mendHealsALearnedCaster(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        player.setHealth(10.0F);

        CastResult result = SpellCaster.castVerbal(player, "Emenda");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.getHealth() == 14.0F, "health should be 14, was " + player.getHealth());
        expect(helper, ManaService.get(player).current() == 5.0,
                "mana should be 5, was " + ManaService.get(player).current());
        long cooldownEnd = PlayerDataStore.get(player.serverLevel(), player.getUUID()).cooldownEnd(MagicBoom.id("mend"));
        expect(helper, cooldownEnd > now(helper), "cooldown should be running");
        leave(player);
        helper.succeed();
    }

    public static void mistypeHurtsAndCostsNothing(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            float before = player.getHealth();

            CastResult result = SpellCaster.castVerbal(player, "Emendo");

            expect(helper, result == CastResult.MISTYPE, "expected MISTYPE, got " + result);
            expect(helper, player.getHealth() == before - 1.0F,
                    "a mistype should cost 1 HP, health " + before + " -> " + player.getHealth());
            expect(helper, ManaService.get(player).current() >= 10.0, "a mistype must not cost mana");
            leave(player);
            helper.succeed();
        });
    }

    public static void notLearnedCostsNothing(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        player.setHealth(10.0F);

        CastResult result = SpellCaster.castVerbal(player, "Emenda");

        expect(helper, result == CastResult.NOT_LEARNED, "expected NOT_LEARNED, got " + result);
        expect(helper, player.getHealth() == 10.0F, "health must not change");
        expect(helper, ManaService.get(player).current() == 10.0, "mana must not change");
        leave(player);
        helper.succeed();
    }

    public static void cooldownBlocksSecondCast(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        player.setHealth(4.0F);

        SpellCaster.castVerbal(player, "Emenda");
        CastResult second = SpellCaster.castVerbal(player, "Emenda");

        expect(helper, second == CastResult.ON_COOLDOWN, "expected ON_COOLDOWN, got " + second);
        expect(helper, ManaService.get(player).current() == 5.0, "the second cast must not cost mana");
        leave(player);
        helper.succeed();
    }

    /**
     * Ward lasts {@code duration_ticks} = 80 in the bundled spell.
     */
    public static final int WARD_DURATION_TICKS = 80;

    public static void wardAbsorbsThenExpires(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "ward");

        CastResult result = SpellCaster.castVerbal(player, "Custodia");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.getAbsorptionAmount() == 10.0F, "ward should absorb 10, was " + player.getAbsorptionAmount());
        helper.runAfterDelay(WARD_DURATION_TICKS + 2, () -> {
            expect(helper, player.getAbsorptionAmount() == 0.0F,
                    "ward should be gone, absorption " + player.getAbsorptionAmount());
            leave(player);
            helper.succeed();
        });
    }

    public static void wardRecastDoesNotStack(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "ward");

        SpellCaster.castVerbal(player, "Custodia");
        PlayerDataStore.setCooldownEnd(player.serverLevel(), player.getUUID(), MagicBoom.id("ward"), 0L);
        CastResult second = SpellCaster.castVerbal(player, "Custodia");

        expect(helper, second == CastResult.SUCCESS, "expected SUCCESS, got " + second);
        expect(helper, player.getAbsorptionAmount() == 10.0F,
                "a recast should refresh the ward, not stack it; absorption " + player.getAbsorptionAmount());
        leave(player);
        helper.succeed();
    }

    public static void blinkMovesForward(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "blink");
        Vec3 start = player.position();

        CastResult aim = SpellCaster.castVerbal(player, "Nictare");
        expect(helper, aim == CastResult.AIMING && player.position().equals(start), "the first cast only aims, got " + aim);
        CastResult result = SpellCaster.castVerbal(player, "Nictare");

        double moved = player.getX() - start.x;
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, moved >= 7.5 && moved <= 8.0, "blink should move 7.5-8 blocks east, moved " + moved);
        expect(helper, player.getY() == start.y, "blink on flat ground keeps the height");
        leave(player);
        helper.succeed();
    }

    public static void blinkStopsBeforeAWall(GameTestHelper helper) {
        // A two-block-high wall 3.5 blocks in front of the caster's feet.
        helper.setBlock(5, 2, 6, Blocks.STONE);
        helper.setBlock(5, 3, 6, Blocks.STONE);
        ServerPlayer player = caster(helper, "blink");
        Vec3 start = player.position();

        CastResult aim = SpellCaster.castVerbal(player, "Nictare");
        expect(helper, aim == CastResult.AIMING && player.position().equals(start), "the first cast only aims, got " + aim);
        CastResult result = SpellCaster.castVerbal(player, "Nictare");

        double moved = player.getX() - start.x;
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, moved >= 1.0 && moved < 4.0, "blink should stop in front of the wall, moved " + moved);
        expect(helper, player.level().noCollision(player, player.getBoundingBox()), "the caster ended up inside a block");
        leave(player);
        helper.succeed();
    }

    public static void blinkIntoAdjacentWallFails(GameTestHelper helper) {
        helper.setBlock(2, 2, 6, Blocks.STONE);
        helper.setBlock(2, 3, 6, Blocks.STONE);
        ServerPlayer player = caster(helper, "blink");
        Vec3 start = player.position();

        CastResult result = SpellCaster.castVerbal(player, "Nictare");

        expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        expect(helper, player.position().equals(start), "the caster must not move");
        expect(helper, ManaService.get(player).current() == 10.0, "a failed blink must not cost mana");
        leave(player);
        helper.succeed();
    }

    /**
     * A copy of a loaded spell with some JSON fields changed, so a test can use a short duration
     * or range without touching the bundled data.
     */
    static Spell changed(String spell, Consumer<JsonObject> change) {
        Spell original = SpellRegistry.INSTANCE.get(MagicBoom.id(spell)).orElseThrow();
        JsonElement json = Spell.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow();
        change.accept(json.getAsJsonObject());
        return Spell.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
    }

    /**
     * Turns the caster to look at the floor three blocks ahead: with the eye 1.62 above the
     * floor surface, that is atan(1.62 / 3) below the horizon.
     */
    static void lookAtFloorThreeAhead(ServerPlayer player) {
        player.setXRot((float) Math.toDegrees(Math.atan2(1.62, 3.0)));
    }

    public static void lightPlacesAndExpires(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "light");
        lookAtFloorThreeAhead(player);
        Spell shortLight = changed("light", json -> json.addProperty("duration_ticks", 20));

        boolean placed = new PlaceLightEffect().apply(new SpellContext(player, shortLight, 1.0));

        expect(helper, placed, "the light should find the floor");
        helper.assertBlockPresent(ModBlocks.MAGIC_LIGHT.get(), 4, 2, 6);
        helper.runAfterDelay(22, () -> {
            helper.assertBlockPresent(Blocks.AIR, 4, 2, 6);
            leave(player);
            helper.succeed();
        });
    }

    public static void lightMissFails(GameTestHelper helper) {
        // Looking straight ahead over open floor: nothing within the 8-block range.
        ServerPlayer player = caster(helper, "light");

        CastResult result = SpellCaster.castVerbal(player, "Lux");

        expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "a missed light must not cost mana");
        leave(player);
        helper.succeed();
    }

    public static void lightNeedsAir(GameTestHelper helper) {
        helper.setBlock(4, 2, 6, Blocks.TORCH);
        ServerPlayer player = caster(helper, "light");
        lookAtFloorThreeAhead(player);

        CastResult result = SpellCaster.castVerbal(player, "Lux");

        expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        helper.assertBlockPresent(Blocks.TORCH, 4, 2, 6);
        leave(player);
        helper.succeed();
    }

    public static void boltDamagesAMob(GameTestHelper helper) {
        // A villager is tall enough to stand in the line of a bolt fired straight ahead at eye
        // height, and centered on that line.
        Villager target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        float before = target.getHealth();
        ServerPlayer player = caster(helper, "bolt");

        CastResult result = SpellCaster.castVerbal(player, "Pessulus");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        helper.succeedWhen(() -> {
            expect(helper, target.getHealth() == before - 4.0F, "the target should lose 4 HP, health " + target.getHealth());
            leave(player);
        });
    }

    /**
     * A second player standing in the bolt's path, five blocks east of the caster.
     */
    static ServerPlayer targetPlayer(GameTestHelper helper) {
        ServerPlayer target = caster(helper);
        Vec3 position = helper.absoluteVec(new Vec3(6.5, 2.0, 6.5));
        target.moveTo(position.x, position.y, position.z, 90.0F, 0.0F);
        return target;
    }

    /**
     * Fires at a target player once both players are past spawn protection, then checks the
     * target's health well before the bolt could reach the end of its range.
     */
    static void boltAtPlayer(GameTestHelper helper, boolean pvp, boolean withOwner, float expectedLoss) {
        ServerPlayer target = targetPlayer(helper);
        ServerPlayer player = caster(helper, "bolt");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.getLevel().getServer().setPvpAllowed(pvp);
            float before = target.getHealth();
            if (withOwner) {
                SpellCaster.castVerbal(player, "Pessulus");
            } else {
                // A bolt whose caster is gone, as after a logout or a chunk reload.
                Spell bolt = SpellRegistry.INSTANCE.get(MagicBoom.id("bolt")).orElseThrow();
                SpellProjectile projectile = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), helper.getLevel());
                projectile.setPos(player.getX(), player.getEyeY() - 0.1, player.getZ());
                projectile.configure(bolt.id(), bolt.damage(), bolt.range(), 0.0, MagicBoom.id("arcane"), List.of(), 0, 0.0);
                projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.2F, 0.0F);
                helper.getLevel().addFreshEntity(projectile);
            }
            helper.runAfterDelay(8, () -> {
                helper.getLevel().getServer().setPvpAllowed(true);
                expect(helper, target.getHealth() == before - expectedLoss,
                        "target should lose " + expectedLoss + " HP, health " + before + " -> " + target.getHealth());
                leave(player);
                leave(target);
                helper.succeed();
            });
        });
    }

    public static void boltIgnoresPlayersWithoutPvp(GameTestHelper helper) {
        boltAtPlayer(helper, false, true, 0.0F);
    }

    public static void boltHurtsPlayersWithPvp(GameTestHelper helper) {
        boltAtPlayer(helper, true, true, 4.0F);
    }

    public static void ownerlessBoltIgnoresPlayersWithoutPvp(GameTestHelper helper) {
        boltAtPlayer(helper, false, false, 0.0F);
    }

    public static void lightRespectsAdventureMode(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "light");
        player.setGameMode(GameType.ADVENTURE);
        lookAtFloorThreeAhead(player);

        CastResult result = SpellCaster.castVerbal(player, "Lux");

        expect(helper, result == CastResult.NO_TARGET, "adventure players must not place lights, got " + result);
        helper.assertBlockPresent(Blocks.AIR, 4, 2, 6);
        leave(player);
        helper.succeed();
    }

    public static void blinkDoesNotPassThroughAHole(GameTestHelper helper) {
        // A wall 3.5 blocks ahead with a one-block hole at eye level: the eye line is clear, but
        // the body does not fit through.
        helper.setBlock(5, 2, 6, Blocks.STONE);
        helper.setBlock(5, 4, 6, Blocks.STONE);
        ServerPlayer player = caster(helper, "blink");
        Vec3 start = player.position();

        SpellCaster.castVerbal(player, "Nictare");
        SpellCaster.castVerbal(player, "Nictare");

        double moved = player.getX() - start.x;
        expect(helper, moved < 4.0, "blink must stop at the wall, not pass the hole; moved " + moved);
        expect(helper, player.level().noCollision(player, player.getBoundingBox()), "the caster ended up inside a block");
        leave(player);
        helper.succeed();
    }

    public static void boltExpiresAtRange(GameTestHelper helper) {
        // The east wall of the test area is about 10 blocks away; a 3-block bolt must vanish long
        // before it gets there (speed 1.2 blocks per tick, so 6 ticks is 7.2 blocks of flight).
        ServerPlayer player = caster(helper, "bolt");
        Spell shortBolt = changed("bolt", json -> json.addProperty("range", 3.0));

        new ProjectileDamageEffect().apply(new SpellContext(player, shortBolt, 1.0));

        expect(helper, projectiles(helper) == 1, "the bolt should be flying");
        helper.runAfterDelay(6, () -> {
            expect(helper, projectiles(helper) == 0, "the bolt should have expired at its range");
            leave(player);
            helper.succeed();
        });
    }

    static int projectiles(GameTestHelper helper) {
        AABB area = new AABB(helper.absoluteVec(Vec3.ZERO), helper.absoluteVec(new Vec3(12, 6, 12))).inflate(2.0);
        return helper.getLevel().getEntities(ModEntities.SPELL_PROJECTILE.get(), area, entity -> true).size();
    }

    /**
     * Runs a command as the player with operator rights. Mock players all share one name, and the
     * players argument rejects a UUID, so tests target the player with {@code @s}.
     */
    static void command(ServerPlayer player, String command) {
        MinecraftServer server = player.server;
        server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2), command);
    }

    public static void learnAllThenCast(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        player.setHealth(10.0F);

        command(player, "magicboom learn @s all");
        CastResult result = SpellCaster.castVerbal(player, "Emenda");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS after learn all, got " + result);
        leave(player);
        helper.succeed();
    }

    public static void manaSetChangesLiveValue(GameTestHelper helper) {
        ServerPlayer player = caster(helper);

        command(player, "magicboom mana @s set 3");
        expect(helper, ManaService.get(player).current() == 3.0, "live mana should be 3, was " + ManaService.get(player).current());
        // Write the live value, drop it, and read it back from the saved data.
        ManaService.saveNow(player);
        ManaService.reload(player);

        expect(helper, ManaService.get(player).current() == 3.0, "saved mana should be 3, was " + ManaService.get(player).current());
        leave(player);
        helper.succeed();
    }

    public static void forgetBlocksCasting(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");

        command(player, "magicboom forget @s magicboom:mend");
        CastResult result = SpellCaster.castVerbal(player, "Emenda");

        expect(helper, result == CastResult.NOT_LEARNED, "expected NOT_LEARNED after forget, got " + result);
        leave(player);
        helper.succeed();
    }

    public static void resetRestoresFullMana(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        player.setHealth(10.0F);
        SpellCaster.castVerbal(player, "Emenda");

        command(player, "magicboom reset @s");

        expect(helper, ManaService.get(player).current() == 10.0, "reset should refill mana, was " + ManaService.get(player).current());
        expect(helper, PlayerDataStore.get(player.serverLevel(), player.getUUID()).learnedSpells().isEmpty(),
                "reset should forget every spell");
        expect(helper, SpellCaster.castVerbal(player, "Emenda") == CastResult.NOT_LEARNED, "reset should clear cooldowns and spells");
        leave(player);
        helper.succeed();
    }

    /**
     * Puts a fresh spell book of the given tier into the player's main hand.
     */
    static ItemStack holdBook(ServerPlayer player, String tier) {
        Item item = BuiltInRegistries.ITEM.get(MagicBoom.id(tier + "_spell_book"));
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    public static void selectSetsTheComponent(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "coal");

        boolean selected = SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("light"));

        expect(helper, selected, "selecting light in a coal book should work");
        expect(helper, MagicBoom.id("light").equals(book.get(ModDataComponents.SELECTED_SPELL.get())),
                "the book should remember light, has " + book.get(ModDataComponents.SELECTED_SPELL.get()));

        // Tuning: refused on a low tier book, held inside the limits on a high one, and cheaper to cast.
        com.magicboom.book.Tuning low = new com.magicboom.book.Tuning(1, 1, 1);
        expect(helper, !SpellBookItem.tune(player, InteractionHand.MAIN_HAND, MagicBoom.id("bolt"), low), "a coal book cannot be tuned");
        ItemStack gold = holdBook(player, "gold");
        expect(helper, SpellBookItem.tune(player, InteractionHand.MAIN_HAND, MagicBoom.id("bolt"), low), "a gold book can be tuned");
        com.magicboom.book.Tuning saved = gold.get(ModDataComponents.BOOK_TUNING.get()).get(MagicBoom.id("bolt"));
        expect(helper, saved.power() == 38 && saved.range() == 50 && saved.duration() == 100, "limits should hold, got " + saved);
        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("bolt"));
        double before = com.magicboom.mana.ManaService.get(player).current();
        com.magicboom.spell.SpellCaster.castBook(player, InteractionHand.MAIN_HAND);
        double spent = before - com.magicboom.mana.ManaService.get(player).current();
        int full = com.magicboom.spell.SpellRegistry.INSTANCE.get(MagicBoom.id("bolt")).orElseThrow().manaCost();
        expect(helper, spent > 0 && spent < full, "a tuned bolt costs less than " + full + ", spent " + spent);

        // A standing shrine is a protected place (the mock player counts as creative, so ask the place).
        com.magicboom.world.ShrineRegistry.get(player.server).registerIfAbsent(
                com.magicboom.world.ShrineRecord.fresh(helper.absolutePos(new net.minecraft.core.BlockPos(0, 40, 0)), net.minecraft.world.level.block.Rotation.NONE));
        expect(helper, com.magicboom.world.SchoolSites.inShrine(player.server, helper.absolutePos(new net.minecraft.core.BlockPos(0, 40, 0)).offset(4, 1, 3)),
                "the shrine altar is protected");
        // The registry is shared and saved: leave the fake shrine collapsed.
        com.magicboom.world.ShrineRegistry.get(player.server).update(new com.magicboom.world.ShrineRecord(
                helper.absolutePos(new net.minecraft.core.BlockPos(0, 40, 0)), net.minecraft.world.level.block.Rotation.NONE, true,
                com.magicboom.npc.KeeperDialogue.Portal.NONE));
        leave(player);
        helper.succeed();
    }

    public static void selectRefusesSpellNotInBook(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "coal");

        boolean selected = SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("mend"));

        expect(helper, !selected, "mend is not written in the coal book");
        expect(helper, book.get(ModDataComponents.SELECTED_SPELL.get()) == null, "the selection must not change");
        leave(player);
        helper.succeed();
    }

    public static void selectChecksTheCurrentHand(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        holdBook(player, "coal");
        // The book was swapped out after the screen opened.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));

        boolean selected = SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("light"));

        expect(helper, !selected, "a stick is not a spell book");
        leave(player);
        helper.succeed();
    }

    public static void defaultSelectionIsFirstVisibleEntry(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "coal");
        SpellBook coal = SpellBookRegistry.INSTANCE.get(MagicBoom.id("coal_spell_book")).orElseThrow();

        ResourceLocation selected = SpellBookItem.selectedEntry(book, coal, SpellRegistry.INSTANCE).orElseThrow().spell();

        expect(helper, MagicBoom.id("bolt").equals(selected), "an untouched coal book should select bolt, got " + selected);
        leave(player);
        helper.succeed();
    }

    public static void coalBoltDealsItsFullDamage(GameTestHelper helper) {
        // The coal book casts bolt at MAX, the top of its 0.6-1.0 range: 4 damage x 1.0.
        Villager target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        float before = target.getHealth();
        ServerPlayer player = caster(helper);
        holdBook(player, "coal");

        CastResult result = SpellCaster.castBook(player, InteractionHand.MAIN_HAND);

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        helper.succeedWhen(() -> {
            expect(helper, Math.abs(before - target.getHealth() - 4.0F) < 0.01F,
                    "the target should lose 4 HP, health " + before + " -> " + target.getHealth());
            leave(player);
        });
    }

    public static void ironMendHealsUnlearned(GameTestHelper helper) {
        // Nothing learned: the book speaks the spell itself. Iron casts mend at MAX = 1.25.
        ServerPlayer player = caster(helper);
        holdBook(player, "iron");
        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("mend"));
        player.setHealth(10.0F);

        CastResult result = SpellCaster.castBook(player, InteractionHand.MAIN_HAND);

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.getHealth() == 15.0F, "health should be 15, was " + player.getHealth());
        expect(helper, ManaService.get(player).current() == 5.0, "mend should cost 5 mana");
        leave(player);
        helper.succeed();
    }

    public static void bookCooldownBlocksVerbal(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        holdBook(player, "iron");
        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("mend"));
        player.setHealth(4.0F);

        SpellCaster.castBook(player, InteractionHand.MAIN_HAND);
        CastResult verbal = SpellCaster.castVerbal(player, "Emenda");

        expect(helper, verbal == CastResult.ON_COOLDOWN, "the book cast should start mend's cooldown, got " + verbal);
        leave(player);
        helper.succeed();
    }

    public static void bookSetsItemCooldown(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "coal");

        SpellCaster.castBook(player, InteractionHand.MAIN_HAND);

        expect(helper, player.getCooldowns().isOnCooldown(book.getItem()), "the book should show the vanilla cooldown");
        leave(player);
        helper.succeed();
    }

    public static void sneakUseDoesNotCast(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "coal");
        player.setShiftKeyDown(true);

        book.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        expect(helper, ManaService.get(player).current() == 10.0, "sneak + right-click opens the screen and must not cast");
        expect(helper, !player.getCooldowns().isOnCooldown(book.getItem()), "no cooldown without a cast");
        leave(player);
        helper.succeed();
    }

    public static void useCastsTheSelectedSpell(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "iron");
        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("mend"));
        player.setHealth(10.0F);

        book.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        expect(helper, player.getHealth() == 15.0F, "right-click should cast mend, health " + player.getHealth());
        leave(player);
        helper.succeed();
    }

    public static void removedSelectionFallsBack(GameTestHelper helper) {
        // The stored selection names a spell that is not loaded (removed by a datapack reload).
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "coal");
        book.set(ModDataComponents.SELECTED_SPELL.get(), MagicBoom.id("no_such_spell"));

        CastResult result = SpellCaster.castBook(player, InteractionHand.MAIN_HAND);

        expect(helper, result == CastResult.SUCCESS, "the book should fall back to bolt, got " + result);
        long boltCooldown = PlayerDataStore.get(player.serverLevel(), player.getUUID()).cooldownEnd(MagicBoom.id("bolt"));
        expect(helper, boltCooldown > now(helper), "bolt should have been cast");
        leave(player);
        helper.succeed();
    }

    public static void everyBookHasARecipe(GameTestHelper helper) {
        // docs/books.md section 2: book + coal, then each tier from the one below plus a material.
        String[][] recipes = {
                {"coal", "minecraft:book", "minecraft:coal"},
                {"iron", "magicboom:coal_spell_book", "minecraft:iron_ingot"},
                {"gold", "magicboom:iron_spell_book", "minecraft:gold_ingot"},
                {"diamond", "magicboom:gold_spell_book", "minecraft:diamond"},
                {"netherite", "magicboom:diamond_spell_book", "minecraft:netherite_ingot"},
        };
        for (String[] recipe : recipes) {
            ResourceLocation id = MagicBoom.id(recipe[0] + "_spell_book");
            RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(id).orElse(null);
            expect(helper, holder != null, "missing recipe " + id);
            ItemStack result = holder.value().getResultItem(helper.getLevel().registryAccess());
            expect(helper, BuiltInRegistries.ITEM.getKey(result.getItem()).equals(id), id + " makes " + result);
            List<Ingredient> ingredients = holder.value().getIngredients();
            expect(helper, ingredients.size() == 2, id + " should take two ingredients");
            for (int i = 1; i < 3; i++) {
                Item needed = BuiltInRegistries.ITEM.get(ResourceLocation.parse(recipe[i]));
                expect(helper, ingredients.stream().anyMatch(ingredient -> ingredient.test(new ItemStack(needed))),
                        id + " should take " + recipe[i]);
            }
        }
        helper.succeed();
    }

    public static void switchingSpellClearsTheBookCooldown(GameTestHelper helper) {
        // The vanilla overlay follows the selected spell: after mend, picking bolt frees the book.
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "iron");
        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("mend"));
        player.setHealth(10.0F);
        SpellCaster.castBook(player, InteractionHand.MAIN_HAND);
        expect(helper, player.getCooldowns().isOnCooldown(book.getItem()), "mend should put the book on cooldown");

        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("bolt"));

        expect(helper, !player.getCooldowns().isOnCooldown(book.getItem()), "bolt is ready, so the book must be usable");
        CastResult result = SpellCaster.castBook(player, InteractionHand.MAIN_HAND);
        expect(helper, result == CastResult.SUCCESS, "bolt should cast, got " + result);
        leave(player);
        helper.succeed();
    }

    public static void selectingACoolingSpellShowsItsCooldown(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ItemStack book = holdBook(player, "iron");
        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("mend"));
        player.setHealth(10.0F);
        SpellCaster.castBook(player, InteractionHand.MAIN_HAND);
        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("bolt"));

        SpellBookItem.select(player, InteractionHand.MAIN_HAND, MagicBoom.id("mend"));

        expect(helper, player.getCooldowns().isOnCooldown(book.getItem()), "back on mend, the book shows its cooldown again");
        leave(player);
        helper.succeed();
    }

    /**
     * A survival caster at the given helper x and z on the floor, with the given yaw (-90 looks
     * east, +X), who has learned the given spells.
     */
    static ServerPlayer casterAt(GameTestHelper helper, double x, double z, float yaw, String... learned) {
        ServerPlayer player = caster(helper, learned);
        Vec3 position = helper.absoluteVec(new Vec3(x, 2.0, z));
        player.moveTo(position.x, position.y, position.z, yaw, 0.0F);
        return player;
    }

    static Husk standingHusk(GameTestHelper helper, float x, float z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, x, 2.0F, z);
    }

    public static void forcePushHurtsAndPushesAhead(GameTestHelper helper) {
        Villager ahead = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 3.5F, 2.0F, 6.5F);
        float before = ahead.getHealth();
        double startX = ahead.getX();
        ServerPlayer player = caster(helper, "force_push");

        CastResult result = SpellCaster.castVerbal(player, "Impelle");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ahead.getHealth() == before - 2.0F, "the push should deal 2, health " + before + " -> " + ahead.getHealth());
        helper.runAfterDelay(30, () -> {
            double moved = ahead.getX() - startX;
            expect(helper, moved >= 3.0 && moved <= 9.0, "a 6-block push should move the villager about 6 blocks east, moved " + moved);
            leave(player);
            helper.succeed();
        });
    }

    public static void forcePushIgnoresWhatIsBehind(GameTestHelper helper) {
        Villager behind = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 3.5F, 2.0F, 6.5F);
        Villager ahead = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 8.5F, 2.0F, 6.5F);
        float before = behind.getHealth();
        ServerPlayer player = casterAt(helper, 6.5, 6.5, -90.0F, "force_push");

        SpellCaster.castVerbal(player, "Impelle");

        expect(helper, behind.getHealth() == before, "the cone must not reach behind the caster");
        expect(helper, ahead.getHealth() < ahead.getMaxHealth(), "the villager ahead should be hit");
        leave(player);
        helper.succeed();
    }

    public static void forcePushWithNothingAheadStillCasts(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "force_push");

        CastResult result = SpellCaster.castVerbal(player, "Impelle");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ManaService.get(player).current() < 10.0, "an empty area spell is still paid for");
        leave(player);
        helper.succeed();
    }

    public static void fireBurstBurnsAndHurts(GameTestHelper helper) {
        Villager ahead = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 3.5F, 2.0F, 6.5F);
        float before = ahead.getHealth();
        ServerPlayer player = caster(helper, "fire_burst");

        CastResult result = SpellCaster.castVerbal(player, "Erumpere");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ahead.getHealth() == before - 6.0F, "fire_burst should deal 6, health " + before + " -> " + ahead.getHealth());
        expect(helper, ahead.isOnFire(), "fire_burst should set the target on fire");
        leave(player);
        helper.succeed();
    }

    public static void fireBurstSparesPlayersWithoutPvp(GameTestHelper helper) {
        ServerPlayer target = casterAt(helper, 3.5, 6.5, 90.0F);
        ServerPlayer player = caster(helper, "fire_burst");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.getLevel().getServer().setPvpAllowed(false);
            float before = target.getHealth();

            SpellCaster.castVerbal(player, "Erumpere");

            helper.getLevel().getServer().setPvpAllowed(true);
            expect(helper, target.getHealth() == before, "PvP is off, the player must not be hurt");
            expect(helper, !target.isOnFire(), "PvP is off, the player must not burn");
            leave(player);
            leave(target);
            helper.succeed();
        });
    }

    public static void shatterIgnoresHalfTheArmor(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        husk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        husk.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        husk.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        ServerPlayer player = caster(helper, "shatter");
        helper.runAfterDelay(1, () -> {
            float before = husk.getHealth();
            DamageSource source = helper.getLevel().damageSources().indirectMagic(player, player);
            float armor = husk.getArmorValue();
            float toughness = (float) husk.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
            float expected = CombatRules.getDamageAfterAbsorb(husk, 8.0F, source, armor * 0.5F, toughness);
            float fullArmor = CombatRules.getDamageAfterAbsorb(husk, 8.0F, source, armor, toughness);

            CastResult result = SpellCaster.castVerbal(player, "Comminuere");

            float dealt = before - husk.getHealth();
            expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
            expect(helper, Math.abs(dealt - expected) < 0.01F, "shatter should deal " + expected + " through half the armor, dealt " + dealt);
            expect(helper, dealt > fullArmor, "shatter must beat a full-armor hit of " + fullArmor);
            leave(player);
            helper.succeed();
        });
    }

    public static void thunderStrikesWithoutFire(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        float before = husk.getHealth();
        ServerPlayer player = caster(helper, "thunder");

        CastResult result = SpellCaster.castVerbal(player, "Tonitru");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        // A husk has 2 points of natural armor, which spell damage now respects.
        float expected = afterFullArmor(helper, husk, player, 10.0F);
        expect(helper, Math.abs(before - husk.getHealth() - expected) < 0.01F,
                "thunder should deal " + expected + ", health " + before + " -> " + husk.getHealth());
        helper.runAfterDelay(10, () -> {
            expect(helper, !husk.isOnFire(), "the lightning is only a visual; the target must not burn");
            for (BlockPos pos : BlockPos.betweenClosed(4, 2, 4, 9, 3, 9)) {
                expect(helper, !helper.getBlockState(pos).is(Blocks.FIRE), "the lightning must not start fires at " + pos);
            }
            leave(player);
            helper.succeed();
        });
    }

    public static void thunderNeedsATarget(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "thunder");

        CastResult result = SpellCaster.castVerbal(player, "Tonitru");

        expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "a miss must not cost mana");
        leave(player);
        helper.succeed();
    }

    static boolean hasEffect(LivingEntity entity, Holder<MobEffect> effect, int amplifier) {
        MobEffectInstance instance = entity.getEffect(effect);
        return instance != null && instance.getAmplifier() == amplifier;
    }

    public static void bindRootsTheTarget(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper, "bind");

        CastResult result = SpellCaster.castVerbal(player, "Vincire");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, hasEffect(husk, MobEffects.MOVEMENT_SLOWDOWN, 9), "the target should be rooted (slowness 9)");
        leave(player);
        helper.succeed();
    }

    public static void levitateLiftsTheTarget(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper, "levitate");

        SpellCaster.castVerbal(player, "Subvolo");

        expect(helper, husk.hasEffect(MobEffects.LEVITATION), "the target should levitate");
        expect(helper, !player.hasEffect(MobEffects.LEVITATION), "the caster stays on the ground");
        leave(player);
        helper.succeed();
    }

    public static void levitateLiftsTheCasterWithNothingAhead(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "levitate");

        CastResult result = SpellCaster.castVerbal(player, "Subvolo");

        expect(helper, result == CastResult.SUCCESS, "with nothing in reach the caster rises, got " + result);
        expect(helper, player.hasEffect(MobEffects.LEVITATION), "the caster should levitate");
        leave(player);
        helper.succeed();
    }

    public static void revealMakesNearbyMobsGlow(GameTestHelper helper) {
        Husk near = standingHusk(helper, 6.5F, 6.5F);
        // Outside the test area, 19 blocks away: beyond the 16-block radius.
        Husk far = standingHusk(helper, 20.5F, 6.5F);
        ServerPlayer player = caster(helper, "reveal");

        CastResult result = SpellCaster.castVerbal(player, "Ostendo");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, near.hasEffect(MobEffects.GLOWING), "a mob 5 blocks away should glow");
        expect(helper, !far.hasEffect(MobEffects.GLOWING), "a mob 19 blocks away is out of range");
        expect(helper, !player.hasEffect(MobEffects.GLOWING), "the caster does not glow");
        far.discard();
        leave(player);
        helper.succeed();
    }

    public static void veilMakesTheCasterInvisible(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "veil");

        CastResult result = SpellCaster.castVerbal(player, "Velum");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.hasEffect(MobEffects.INVISIBILITY), "the caster should be invisible");
        leave(player);
        helper.succeed();
    }

    public static void cleanseRemovesOnlyHarmfulEffects(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "cleanse");
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));

        CastResult result = SpellCaster.castVerbal(player, "Purga");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, !player.hasEffect(MobEffects.POISON), "poison should be gone");
        expect(helper, player.hasEffect(MobEffects.REGENERATION), "regeneration is not harmful and stays");
        leave(player);
        helper.succeed();
    }

    public static void cleanseWithNothingToRemoveCostsNothing(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "cleanse");

        CastResult result = SpellCaster.castVerbal(player, "Purga");

        expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "nothing to cleanse must not cost mana");
        leave(player);
        helper.succeed();
    }

    /**
     * An iron door at helper (3, 2..3, 6) facing west, toward a caster standing west of it.
     */
    static BlockPos ironDoor(GameTestHelper helper, boolean open) {
        BlockState lower = Blocks.IRON_DOOR.defaultBlockState()
                .setValue(DoorBlock.FACING, Direction.WEST)
                .setValue(DoorBlock.OPEN, open)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        helper.setBlock(3, 2, 6, lower);
        helper.setBlock(3, 3, 6, lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        return new BlockPos(3, 2, 6);
    }

    static boolean doorOpen(GameTestHelper helper) {
        return helper.getBlockState(new BlockPos(3, 2, 6)).getValue(DoorBlock.OPEN);
    }

    /**
     * Moves the caster sideways so they look straight at the door's panel, wherever it sits in the
     * block (an open door's panel is along one edge).
     */
    static void faceDoorPanel(GameTestHelper helper, ServerPlayer player) {
        BlockPos door = helper.absolutePos(new BlockPos(3, 3, 6));
        AABB panel = helper.getLevel().getBlockState(door).getShape(helper.getLevel(), door).bounds();
        player.moveTo(player.getX(), player.getY(), door.getZ() + (panel.minZ + panel.maxZ) / 2.0, -90.0F, 0.0F);
    }

    public static void unlockOpensAnIronDoor(GameTestHelper helper) {
        ironDoor(helper, false);
        ServerPlayer player = caster(helper, "unlock");
        faceDoorPanel(helper, player);

        CastResult result = SpellCaster.castVerbal(player, "Resera");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, doorOpen(helper), "the iron door should be open");
        leave(player);
        helper.succeed();
    }

    public static void unlockClosesAnOpenDoor(GameTestHelper helper) {
        ironDoor(helper, true);
        ServerPlayer player = caster(helper, "unlock");
        faceDoorPanel(helper, player);

        CastResult result = SpellCaster.castVerbal(player, "Resera");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, !doorOpen(helper), "the iron door should be closed");
        leave(player);
        helper.succeed();
    }

    public static void unlockRespectsAdventureMode(GameTestHelper helper) {
        ironDoor(helper, false);
        ServerPlayer player = caster(helper, "unlock");
        player.setGameMode(GameType.ADVENTURE);
        faceDoorPanel(helper, player);

        CastResult result = SpellCaster.castVerbal(player, "Resera");

        expect(helper, result == CastResult.NO_TARGET, "adventure players must not open doors by magic, got " + result);
        expect(helper, !doorOpen(helper), "the door must stay closed");
        leave(player);
        helper.succeed();
    }

    public static void unlockIgnoresOtherBlocks(GameTestHelper helper) {
        helper.setBlock(3, 2, 6, Blocks.STONE);
        helper.setBlock(3, 3, 6, Blocks.STONE);
        ServerPlayer player = caster(helper, "unlock");

        CastResult result = SpellCaster.castVerbal(player, "Resera");

        expect(helper, result == CastResult.NO_TARGET, "stone is not a door, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "a miss must not cost mana");
        leave(player);
        helper.succeed();
    }

    public static void everyBookShowsItsFullContents(GameTestHelper helper) {
        // Every listed spell has the book casting path, so nothing in a bundled book is hidden.
        int[] sizes = {3, 9, 22, 47, 61};
        String[] tiers = {"coal", "iron", "gold", "diamond", "netherite"};
        for (int i = 0; i < tiers.length; i++) {
            SpellBook book = SpellBookRegistry.INSTANCE.get(MagicBoom.id(tiers[i] + "_spell_book")).orElseThrow();
            int visible = book.visibleEntries(SpellRegistry.INSTANCE).size();
            expect(helper, visible == sizes[i], tiers[i] + " book should show " + sizes[i] + " spells, shows " + visible);
        }
        helper.succeed();
    }

    /**
     * Casts at a second player standing 5 blocks east with PvP off, once spawn protection is over,
     * and hands both players to the check. Everything runs within one tick, so PvP is back on before
     * any other test in the batch runs.
     */
    static void castAtPlayerWithoutPvp(GameTestHelper helper, String spell, String incantation,
                                       java.util.function.BiConsumer<ServerPlayer, CastResult> check) {
        ServerPlayer target = casterAt(helper, 6.5, 6.5, 90.0F);
        ServerPlayer player = caster(helper, spell);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.getLevel().getServer().setPvpAllowed(false);
            CastResult result = SpellCaster.castVerbal(player, incantation);
            helper.getLevel().getServer().setPvpAllowed(true);
            check.accept(target, result);
            expect(helper, !player.hasEffect(MobEffects.LEVITATION), "the caster must not be lifted instead");
            leave(player);
            leave(target);
            helper.succeed();
        });
    }

    public static void forcePushSparesPlayersWithoutPvp(GameTestHelper helper) {
        castAtPlayerWithoutPvp(helper, "force_push", "Impelle", (target, result) -> {
            Vec3 motion = target.getDeltaMovement();
            expect(helper, Math.abs(motion.x) < 0.01 && Math.abs(motion.z) < 0.01,
                    "PvP is off, the player must not be pushed; motion " + motion);
            expect(helper, result == CastResult.SUCCESS, "the cast still goes off, got " + result);
        });
    }

    public static void bindSparesPlayersWithoutPvp(GameTestHelper helper) {
        castAtPlayerWithoutPvp(helper, "bind", "Vincire", (target, result) -> {
            expect(helper, !target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "PvP is off, the player must not be rooted");
            expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        });
    }

    public static void levitateAtProtectedPlayerFails(GameTestHelper helper) {
        castAtPlayerWithoutPvp(helper, "levitate", "Subvolo", (target, result) -> {
            expect(helper, !target.hasEffect(MobEffects.LEVITATION), "PvP is off, the player must not be lifted");
            expect(helper, result == CastResult.NO_TARGET, "aiming at a protected player is a miss, got " + result);
        });
    }

    static Husk armoredHusk(GameTestHelper helper, float x, float z) {
        Husk husk = standingHusk(helper, x, z);
        husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        husk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        husk.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        husk.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        return husk;
    }

    /**
     * What vanilla's armor formula leaves of the given damage against the husk's full armor.
     */
    static float afterFullArmor(GameTestHelper helper, Husk husk, ServerPlayer player, float damage) {
        DamageSource source = helper.getLevel().damageSources().indirectMagic(player, player);
        return CombatRules.getDamageAfterAbsorb(husk, damage, source, husk.getArmorValue(),
                (float) husk.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
    }

    public static void thunderIsReducedByArmor(GameTestHelper helper) {
        // Spells take armor into account; only shatter pierces part of it.
        Husk husk = armoredHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper, "thunder");
        helper.runAfterDelay(1, () -> {
            float before = husk.getHealth();
            float expected = afterFullArmor(helper, husk, player, 10.0F);

            SpellCaster.castVerbal(player, "Tonitru");

            float dealt = before - husk.getHealth();
            expect(helper, Math.abs(dealt - expected) < 0.01F, "thunder through diamond armor should deal " + expected + ", dealt " + dealt);
            leave(player);
            helper.succeed();
        });
    }

    public static void boltIsReducedByArmor(GameTestHelper helper) {
        Husk husk = armoredHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper, "bolt");
        helper.runAfterDelay(1, () -> {
            float before = husk.getHealth();
            float expected = afterFullArmor(helper, husk, player, 4.0F);

            SpellCaster.castVerbal(player, "Pessulus");

            helper.runAfterDelay(10, () -> {
                float dealt = before - husk.getHealth();
                expect(helper, Math.abs(dealt - expected) < 0.01F, "bolt through diamond armor should deal " + expected + ", dealt " + dealt);
                leave(player);
                helper.succeed();
            });
        });
    }

    public static void shatterBeatsThunderOnHeavyArmor(GameTestHelper helper) {
        // The point of shatter: per point of base damage it gets through armor better.
        Husk husk = armoredHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper, "shatter");
        helper.runAfterDelay(1, () -> {
            float thunderShare = afterFullArmor(helper, husk, player, 10.0F) / 10.0F;
            float before = husk.getHealth();

            SpellCaster.castVerbal(player, "Comminuere");

            float shatterShare = (before - husk.getHealth()) / 8.0F;
            expect(helper, shatterShare > thunderShare, "shatter should keep more of its damage than an armor-bound spell: "
                    + shatterShare + " vs " + thunderShare);
            leave(player);
            helper.succeed();
        });
    }

    public static void unlockRespectsClaims(GameTestHelper helper) {
        ironDoor(helper, false);
        ServerPlayer player = caster(helper, "unlock");
        faceDoorPanel(helper, player);

        ClaimDenial.use = true;
        CastResult result;
        try {
            result = SpellCaster.castVerbal(player, "Resera");
        } finally {
            ClaimDenial.use = false;
        }

        expect(helper, result == CastResult.NO_TARGET, "a claimed door must not open by magic, got " + result);
        expect(helper, !doorOpen(helper), "the door must stay closed");
        expect(helper, ManaService.get(player).current() == 10.0, "a refused unlock must not cost mana");
        leave(player);
        helper.succeed();
    }

    public static void lightRespectsClaimedUse(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "light");
        lookAtFloorThreeAhead(player);

        ClaimDenial.use = true;
        CastResult result;
        try {
            result = SpellCaster.castVerbal(player, "Lux");
        } finally {
            ClaimDenial.use = false;
        }

        expect(helper, result == CastResult.NO_TARGET, "no light in a claim, got " + result);
        helper.assertBlockPresent(Blocks.AIR, 4, 2, 6);
        leave(player);
        helper.succeed();
    }

    public static void lightRespectsClaimedPlace(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "light");
        lookAtFloorThreeAhead(player);

        ClaimDenial.place = true;
        CastResult result;
        try {
            result = SpellCaster.castVerbal(player, "Lux");
        } finally {
            ClaimDenial.place = false;
        }

        expect(helper, result == CastResult.NO_TARGET, "a refused placement is a miss, got " + result);
        helper.assertBlockPresent(Blocks.AIR, 4, 2, 6);
        expect(helper, ManaService.get(player).current() == 10.0, "a refused light must not cost mana");
        leave(player);
        helper.succeed();
    }

    // ---- Wand-only bolt variants ----

    /**
     * Casts a loaded spell straight through {@link SpellCaster#applySpell}, skipping the checks of
     * a casting path; used for wand-only spells before wands exist in a test.
     */
    static CastResult castSpellDirect(GameTestHelper helper, ServerPlayer player, String id, double power) {
        Spell spell = SpellRegistry.INSTANCE.get(MagicBoom.id(id)).orElseThrow();
        return SpellCaster.applySpell(player, spell, now(helper), power, 1.0);
    }

    /**
     * Fires a variant at a villager five blocks ahead and checks it once the bolt has landed.
     */
    static void variantAtVillager(GameTestHelper helper, String id, Consumer<Villager> check) {
        Villager target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);
        CastResult result = castSpellDirect(helper, player, id, 1.0);
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        helper.succeedWhen(() -> {
            check.accept(target);
            leave(player);
        });
    }

    public static void boltFireIgnites(GameTestHelper helper) {
        variantAtVillager(helper, "bolt_fire", target ->
                expect(helper, target.getRemainingFireTicks() > 0, "bolt_fire should set the target on fire"));
    }

    public static void boltFrostSlows(GameTestHelper helper) {
        variantAtVillager(helper, "bolt_frost", target ->
                expect(helper, target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "bolt_frost should slow the target"));
    }

    public static void boltLightningDealsFive(GameTestHelper helper) {
        variantAtVillager(helper, "bolt_lightning", target ->
                expect(helper, target.getHealth() == target.getMaxHealth() - 5.0F, "bolt_lightning should deal 5, health " + target.getHealth()));
    }

    public static void boltArcanePiercesQuarterArmor(GameTestHelper helper) {
        Husk husk = armoredHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper);
        helper.runAfterDelay(1, () -> {
            float before = husk.getHealth();
            DamageSource source = helper.getLevel().damageSources().indirectMagic(player, player);
            float expected = CombatRules.getDamageAfterAbsorb(husk, 4.0F, source, husk.getArmorValue() * 0.75F,
                    (float) husk.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
            float fullArmor = afterFullArmor(helper, husk, player, 4.0F);

            castSpellDirect(helper, player, "bolt_arcane", 1.0);

            helper.runAfterDelay(10, () -> {
                float dealt = before - husk.getHealth();
                expect(helper, Math.abs(dealt - expected) < 0.01F, "bolt_arcane should deal " + expected + ", dealt " + dealt);
                expect(helper, dealt > fullArmor, "bolt_arcane should beat a plain bolt's " + fullArmor);
                leave(player);
                helper.succeed();
            });
        });
    }

    public static void boltVariantSparesPlayersWithoutPvp(GameTestHelper helper) {
        ServerPlayer target = targetPlayer(helper);
        ServerPlayer player = caster(helper);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.getLevel().getServer().setPvpAllowed(false);
            float before = target.getHealth();
            castSpellDirect(helper, player, "bolt_frost", 1.0);
            helper.runAfterDelay(8, () -> {
                helper.getLevel().getServer().setPvpAllowed(true);
                expect(helper, target.getHealth() == before, "a protected player must not be hurt, " + before + " -> " + target.getHealth() + " by " + target.getLastDamageSource());
                expect(helper, !target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a protected player must not be slowed");
                leave(player);
                leave(target);
                helper.succeed();
            });
        });
    }

    // ---- disarm ----

    public static void disarmDropsAMobsSword(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 5.5F, 6.5F);
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        ServerPlayer player = caster(helper, "disarm");

        CastResult result = SpellCaster.castVerbal(player, "Dearmo");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, husk.getMainHandItem().isEmpty(), "the husk should no longer hold the sword");
        List<net.minecraft.world.entity.item.ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, husk.getBoundingBox().inflate(3.0),
                item -> item.getItem().is(Items.IRON_SWORD));
        expect(helper, dropped.size() == 1, "the sword should lie on the ground, found " + dropped.size());
        leave(player);
        helper.succeed();
    }

    public static void disarmEmptyHandedCostsNothing(GameTestHelper helper) {
        standingHusk(helper, 5.5F, 6.5F);
        ServerPlayer player = caster(helper, "disarm");

        CastResult result = SpellCaster.castVerbal(player, "Dearmo");

        expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "a refused disarm must not cost mana");
        leave(player);
        helper.succeed();
    }

    /**
     * Casts disarm at a player holding a stick, with PvP set as given, once both are past spawn
     * protection.
     */
    static void disarmAtPlayer(GameTestHelper helper, boolean pvp) {
        ServerPlayer target = targetPlayer(helper);
        target.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        ServerPlayer player = caster(helper, "disarm");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.getLevel().getServer().setPvpAllowed(pvp);
            CastResult result = SpellCaster.castVerbal(player, "Dearmo");
            helper.getLevel().getServer().setPvpAllowed(true);
            CastResult expected = pvp ? CastResult.SUCCESS : CastResult.NO_TARGET;
            expect(helper, result == expected, "expected " + expected + ", got " + result);
            expect(helper, target.getMainHandItem().isEmpty() == pvp, "the stick should " + (pvp ? "" : "not ") + "be dropped");
            leave(player);
            leave(target);
            helper.succeed();
        });
    }

    public static void disarmSparesPlayersWithoutPvp(GameTestHelper helper) {
        disarmAtPlayer(helper, false);
    }

    public static void disarmDropsAPlayersItemWithPvp(GameTestHelper helper) {
        disarmAtPlayer(helper, true);
    }

    // ---- Wands ----

    public static void every112WandIsRegistered(GameTestHelper helper) {
        expect(helper, com.magicboom.item.ModItems.WANDS.size() == 112, "expected 112 wands, got " + com.magicboom.item.ModItems.WANDS.size());
        for (com.magicboom.wand.WandSize size : com.magicboom.wand.WandSize.values()) {
            for (com.magicboom.wand.WandTexture texture : com.magicboom.wand.WandTexture.values()) {
                for (com.magicboom.wand.WandColor color : com.magicboom.wand.WandColor.values()) {
                    String id = "wand_" + size.getSerializedName() + "_" + texture.getSerializedName() + "_" + color.getSerializedName();
                    Item item = BuiltInRegistries.ITEM.get(MagicBoom.id(id));
                    expect(helper, item instanceof com.magicboom.wand.WandItem wand
                            && wand.size() == size && wand.texture() == texture && wand.color() == color, id + " is not the matching wand");
                    expect(helper, com.magicboom.wand.WandItem.of(size, texture, color).orElseThrow() == item, id + " lookup failed");
                }
            }
        }
        helper.succeed();
    }

    public static void everyWandPartLoads(GameTestHelper helper) {
        expect(helper, com.magicboom.wand.WandParts.INSTANCE.all().size() == 15 + 3,
                "expected 15 wand parts and the forbidden wand's 3, got " + com.magicboom.wand.WandParts.INSTANCE.all().size());
        for (com.magicboom.wand.WandPart part : com.magicboom.wand.WandParts.INSTANCE.all()) {
            expect(helper, SpellRegistry.INSTANCE.get(part.spell()).isPresent(), part.key() + " names unloaded spell " + part.spell());
        }
        Item wand = BuiltInRegistries.ITEM.get(MagicBoom.id("wand_medium_branchy_purple"));
        List<ResourceLocation> spells = com.magicboom.wand.WandParts.INSTANCE.spells((com.magicboom.wand.WandItem) wand).stream()
                .map(java.util.Optional::orElseThrow).toList();
        expect(helper, spells.equals(List.of(MagicBoom.id("fire_burst"), MagicBoom.id("levitate"), MagicBoom.id("bolt_arcane"))),
                "wand_medium_branchy_purple casts " + spells);
        helper.succeed();
    }

    // ---- Wand casting ----

    static ItemStack wand(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(MagicBoom.id(path)));
    }

    static com.magicboom.wand.WandState wandState(ServerPlayer player) {
        return player.getMainHandItem().get(ModDataComponents.WAND.get());
    }

    /**
     * Casts the active spell of a wand at a villager five blocks ahead and checks its health loss.
     */
    static void wandBoltAtVillager(GameTestHelper helper, ItemStack offhand, float expectedLoss) {
        Villager target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        float before = target.getHealth();
        ServerPlayer player = caster(helper, "bolt");
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_mini_thin_red"));
        player.setItemInHand(InteractionHand.OFF_HAND, offhand);

        CastResult result = SpellCaster.castWand(player, InteractionHand.MAIN_HAND);

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        helper.succeedWhen(() -> {
            float lost = before - target.getHealth();
            expect(helper, Math.abs(lost - expectedLoss) < 0.001F, "the target should lose " + expectedLoss + " HP, lost " + lost);
            leave(player);
        });
    }

    public static void miniWandBoltDealsSixTenths(GameTestHelper helper) {
        wandBoltAtVillager(helper, ItemStack.EMPTY, 2.4F);
    }

    public static void offhandIronBookAddsFivePercent(GameTestHelper helper) {
        wandBoltAtVillager(helper, new ItemStack(com.magicboom.item.ModItems.IRON_SPELL_BOOK.get()), 4.0F * 0.6F * 1.05F);
    }

    public static void largeWandCooldownIsLonger(GameTestHelper helper) {
        helper.spawnWithNoFreeWill(EntityType.HUSK, 6.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "thunder");
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_large_thin_red"));

        CastResult result = SpellCaster.castWand(player, InteractionHand.MAIN_HAND);

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        long end = PlayerDataStore.get(player.serverLevel(), player.getUUID()).cooldownEnd(MagicBoom.id("thunder"));
        expect(helper, end == now(helper) + 360, "thunder from a large wand should cool 360 ticks, ends in " + (end - now(helper)));
        expect(helper, player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem()), "the wand should show the cooldown");
        leave(player);
        helper.succeed();
    }

    public static void offhandBookIsPassiveWithAWand(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_mini_thin_red"));
        ItemStack book = new ItemStack(com.magicboom.item.ModItems.IRON_SPELL_BOOK.get());
        book.set(ModDataComponents.SELECTED_SPELL.get(), MagicBoom.id("bolt"));
        player.setItemInHand(InteractionHand.OFF_HAND, book);

        net.minecraft.world.InteractionResultHolder<ItemStack> used = book.use(helper.getLevel(), player, InteractionHand.OFF_HAND);

        expect(helper, used.getResult() == net.minecraft.world.InteractionResult.PASS, "the offhand book should pass, got " + used.getResult());
        expect(helper, ManaService.get(player).current() == 10.0, "a passive book must not cast");
        leave(player);
        helper.succeed();
    }

    public static void failedWandCastsWearTheWand(GameTestHelper helper) {
        // Nothing learned, so every cast is refused.
        ServerPlayer player = caster(helper);
        ItemStack stack = wand("wand_mini_thin_red");
        stack.set(ModDataComponents.WAND.get(), new com.magicboom.wand.WandState(3, 3, 0, 4, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        for (int i = 0; i < 3; i++) {
            SpellCaster.castWand(player, InteractionHand.MAIN_HAND);
        }
        expect(helper, wandState(player).equals(new com.magicboom.wand.WandState(3, 3, 3, 4, 0)), "three failures: " + wandState(player));
        CastResult result = SpellCaster.castWand(player, InteractionHand.MAIN_HAND);
        expect(helper, result == CastResult.NOT_LEARNED, "expected NOT_LEARNED, got " + result);
        expect(helper, wandState(player).equals(new com.magicboom.wand.WandState(2, 3, 0, 4, 0)), "four failures: " + wandState(player));
        leave(player);
        helper.succeed();
    }

    public static void brokenWandCannotCast(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "bolt");
        ItemStack stack = wand("wand_mini_thin_red");
        com.magicboom.wand.WandState broken = new com.magicboom.wand.WandState(0, 3, 1, 4, 0);
        stack.set(ModDataComponents.WAND.get(), broken);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        CastResult result = SpellCaster.castWand(player, InteractionHand.MAIN_HAND);

        expect(helper, result == CastResult.WAND_BROKEN, "expected WAND_BROKEN, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "a broken wand must not cost mana");
        expect(helper, wandState(player).equals(broken), "a broken wand's state must not change: " + wandState(player));
        leave(player);
        helper.succeed();
    }

    public static void givenWandStartsFull(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_small_thick_blue"));

        SpellCaster.castWand(player, InteractionHand.MAIN_HAND);

        com.magicboom.wand.WandState state = wandState(player);
        expect(helper, state != null && state.durability() == 3 && state.maxDurability() == 3 && state.failedCasts() == 1,
                "a fresh wand should be full with one failure: " + state);
        expect(helper, state.failThreshold() >= 4 && state.failThreshold() <= 6, "threshold should be rolled in 4-6: " + state);
        leave(player);
        helper.succeed();
    }

    public static void wandVariantSharesBoltCooldown(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "bolt");
        ItemStack stack = wand("wand_mini_thin_red");
        stack.set(ModDataComponents.WAND.get(), com.magicboom.wand.WandState.full(3).withSelected(2));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        expect(helper, SpellCaster.castVerbal(player, "Pessulus") == CastResult.SUCCESS, "the verbal bolt should cast");
        CastResult result = SpellCaster.castWand(player, InteractionHand.MAIN_HAND);

        expect(helper, result == CastResult.ON_COOLDOWN, "bolt_fire should share bolt's cooldown, got " + result);
        leave(player);
        helper.succeed();
    }

    // ---- Wand selection ----

    public static void wandSelectSetsTheSlot(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_mini_thin_red"));

        boolean selected = com.magicboom.wand.WandItem.select(player, InteractionHand.MAIN_HAND, 2);

        expect(helper, selected, "selecting slot 2 should work");
        expect(helper, wandState(player) != null && wandState(player).selected() == 2, "the wand should store slot 2: " + wandState(player));
        expect(helper, wandState(player).durability() == 3, "selecting must not change durability");
        leave(player);
        helper.succeed();
    }

    public static void wandSelectRefusesOutOfRange(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_mini_thin_red"));

        expect(helper, !com.magicboom.wand.WandItem.select(player, InteractionHand.MAIN_HAND, 3), "slot 3 does not exist");
        expect(helper, !com.magicboom.wand.WandItem.select(player, InteractionHand.MAIN_HAND, -1), "slot -1 does not exist");
        expect(helper, wandState(player) == null, "a refused selection must not change the stack");
        leave(player);
        helper.succeed();
    }

    public static void wandSelectChecksTheHand(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_mini_thin_red"));

        expect(helper, !com.magicboom.wand.WandItem.select(player, InteractionHand.OFF_HAND, 1), "the offhand holds no wand");
        leave(player);
        helper.succeed();
    }

    public static void wandSneakUseDoesNotCast(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "bolt");
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_mini_thin_red"));
        player.setShiftKeyDown(true);

        player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);

        expect(helper, ManaService.get(player).current() == 10.0, "sneak + use must not cast");
        expect(helper, wandState(player) == null, "sneak + use must not count as a failed cast");
        leave(player);
        helper.succeed();
    }

    // ---- Wand crafting table ----

    static com.magicboom.menu.WandCraftingMenu craftingMenu(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 6));
        helper.getLevel().setBlockAndUpdate(pos, com.magicboom.block.ModBlocks.WAND_CRAFTING_TABLE.get().defaultBlockState());
        return new com.magicboom.menu.WandCraftingMenu(0, player.getInventory(),
                net.minecraft.world.inventory.ContainerLevelAccess.create(helper.getLevel(), pos));
    }

    static void fill(com.magicboom.menu.WandCraftingMenu menu, Item first, Item second, Item third, int count) {
        menu.getSlot(0).set(new ItemStack(first, count));
        menu.getSlot(1).set(new ItemStack(second, count));
        menu.getSlot(2).set(new ItemStack(third, count));
    }

    public static void craftingMakesTheMatchingWand(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandCraftingMenu menu = craftingMenu(helper, player);
        fill(menu, branch(WandPlant.STEVIA), branch(WandPlant.ECHINACEA), Items.AMETHYST_SHARD, 2);

        ItemStack shown = menu.getSlot(com.magicboom.menu.WandCraftingMenu.RESULT_SLOT).getItem();
        expect(helper, BuiltInRegistries.ITEM.getKey(shown.getItem()).equals(MagicBoom.id("wand_mini_smooth_purple")),
                "expected wand_mini_smooth_purple, got " + shown);
        menu.clicked(com.magicboom.menu.WandCraftingMenu.RESULT_SLOT, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);

        expect(helper, menu.getCarried().is(shown.getItem()), "the wand should be on the cursor, got " + menu.getCarried());
        com.magicboom.wand.WandState state = menu.getCarried().get(ModDataComponents.WAND.get());
        expect(helper, state != null && state.durability() == 3 && state.maxDurability() == 3, "a crafted wand starts full: " + state);
        for (int slot = 0; slot < 3; slot++) {
            expect(helper, menu.getSlot(slot).getItem().getCount() == 1, "input " + slot + " should be used once");
        }
        leave(player);
        helper.succeed();
    }

    public static void wrongInputGivesNothing(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandCraftingMenu menu = craftingMenu(helper, player);
        fill(menu, branch(WandPlant.STEVIA), Items.DIRT, Items.AMETHYST_SHARD, 1);

        expect(helper, menu.getSlot(com.magicboom.menu.WandCraftingMenu.RESULT_SLOT).getItem().isEmpty(), "dirt is no texture material");
        leave(player);
        helper.succeed();
    }

    public static void vanillaWoodNoLongerMakesWands(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandCraftingMenu menu = craftingMenu(helper, player);
        fill(menu, Items.STICK, Items.CLAY_BALL, Items.AMETHYST_SHARD, 1);

        expect(helper, menu.getSlot(com.magicboom.menu.WandCraftingMenu.RESULT_SLOT).getItem().isEmpty(),
                "a stick and clay still make a wand");
        leave(player);
        helper.succeed();
    }

    public static void repairTableRefusesVanillaPlanks(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandRepairMenu menu = repairMenu(helper, player);

        expect(helper, !menu.getSlot(1).mayPlace(new ItemStack(Items.OAK_PLANKS)), "oak planks fit the repair slot");
        for (WandPlant plant : WandPlant.values()) {
            expect(helper, menu.getSlot(1).mayPlace(new ItemStack(planks(plant))), plant.id() + " planks do not fit the repair slot");
        }
        leave(player);
        helper.succeed();
    }

    public static void craftingTableReturnsInputsOnClose(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandCraftingMenu menu = craftingMenu(helper, player);
        fill(menu, branch(WandPlant.STEVIA), branch(WandPlant.FRAXINUS), Items.REDSTONE, 1);

        menu.removed(player);

        expect(helper, player.getInventory().countItem(branch(WandPlant.STEVIA)) == 1, "the branch should be back");
        expect(helper, player.getInventory().countItem(branch(WandPlant.FRAXINUS)) == 1, "the Fraxinus branch should be back");
        expect(helper, player.getInventory().countItem(Items.REDSTONE) == 1, "the redstone should be back");
        expect(helper, player.getInventory().countItem(BuiltInRegistries.ITEM.get(MagicBoom.id("wand_mini_thin_red"))) == 0,
                "closing must not hand out the wand");
        leave(player);
        helper.succeed();
    }

    public static void shiftClickCraftsOnce(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandCraftingMenu menu = craftingMenu(helper, player);
        fill(menu, branch(WandPlant.STEVIA), branch(WandPlant.FRAXINUS), Items.REDSTONE, 3);

        menu.quickMoveStack(player, com.magicboom.menu.WandCraftingMenu.RESULT_SLOT);

        Item wand = BuiltInRegistries.ITEM.get(MagicBoom.id("wand_mini_thin_red"));
        expect(helper, player.getInventory().countItem(wand) == 1, "one wand should be in the inventory, found " + player.getInventory().countItem(wand));
        expect(helper, menu.getSlot(0).getItem().getCount() == 2, "one set of inputs should be used");
        leave(player);
        helper.succeed();
    }

    public static void wandTablesHaveRecipes(GameTestHelper helper) {
        for (String table : List.of("wand_crafting_table", "wand_repair_table")) {
            ResourceLocation id = MagicBoom.id(table);
            RecipeHolder<?> holder = helper.getLevel().getRecipeManager().byKey(id).orElse(null);
            expect(helper, holder != null, "missing recipe " + id);
            ItemStack result = holder.value().getResultItem(helper.getLevel().registryAccess());
            expect(helper, BuiltInRegistries.ITEM.getKey(result.getItem()).equals(id), id + " makes " + result);
        }
        helper.succeed();
    }

    // ---- Wand repair table ----

    static com.magicboom.menu.WandRepairMenu repairMenu(GameTestHelper helper, ServerPlayer player) {
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 8));
        helper.getLevel().setBlockAndUpdate(pos, com.magicboom.block.ModBlocks.WAND_REPAIR_TABLE.get().defaultBlockState());
        return new com.magicboom.menu.WandRepairMenu(0, player.getInventory(),
                net.minecraft.world.inventory.ContainerLevelAccess.create(helper.getLevel(), pos));
    }

    static ItemStack wornWand(int durability, int selected) {
        ItemStack stack = wand("wand_medium_branchy_purple");
        stack.set(ModDataComponents.WAND.get(), new com.magicboom.wand.WandState(durability, 3, 1, 5, selected));
        return stack;
    }

    public static void repairRestoresAndConsumesPlanks(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandRepairMenu menu = repairMenu(helper, player);
        menu.getSlot(0).set(wornWand(0, 0));
        menu.getSlot(1).set(new ItemStack(planks(WandPlant.VITEX), 5));

        ItemStack shown = menu.getSlot(com.magicboom.menu.WandRepairMenu.RESULT_SLOT).getItem();
        com.magicboom.wand.WandState state = shown.get(ModDataComponents.WAND.get());
        expect(helper, state != null && state.durability() == 3, "a broken wand with 5 planks should come out full: " + state);
        menu.clicked(com.magicboom.menu.WandRepairMenu.RESULT_SLOT, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);

        expect(helper, menu.getCarried().get(ModDataComponents.WAND.get()).durability() == 3, "the repaired wand should be on the cursor");
        expect(helper, menu.getSlot(0).getItem().isEmpty(), "the worn wand should be used up");
        expect(helper, menu.getSlot(1).getItem().getCount() == 2, "three planks should be used, left " + menu.getSlot(1).getItem().getCount());
        leave(player);
        helper.succeed();
    }

    public static void repairKeepsTheSelection(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandRepairMenu menu = repairMenu(helper, player);
        menu.getSlot(0).set(wornWand(1, 2));
        menu.getSlot(1).set(new ItemStack(planks(WandPlant.CELTIS), 1));

        ItemStack shown = menu.getSlot(com.magicboom.menu.WandRepairMenu.RESULT_SLOT).getItem();
        expect(helper, shown.is(BuiltInRegistries.ITEM.get(MagicBoom.id("wand_medium_branchy_purple"))), "the wand keeps its kind: " + shown);
        expect(helper, shown.get(ModDataComponents.WAND.get()).equals(new com.magicboom.wand.WandState(2, 3, 1, 5, 2)),
                "only durability changes: " + shown.get(ModDataComponents.WAND.get()));
        leave(player);
        helper.succeed();
    }

    public static void fullWandIsNotRepaired(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.menu.WandRepairMenu menu = repairMenu(helper, player);
        menu.getSlot(0).set(wand("wand_mini_thin_red"));
        menu.getSlot(1).set(new ItemStack(planks(WandPlant.CELTIS), 3));

        expect(helper, menu.getSlot(com.magicboom.menu.WandRepairMenu.RESULT_SLOT).getItem().isEmpty(), "a full wand needs no repair");
        menu.removed(player);
        expect(helper, player.getInventory().countItem(planks(WandPlant.CELTIS)) == 3, "the planks should come back on close");
        expect(helper, player.getInventory().countItem(BuiltInRegistries.ITEM.get(MagicBoom.id("wand_mini_thin_red"))) == 1,
                "the wand should come back on close");
        leave(player);
        helper.succeed();
    }

    public static void cooldownRefusalShowsTheWandOverlay(GameTestHelper helper) {
        // A bolt cast by voice puts the mini wand's bolt on cooldown without touching the wand;
        // the first refused wand use must show the overlay, so held clicks stop reaching the server.
        ServerPlayer player = caster(helper, "bolt");
        player.setItemInHand(InteractionHand.MAIN_HAND, wand("wand_mini_thin_red"));
        SpellCaster.castVerbal(player, "Pessulus");

        CastResult result = SpellCaster.castWand(player, InteractionHand.MAIN_HAND);

        expect(helper, result == CastResult.ON_COOLDOWN, "expected ON_COOLDOWN, got " + result);
        expect(helper, player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem()),
                "the refused wand should show the cooldown overlay");
        leave(player);
        helper.succeed();
    }

    // ---- Wizard level and XP ----

    static com.magicboom.data.PlayerData data(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID());
    }

    static long today(GameTestHelper helper) {
        return helper.getLevel().getServer().overworld().getDayTime() / 24000L;
    }

    public static void successfulCastGivesXp(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "ward");

        CastResult result = SpellCaster.castVerbal(player, "Custodia");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, data(player).wizardXp() == 1, "a successful cast gives 1 XP, got " + data(player).wizardXp());
        leave(player);
        helper.succeed();
    }

    public static void failedCastGivesNoXp(GameTestHelper helper) {
        ServerPlayer player = caster(helper);

        SpellCaster.castVerbal(player, "Custodia");

        expect(helper, data(player).wizardXp() == 0, "a refused cast gives no XP");
        leave(player);
        helper.succeed();
    }

    public static void castXpStopsAtTheDailyCap(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        PlayerDataStore.setDailyCastXp(player.serverLevel(), player.getUUID(), today(helper), 99);

        com.magicboom.progression.WizardXp.castSucceeded(player);
        com.magicboom.progression.WizardXp.castSucceeded(player);

        expect(helper, data(player).dailyCastXp() == 100, "the day's cast XP stops at 100, got " + data(player).dailyCastXp());
        expect(helper, data(player).wizardXp() == 1, "only one XP fit under the cap, got " + data(player).wizardXp());
        leave(player);
        helper.succeed();
    }

    public static void castXpCapResetsNextDay(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        PlayerDataStore.setDailyCastXp(player.serverLevel(), player.getUUID(), today(helper) - 1, 100);

        com.magicboom.progression.WizardXp.castSucceeded(player);

        expect(helper, data(player).dailyCastXpDay() == today(helper) && data(player).dailyCastXp() == 1,
                "a new day starts a new count: " + data(player).dailyCastXp());
        expect(helper, data(player).wizardXp() == 1, "the cast should give XP on a new day");
        leave(player);
        helper.succeed();
    }

    public static void levelUpRaisesMaxMana(GameTestHelper helper) {
        ServerPlayer player = caster(helper);

        int gained = com.magicboom.progression.WizardXp.grant(player, 100);

        expect(helper, gained == 1 && data(player).wizardLevel() == 2, "100 XP should reach level 2");
        expect(helper, ManaService.get(player).max() == 11.0, "level 2 has 11 max mana, got " + ManaService.get(player).max());
        leave(player);
        helper.succeed();
    }

    public static void mistypeDamageFollowsLevel(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.progression.WizardXp.setLevel(player, 5);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            float before = player.getHealth();
            SpellCaster.castVerbal(player, "Nox");
            float lost = before - player.getHealth();
            expect(helper, Math.abs(lost - 0.6F) < 0.001F, "a level 5 mistype costs 0.6 HP, cost " + lost);
            leave(player);
            helper.succeed();
        });
    }

    public static void learnSourceWithXpGrantsTwenty(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        Spell bolt = SpellRegistry.INSTANCE.get(MagicBoom.id("bolt")).orElseThrow();
        com.magicboom.learning.LearningSource source = new com.magicboom.learning.LearningSource(MagicBoom.id("test"), true);

        boolean first = com.magicboom.learning.Learning.learn(player, bolt, source);
        boolean second = com.magicboom.learning.Learning.learn(player, bolt, source);

        expect(helper, first && !second, "learning is new once");
        expect(helper, data(player).wizardXp() == 20, "a new spell gives 20 XP once, got " + data(player).wizardXp());
        leave(player);
        helper.succeed();
    }

    public static void commandLearnGrantsNoXp(GameTestHelper helper) {
        ServerPlayer player = caster(helper);

        command(player, "magicboom learn @s all");

        expect(helper, data(player).hasLearned(MagicBoom.id("bolt")), "learn all should teach bolt");
        expect(helper, data(player).wizardXp() == 0, "an operator command gives no XP");
        leave(player);
        helper.succeed();
    }

    public static void learnRefusesVariants(GameTestHelper helper) {
        ServerPlayer player = caster(helper);

        command(player, "magicboom learn @s all");
        command(player, "magicboom learn @s magicboom:bolt_fire");

        expect(helper, !data(player).hasLearned(MagicBoom.id("bolt_fire")), "a variant is never stored as learned");
        leave(player);
        helper.succeed();
    }

    public static void levelCommandSetsLevel(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.progression.WizardXp.grant(player, 50);

        command(player, "magicboom level @s set 7");

        expect(helper, data(player).wizardLevel() == 7 && data(player).wizardXp() == 0, "level 7 with 0 XP expected");
        expect(helper, ManaService.get(player).max() == 13.0, "level 7 has 13 max mana, got " + ManaService.get(player).max());
        command(player, "magicboom xp @s add 400");
        expect(helper, data(player).wizardLevel() == 8, "400 XP should reach level 8, at " + data(player).wizardLevel());
        leave(player);
        helper.succeed();
    }

    // ---- Spell kills and the peaceful penalty ----

    static DamageSource spellHit(GameTestHelper helper, ServerPlayer player) {
        return com.magicboom.spell.effect.SpellDamage.spell(helper.getLevel(), player, player);
    }

    public static void spellKillGivesFiveXp(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        husk.setHealth(1.0F);
        ServerPlayer player = caster(helper, "thunder");

        CastResult result = SpellCaster.castVerbal(player, "Tonitru");

        expect(helper, result == CastResult.SUCCESS && husk.isDeadOrDying(), "thunder should kill the husk");
        expect(helper, data(player).wizardXp() == 6, "1 cast XP + 5 kill XP expected, got " + data(player).wizardXp());
        com.magicboom.data.PlayerDataStore.setDailyKillXp(helper.getLevel(), player.getUUID(),
                com.magicboom.progression.WizardXp.currentDay(player),
                com.magicboom.config.ServerConfigLoader.get().dailyKillXpCap());
        com.magicboom.progression.WizardXp.spellKill(player);
        expect(helper, data(player).wizardXp() == 6, "no kill XP past the daily cap, got " + data(player).wizardXp());
        leave(player);
        helper.succeed();
    }

    public static void swordKillGivesNoXp(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper);

        husk.hurt(helper.getLevel().damageSources().playerAttack(player), 100.0F);

        expect(helper, husk.isDeadOrDying(), "the husk should die");
        expect(helper, data(player).wizardXp() == 0, "a sword kill gives no wizard XP");
        leave(player);
        helper.succeed();
    }

    public static void spellKillOfAPlayerGivesNoXp(GameTestHelper helper) {
        ServerPlayer target = targetPlayer(helper);
        ServerPlayer player = caster(helper);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            target.setHealth(1.0F);
            target.hurt(spellHit(helper, player), 100.0F);
            expect(helper, target.isDeadOrDying(), "the target player should die");
            expect(helper, data(player).wizardXp() == 0, "killing a player gives no kill XP");
            leave(player);
            leave(target);
            helper.succeed();
        });
    }

    public static void villagerFirstHitCostsOne(GameTestHelper helper) {
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);

        com.magicboom.spell.effect.SpellDamage.deal(villager, spellHit(helper, player), 2.0F);

        expect(helper, data(player).forbiddenPoints() == 1, "the first spell hit on a villager costs 1, got " + data(player).forbiddenPoints());
        leave(player);
        helper.succeed();
    }

    public static void villagerHitTwiceThenKilledCostsTwo(GameTestHelper helper) {
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);

        com.magicboom.spell.effect.SpellDamage.deal(villager, spellHit(helper, player), 2.0F);
        villager.invulnerableTime = 0;
        com.magicboom.spell.effect.SpellDamage.deal(villager, spellHit(helper, player), 2.0F);
        villager.invulnerableTime = 0;
        com.magicboom.spell.effect.SpellDamage.deal(villager, spellHit(helper, player), 100.0F);

        expect(helper, villager.isDeadOrDying(), "the villager should die");
        expect(helper, data(player).forbiddenPoints() == 2, "first hit + kill = 2, got " + data(player).forbiddenPoints());
        expect(helper, data(player).wizardXp() == 5, "a villager is a mob: 5 kill XP, got " + data(player).wizardXp());
        leave(player);
        helper.succeed();
    }

    public static void swordKillAfterSpellHitCostsOne(GameTestHelper helper) {
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);

        com.magicboom.spell.effect.SpellDamage.deal(villager, spellHit(helper, player), 2.0F);
        villager.invulnerableTime = 0;
        villager.hurt(helper.getLevel().damageSources().playerAttack(player), 100.0F);

        expect(helper, villager.isDeadOrDying(), "the villager should die");
        expect(helper, data(player).forbiddenPoints() == 1, "only the spell hit counts, got " + data(player).forbiddenPoints());
        leave(player);
        helper.succeed();
    }

    public static void cowKillCostsNothing(GameTestHelper helper) {
        net.minecraft.world.entity.animal.Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 6.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper);

        cow.hurt(spellHit(helper, player), 100.0F);

        expect(helper, cow.isDeadOrDying(), "the cow should die");
        expect(helper, data(player).forbiddenPoints() == 0, "an animal is not villager-type");
        expect(helper, data(player).wizardXp() == 5, "any mob gives kill XP, got " + data(player).wizardXp());
        leave(player);
        helper.succeed();
    }

    public static void forbiddenSpellAddsItsPoints(GameTestHelper helper) {
        // A stand-in forbidden spell, cast directly so the shared registry stays untouched.
        JsonObject json = com.google.gson.JsonParser.parseString("""
                {"id": "magicboom:test_forbidden", "display_name": "Vetitum", "effect": "magicboom:heal",
                 "school": "umbra", "forbidden": true, "forbidden_points": 2, "target": "self", "mana_cost": 1,
                 "cooldown_ticks": 20, "heal": 1.0, "sound": "dark_cast", "allowed_sources": ["verbal"]}
                """).getAsJsonObject();
        Spell spell = Spell.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        ServerPlayer player = caster(helper);
        player.setHealth(10.0F);

        CastResult result = SpellCaster.applySpell(player, spell, now(helper), 1.0, 1.0);

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, data(player).forbiddenPoints() == 2, "the spell's 2 points should be added, got " + data(player).forbiddenPoints());
        leave(player);
        helper.succeed();
    }

    // ---- Dawn check ----

    public static void dawnCheckRunsOncePerDay(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        com.magicboom.progression.ForbiddenPoints.set(player, 4);
        List<Integer> tiers = new java.util.ArrayList<>();

        com.magicboom.progression.ForbiddenPoints.checkDawn(player, 100, (who, tier) -> tiers.add(tier));
        com.magicboom.progression.ForbiddenPoints.checkDawn(player, 100, (who, tier) -> tiers.add(tier));
        com.magicboom.progression.ForbiddenPoints.checkDawn(player, 101, (who, tier) -> tiers.add(tier));

        expect(helper, tiers.equals(List.of(2, 2)), "4 points fight tier 2 once per day, got " + tiers);
        expect(helper, data(player).lastForbiddenCheckDay() == 101, "the last check day should be stored");
        leave(player);
        helper.succeed();
    }

    public static void dawnCheckSkipsZeroPoints(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        List<Integer> tiers = new java.util.ArrayList<>();

        com.magicboom.progression.ForbiddenPoints.checkDawn(player, 100, (who, tier) -> tiers.add(tier));

        expect(helper, tiers.isEmpty(), "no points, no fight");
        expect(helper, data(player).lastForbiddenCheckDay() == 100, "the day still counts as checked");
        leave(player);
        helper.succeed();
    }

    public static void forbiddenCommandSetsPoints(GameTestHelper helper) {
        ServerPlayer player = caster(helper);

        command(player, "magicboom forbidden @s set 6");

        expect(helper, data(player).forbiddenPoints() == 6, "the command should set 6 points, got " + data(player).forbiddenPoints());
        leave(player);
        helper.succeed();
    }

    public static void invulnerableVillagerCostsNothing(GameTestHelper helper) {
        // A server's shop villager that cannot be hurt is not harmed, so it costs no points.
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        villager.setInvulnerable(true);
        ServerPlayer player = caster(helper);

        com.magicboom.spell.effect.SpellDamage.deal(villager, spellHit(helper, player), 2.0F);

        expect(helper, data(player).forbiddenPoints() == 0, "an unharmed villager costs nothing, got " + data(player).forbiddenPoints());
        leave(player);
        helper.succeed();
    }

    public static void dawnCheckSurvivesTimeGoingBack(GameTestHelper helper) {
        // /time set day after day 50 goes back to day 0; the checks must carry on from there.
        ServerPlayer player = caster(helper);
        com.magicboom.progression.ForbiddenPoints.set(player, 4);
        List<Integer> tiers = new java.util.ArrayList<>();
        com.magicboom.progression.ForbiddenPoints.checkDawn(player, 50, (who, tier) -> tiers.add(tier));

        com.magicboom.progression.ForbiddenPoints.checkDawn(player, 3, (who, tier) -> tiers.add(tier));
        com.magicboom.progression.ForbiddenPoints.checkDawn(player, 4, (who, tier) -> tiers.add(tier));

        expect(helper, tiers.equals(List.of(2, 2)), "day 50 and day 4 should fight, the jump back should not, got " + tiers);
        leave(player);
        helper.succeed();
    }

    static final List<String> BOLT_VARIANTS =
            List.of("bolt_fire", "bolt_frost", "bolt_venom", "bolt_lightning", "bolt_light", "bolt_shadow", "bolt_arcane");

    public static void variantsAreWandOnly(GameTestHelper helper) {
        for (String id : BOLT_VARIANTS) {
            Spell spell = SpellRegistry.INSTANCE.get(MagicBoom.id(id)).orElse(null);
            expect(helper, spell != null, id + " should be loaded");
            expect(helper, spell.displayName().isEmpty(), id + " must have no incantation");
            expect(helper, spell.allowedSources().equals(List.of(com.magicboom.spell.SpellSource.WAND)), id + " must be wand-only");
            expect(helper, spell.baseId().equals(MagicBoom.id("bolt")), id + " must be a bolt variant");
            for (SpellBook book : SpellBookRegistry.INSTANCE.all()) {
                expect(helper, book.visibleEntries(SpellRegistry.INSTANCE).stream().noneMatch(entry -> entry.spell().equals(spell.id())),
                        id + " must not appear in " + book.id());
            }
        }
        helper.succeed();
    }

    public static void mendAtFullHealthIsFree(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "mend");
        double mana = ManaService.get(player).current();

        CastResult result = SpellCaster.castVerbal(player, "Emenda");

        expect(helper, result != CastResult.SUCCESS, "mend at full health should be refused");
        expect(helper, ManaService.get(player).current() == mana, "a refused mend must not cost mana");
        leave(player);
        helper.succeed();
    }

    public static void blinkWhileRidingIsRefused(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "blink");
        var mount = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new net.minecraft.core.BlockPos(1, 2, 6));
        player.startRiding(mount, true);

        CastResult result = SpellCaster.castVerbal(player, "Nictare");

        expect(helper, result != CastResult.SUCCESS, "blink while riding should be refused");
        player.stopRiding();
        leave(player);
        helper.succeed();
    }

    public static void sightSkipsTheMountAndProtectedPlayers(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ServerPlayer friend = targetPlayer(helper);
        var team = player.getScoreboard().addPlayerTeam("mb_sight");
        team.setAllowFriendlyFire(false);
        player.getScoreboard().addPlayerToTeam(player.getScoreboardName(), team);
        player.getScoreboard().addPlayerToTeam(friend.getScoreboardName(), team);
        var husk = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.core.BlockPos(9, 2, 6));

        var seen = com.magicboom.spell.effect.Targets.entityInSight(player, 16.0);

        expect(helper, seen.orElse(null) == husk, "the look should pass the teammate and find the husk, got " + seen);
        player.startRiding(husk, true);
        expect(helper, !com.magicboom.spell.effect.Targets.mayAffect(player, husk), "the caster's mount must be spared");
        player.stopRiding();
        player.getScoreboard().removePlayerTeam(team);
        leave(friend);
        leave(player);
        helper.succeed();
    }

    public static void blockedBoltLeavesNoFire(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        var husk = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.core.BlockPos(5, 2, 6));
        husk.setInvulnerable(true);
        // The control: the same shot two lanes over, at a husk that can be hurt.
        ServerPlayer other = casterAt(helper, 1.5, 2.5, -90.0F);
        var burning = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new net.minecraft.core.BlockPos(5, 2, 2));
        CastResult blocked = castSpellDirect(helper, player, "bolt_fire", 1.0);
        CastResult landed = castSpellDirect(helper, other, "bolt_fire", 1.0);
        expect(helper, blocked == CastResult.SUCCESS && landed == CastResult.SUCCESS, "both casts should fire: " + blocked + ", " + landed);

        helper.runAfterDelay(20, () -> {
            expect(helper, burning.getRemainingFireTicks() > 0, "the control husk should be burning");
            expect(helper, husk.getRemainingFireTicks() <= 0, "a blocked bolt must not set fire");
            leave(other);
            leave(player);
            helper.succeed();
        });
    }

    public static void upgradingABookKeepsTheSelection(GameTestHelper helper) {
        ItemStack coal = new ItemStack(BuiltInRegistries.ITEM.get(MagicBoom.id("coal_spell_book")));
        coal.set(com.magicboom.item.ModDataComponents.SELECTED_SPELL.get(), MagicBoom.id("light"));
        var input = net.minecraft.world.item.crafting.CraftingInput.of(2, 1,
                java.util.List.of(coal, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT)));
        var level = helper.getLevel();

        var recipe = level.getRecipeManager()
                .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level);

        expect(helper, recipe.isPresent(), "the iron book upgrade should match");
        ItemStack result = recipe.orElseThrow().value().assemble(input, level.registryAccess());
        expect(helper, MagicBoom.id("light").equals(result.get(com.magicboom.item.ModDataComponents.SELECTED_SPELL.get())),
                "the upgraded book should keep light selected");
        helper.succeed();
    }

    private static void drink(ServerPlayer player, Item potion) {
        new ItemStack(potion).finishUsingItem(player.level(), player);
    }

    public static void minorPotionRestoresHalfUpToTheMaximum(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        ManaService.set(player, 2.0);
        drink(player, com.magicboom.item.ModItems.POTIO_MINOR.get());
        expect(helper, ManaService.get(player).current() == 7.0, "2 + half of 10 is 7, got " + ManaService.get(player).current());
        drink(player, com.magicboom.item.ModItems.POTIO_MINOR.get());
        expect(helper, ManaService.get(player).current() == 10.0, "a minor potion stops at the maximum");
        drink(player, com.magicboom.item.ModItems.ELIXIR.get());
        expect(helper, ManaService.get(player).current() == 15.0, "the elixir overcharges to 15");
        drink(player, com.magicboom.item.ModItems.POTIO_MAIOR.get());
        expect(helper, ManaService.get(player).current() == 15.0, "no potion takes overcharge away");
        leave(player);
        helper.succeed();
    }

    public static void growthPotionStopsAtFive(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        double before = ManaService.get(player).max();
        for (int i = 0; i < 6; i++) {
            drink(player, com.magicboom.item.ModItems.POTIO_GROWTH.get());
        }
        expect(helper, ManaService.get(player).max() == before + 5.0, "five potions add 5, got " + (ManaService.get(player).max() - before));
        leave(player);
        helper.succeed();
    }

    public static void potionRecipeWantsWaterOnly(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var potion : java.util.List.of(net.minecraft.world.item.alchemy.Potions.WATER, net.minecraft.world.item.alchemy.Potions.HEALING)) {
            var input = net.minecraft.world.item.crafting.CraftingInput.of(3, 1, java.util.List.of(
                    net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, potion),
                    new ItemStack(net.minecraft.world.item.Items.AMETHYST_SHARD),
                    new ItemStack(net.minecraft.world.item.Items.GLOW_BERRIES)));
            boolean matches = level.getRecipeManager()
                    .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, input, level).isPresent();
            expect(helper, matches == (potion == net.minecraft.world.item.alchemy.Potions.WATER), "only water should match");
        }
        helper.succeed();
    }
}
