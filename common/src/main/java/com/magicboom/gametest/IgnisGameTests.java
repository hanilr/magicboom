package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.item.SchoolItems;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.cast.CastResult;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import static com.magicboom.gametest.MagicBoomGameTests.caster;
import static com.magicboom.gametest.MagicBoomGameTests.changed;
import static com.magicboom.gametest.MagicBoomGameTests.expect;
import static com.magicboom.gametest.MagicBoomGameTests.leave;
import static com.magicboom.gametest.MagicBoomGameTests.lookAtFloorThreeAhead;
import static com.magicboom.gametest.MagicBoomGameTests.now;

/**
 * GameTest bodies for the Ignis spells (M8a), on the {@code magicboom:empty} template. Run
 * {@code python tools/world_gametests.py} after adding one: it rewrites the loader classes that
 * declare them. The caster stands at helper (1.5, 2, 6.5) looking east (+X).
 */
public final class IgnisGameTests {
    private IgnisGameTests() {
    }

    // --- Nova ---------------------------------------------------------------------------------

    public static void novaBurstsAroundTheCaster(GameTestHelper helper) {
        Cow east = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        Cow north = helper.spawnWithNoFreeWill(EntityType.COW, 1.5F, 2.0F, 3.5F);
        ServerPlayer player = caster(helper, "nova");
        float health = player.getHealth();
        double eastX = east.getX();
        double northZ = north.getZ();

        CastResult result = SpellCaster.castVerbal(player, "Nova");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, east.getHealth() == 3.0F, "the east cow should lose 7, health " + east.getHealth());
        expect(helper, north.getHealth() == 3.0F, "the north cow should lose 7, health " + north.getHealth());
        expect(helper, player.getHealth() == health, "the caster must never be hit");
        expect(helper, ManaService.get(player).current() == 3.0, "Nova costs 7, mana " + ManaService.get(player).current());
        helper.runAfterDelay(10, () -> {
            expect(helper, east.getX() > eastX + 0.5, "the east cow should be pushed east, x " + east.getX());
            expect(helper, north.getZ() < northZ - 0.5, "the north cow should be pushed north, z " + north.getZ());
            leave(player);
            helper.succeed();
        });
    }

    public static void novaWithNobodyInRangeStillCasts(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "nova");

        CastResult result = SpellCaster.castVerbal(player, "Nova");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, ManaService.get(player).current() < 10.0, "an empty area spell is still paid for");
        leave(player);
        helper.succeed();
    }

    // --- Chain --------------------------------------------------------------------------------

    public static void chainHitsThreeTargetsAtMost(GameTestHelper helper) {
        Cow first = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        Cow second = helper.spawnWithNoFreeWill(EntityType.COW, 6.5F, 2.0F, 6.5F);
        Cow third = helper.spawnWithNoFreeWill(EntityType.COW, 8.5F, 2.0F, 6.5F);
        Cow fourth = helper.spawnWithNoFreeWill(EntityType.COW, 10.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "chain");

        CastResult result = SpellCaster.castVerbal(player, "Catena");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, first.getHealth() == 3.0F, "the first cow should lose 7, health " + first.getHealth());
        expect(helper, second.getHealth() == 3.0F, "the second cow should lose 7, health " + second.getHealth());
        expect(helper, third.getHealth() == 3.0F, "the third cow should lose 7, health " + third.getHealth());
        expect(helper, fourth.getHealth() == 10.0F, "a fourth target must be left alone, health " + fourth.getHealth());
        leave(player);
        helper.succeed();
    }

    public static void chainNeedsAFirstTarget(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "chain");

        CastResult result = SpellCaster.castVerbal(player, "Catena");

        expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "a Catena with no target costs nothing");
        leave(player);
        helper.succeed();
    }

    // --- Meteor -------------------------------------------------------------------------------

    public static void meteorBurnsAndBreaksTheGround(GameTestHelper helper) {
        // Looking down at the floor three blocks ahead hits this stone block; the dome below it
        // is the stone and the template floor under it.
        helper.setBlock(4, 2, 6, Blocks.STONE);
        helper.setBlock(4, 1, 6, Blocks.STONE);
        Cow near = helper.spawnWithNoFreeWill(EntityType.COW, 5.5F, 2.0F, 6.5F);
        Cow far = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 11.5F);
        ServerPlayer player = caster(helper, "meteor");
        lookAtFloorThreeAhead(player);

        CastResult result = SpellCaster.castVerbal(player, "Bothynus");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, near.isAlive(), "nothing happens while the meteor is still in the air");
        helper.runAfterDelay(com.magicboom.spell.effect.MeteorEffect.FALL_TICKS + 2, () -> {
        expect(helper, near.isDeadOrDying(), "12 damage should kill the cow at the impact");
        expect(helper, far.getHealth() == 10.0F, "the cow outside the radius must be untouched");
        helper.assertBlockPresent(Blocks.AIR, 4, 2, 6);
        helper.assertBlockPresent(Blocks.AIR, 4, 1, 6);
        // The dead cow drops its meat; the broken ground drops nothing.
        boolean blockDrops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                        new net.minecraft.world.phys.AABB(helper.absolutePos(new net.minecraft.core.BlockPos(4, 2, 6))).inflate(6.0))
                .stream().anyMatch(item -> item.getItem().getItem() instanceof net.minecraft.world.item.BlockItem);
        expect(helper, !blockDrops, "blocks the meteor breaks must not drop");
        leave(player);
        helper.succeed();
        });
    }

    public static void crystalsStrengthenTheirSchool(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        net.minecraft.world.item.ItemStack wand = new net.minecraft.world.item.ItemStack(com.magicboom.item.ModItems.WANDS.get(0).get());
        var crystal = new net.minecraft.world.item.ItemStack(com.magicboom.item.ModItems.CRYSTALS.get(0).get());
        var recipe = new com.magicboom.item.CrystalRecipe(net.minecraft.world.item.crafting.CraftingBookCategory.EQUIPMENT);
        var first = recipe.assemble(net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(wand, crystal)),
                helper.getLevel().registryAccess());
        var second = recipe.assemble(net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(first, crystal)),
                helper.getLevel().registryAccess());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, second);
        double ignis = com.magicboom.item.Crystal.power(player, com.magicboom.spell.SpellSchool.IGNIS);
        double terra = com.magicboom.item.Crystal.power(player, com.magicboom.spell.SpellSchool.TERRA);
        expect(helper, Math.abs(ignis - 1.1) < 1.0E-6, "two Ignis crystals give +10%, got " + ignis);
        expect(helper, terra == 1.0, "another school gains nothing, got " + terra);
        leave(player);
        helper.succeed();
    }

    public static void meteorNeedsGroundInRange(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "meteor");
        // A two-block reach ends long before the test floor or the area's wall, so the cast misses
        // even though the area is closed.
        Spell shortMeteor = changed("meteor", json -> json.addProperty("range", 2.0));

        CastResult result = SpellCaster.applySpell(player, shortMeteor, now(helper), 1.0, 1.0);

        expect(helper, result == CastResult.NO_TARGET, "a meteor with no block in range costs nothing, got " + result);
        expect(helper, ManaService.get(player).current() == 10.0, "a miss costs no mana");
        leave(player);
        helper.succeed();
    }

    // --- Artifact -----------------------------------------------------------------------------

    public static void artifactMakesSpellsBurnLonger(GameTestHelper helper) {
        Spell fireBurst = SpellRegistry.INSTANCE.get(MagicBoom.id("fire_burst")).orElseThrow();
        ServerPlayer player = caster(helper, "fire_burst");
        Cow withArtifact = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(SchoolItems.ARTIFACT_IGNIS.get()));

        SpellCaster.applySpell(player, fireBurst, now(helper), 1.0, 1.0);

        expect(helper, withArtifact.getRemainingFireTicks() == 160,
                "the artifact adds 5 s to 3 s of fire, ticks " + withArtifact.getRemainingFireTicks());

        Cow plain = helper.spawnWithNoFreeWill(EntityType.COW, 4.5F, 2.0F, 6.5F);
        player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        SpellCaster.applySpell(player, fireBurst, now(helper), 1.0, 1.0);

        expect(helper, plain.getRemainingFireTicks() == 60,
                "without the artifact the fire lasts 3 s, ticks " + plain.getRemainingFireTicks());
        leave(player);
        helper.succeed();
    }

    public static void runesChangeTheSpellTheyAreSetIn(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "nova");
        net.minecraft.core.BlockPos table = new net.minecraft.core.BlockPos(1, 2, 4);
        helper.setBlock(table, com.magicboom.block.ModBlocks.RUNE_TABLE.get());
        var nova = com.magicboom.MagicBoom.id("nova");
        var spell = com.magicboom.spell.SpellRegistry.INSTANCE.get(nova).orElseThrow();
        boolean without = com.magicboom.rune.RuneService.apply(player, helper.absolutePos(table), nova, 2);
        player.getInventory().add(new net.minecraft.world.item.ItemStack(com.magicboom.item.ModItems.RUNES.get(2).get()));
        boolean with = com.magicboom.rune.RuneService.apply(player, helper.absolutePos(table), nova, 2);
        double cost = com.magicboom.item.SchoolUniform.manaCost(player, spell);
        expect(helper, !without && with, "a rune is needed to set a rune");
        expect(helper, Math.abs(cost - spell.manaCost() * 0.7) < 1.0E-6, "thrift takes 30% off, got " + cost);
        expect(helper, spell.withReach(2.0).radius() == spell.radius() * 2.0, "reach widens the area");
        var talisman = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.magicboom.MagicBoom.id("ember_talisman"));
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(talisman));
        com.magicboom.item.Talismans.refresh(player);
        expect(helper, player.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE), "the ember talisman wards off fire");
        player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        for (String made : new String[] {"ignis_crystal", "potio_minor_from_pool", "dread_bricks", "rune_lamp", "ember_talisman"}) {
            expect(helper, helper.getLevel().getRecipeManager().byKey(com.magicboom.MagicBoom.id(made)).isPresent(), "recipe " + made + " loads");
        }
        player.getInventory().add(new net.minecraft.world.item.ItemStack(com.magicboom.item.ModItems.RUNES.get(com.magicboom.rune.Rune.CHAIN.ordinal()).get()));
        com.magicboom.rune.RuneService.apply(player, helper.absolutePos(table), nova, com.magicboom.rune.Rune.CHAIN.ordinal());
        var first = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, 2, 2, 2);
        var second = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.ZOMBIE, 4, 2, 2);
        var cow = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, 2, 2, 3);
        com.magicboom.spell.effect.SpellDamage.during(spell, () -> com.magicboom.spell.effect.SpellDamage.deal(first,
                com.magicboom.spell.effect.SpellDamage.spell(helper.getLevel(), player, player), 8.0F));
        expect(helper, second.getHealth() < second.getMaxHealth(), "the chain rune jumps to the next monster");
        expect(helper, cow.getHealth() == cow.getMaxHealth(), "and never to a peaceful creature");
        leave(player);
        helper.succeed();
    }

    public static void ritualRipensCropsInsideACandleCircle(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        net.minecraft.core.BlockPos stone = new net.minecraft.core.BlockPos(4, 2, 4);
        helper.setBlock(stone, com.magicboom.block.ModBlocks.RITUAL_STONE.get());
        helper.setBlock(stone.offset(1, -1, 0), Blocks.FARMLAND);
        helper.setBlock(stone.offset(1, 0, 0), Blocks.WHEAT);
        var catalyst = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE_BLOCK);
        String without = com.magicboom.block.RitualStoneBlock.perform(player, helper.absolutePos(stone), catalyst);
        for (int[] at : new int[][] {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {2, -2}, {-2, 2}, {-2, -2}}) {
            helper.setBlock(stone.offset(at[0], -1, at[1]), Blocks.STONE);
            helper.setBlock(stone.offset(at[0], 0, at[1]), Blocks.CANDLE);
        }
        String with = com.magicboom.block.RitualStoneBlock.perform(player, helper.absolutePos(stone), catalyst);
        expect(helper, "circle".equals(without) && with == null, "the circle is needed: " + without + " / " + with);
        helper.assertBlockProperty(stone.offset(1, 0, 0), net.minecraft.world.level.block.CropBlock.AGE, 7);
        leave(player);
        helper.succeed();
    }

    public static void helperCarriesLooseItemsToAChest(GameTestHelper helper) {
        helper.setBlock(new net.minecraft.core.BlockPos(5, 2, 4), Blocks.CHEST);
        var servant = helper.spawn(com.magicboom.entity.ModEntities.HELPER.get(), new net.minecraft.core.BlockPos(4, 2, 4));
        servant.bind(helper.absolutePos(new net.minecraft.core.BlockPos(4, 2, 4)));
        helper.spawnItem(net.minecraft.world.item.Items.DIAMOND, 4.5F, 2.0F, 5.0F);
        helper.succeedWhen(() -> helper.assertContainerContains(new net.minecraft.core.BlockPos(5, 2, 4),
                net.minecraft.world.item.Items.DIAMOND));
    }

    public static void poweredPylonStrikesMonsters(GameTestHelper helper) {
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 5.5F, 2.0F, 6.5F);
        helper.setBlock(new net.minecraft.core.BlockPos(3, 2, 6), com.magicboom.block.ModBlocks.SPELL_PYLON.get());
        helper.setBlock(new net.minecraft.core.BlockPos(2, 2, 6), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "the pylon strikes"));
    }

    public static void poweredPylonLightsTheDark(GameTestHelper helper) {
        net.minecraft.core.BlockPos pylon = new net.minecraft.core.BlockPos(4, 2, 4);
        helper.setBlock(pylon, com.magicboom.block.ModBlocks.SPELL_PYLON.get().defaultBlockState()
                .setValue(com.magicboom.block.SpellPylonBlock.MODE, com.magicboom.block.SpellPylonBlock.Mode.LIGHT));
        helper.setBlock(pylon.west(), Blocks.REDSTONE_BLOCK);
        helper.succeedWhen(() -> {
            boolean lit = net.minecraft.core.BlockPos.betweenClosedStream(pylon.offset(-8, -2, -8), pylon.offset(8, 2, 8))
                    .anyMatch(at -> helper.getBlockState(at).is(com.magicboom.block.ModBlocks.MAGIC_LIGHT.get()));
            helper.assertTrue(lit, "the pylon places a light");
        });
    }
}
