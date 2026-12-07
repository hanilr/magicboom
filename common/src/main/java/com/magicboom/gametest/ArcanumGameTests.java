package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.entity.PolymorphChicken;
import com.magicboom.entity.Sentry;
import com.magicboom.entity.SpellProjectile;
import com.magicboom.item.ModDataComponents;
import com.magicboom.item.ModItems;
import com.magicboom.item.TemporaryEnchantment;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.cast.CastResult;
import com.magicboom.spell.effect.ArcaneEffects;
import com.magicboom.spell.effect.EnchantEffect;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.magicboom.gametest.MagicBoomGameTests.SPAWN_PROTECTION_TICKS;
import static com.magicboom.gametest.MagicBoomGameTests.caster;
import static com.magicboom.gametest.MagicBoomGameTests.casterAt;
import static com.magicboom.gametest.MagicBoomGameTests.castAtPlayerWithoutPvp;
import static com.magicboom.gametest.MagicBoomGameTests.expect;
import static com.magicboom.gametest.MagicBoomGameTests.leave;
import static com.magicboom.gametest.MagicBoomGameTests.now;
import static com.magicboom.gametest.MagicBoomGameTests.standingHusk;

/**
 * GameTest bodies for the fifteen Arcanum spells (M7a), on the {@code magicboom:empty} template.
 * Run {@code python tools/world_gametests.py} after adding one: it rewrites the two loader classes
 * that declare them. The caster stands at helper (1.5, 2, 6.5) looking east (+X).
 */
public final class ArcanumGameTests {
    private ArcanumGameTests() {
    }

    private static Spell spell(String id) {
        return SpellRegistry.INSTANCE.get(MagicBoom.id(id)).orElseThrow();
    }

    /** Casts a spell at power 1 without the learned and cooldown checks. */
    static CastResult cast(GameTestHelper helper, ServerPlayer player, String id) {
        return SpellCaster.applySpell(player, spell(id), now(helper), 1.0, 1.0);
    }

    private static <T extends net.minecraft.world.entity.Entity> List<T> around(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, helper.getBounds());
    }

    private static void lookAt(GameTestHelper helper, ServerPlayer player, double x, double y, double z) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, helper.absoluteVec(new Vec3(x, y, z)));
    }

    // --- Trabs, Cupitor, Resilire, Examen -----------------------------------------------------

    public static void beamHitsEveryCreatureOnTheLine(GameTestHelper helper) {
        Villager near = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 4.5F, 2.0F, 6.5F);
        Villager far = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 8.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "beam");

        CastResult result = SpellCaster.castVerbal(player, "Trabs");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, near.getHealth() == near.getMaxHealth() - 9.0F, "the near villager should lose 9, health " + near.getHealth());
        expect(helper, far.getHealth() == far.getMaxHealth() - 9.0F, "the beam should pierce to the far villager, health " + far.getHealth());
        leave(player);
        helper.succeed();
    }

    public static void beamStopsAtAWall(GameTestHelper helper) {
        for (int y = 2; y <= 4; y++) {
            helper.setBlock(5, y, 6, Blocks.STONE);
        }
        Villager behind = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 8.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "beam");

        CastResult result = SpellCaster.castVerbal(player, "Trabs");

        expect(helper, result == CastResult.SUCCESS, "a beam that hits nobody still fires, got " + result);
        expect(helper, behind.getHealth() == behind.getMaxHealth(), "the beam must stop at the wall");
        expect(helper, ManaService.get(player).current() < 10.0, "a missed beam is still paid for");
        leave(player);
        helper.succeed();
    }

    // gametest: beamSparesPlayersWithoutPvp timeoutTicks = 200, batch = "pvp_off_arcanum"
    public static void beamSparesPlayersWithoutPvp(GameTestHelper helper) {
        castAtPlayerWithoutPvp(helper, "beam", "Trabs", (target, result) -> {
            expect(helper, target.getHealth() == target.getMaxHealth(), "PvP is off, the player must not be hurt");
            expect(helper, result == CastResult.SUCCESS, "the cast still goes off, got " + result);
        });
    }

    public static void seekerTurnsTowardACreatureOffToTheSide(GameTestHelper helper) {
        Villager aside = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 8.5F, 2.0F, 9.5F);
        ServerPlayer player = caster(helper, "seeker");

        CastResult result = SpellCaster.castVerbal(player, "Cupitor");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        helper.succeedWhen(() -> {
            expect(helper, aside.getHealth() == aside.getMaxHealth() - 6.0F,
                    "the seeker should turn and hit the villager off the line, health " + aside.getHealth());
            leave(player);
        });
    }

    public static void ricochetJumpsBetweenCreatures(GameTestHelper helper) {
        Villager first = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 5.5F, 2.0F, 6.5F);
        Villager second = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 5.5F, 2.0F, 9.5F);
        Villager third = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 8.5F, 2.0F, 9.5F);
        ServerPlayer player = caster(helper, "ricochet");

        SpellCaster.castVerbal(player, "Resilire");

        helper.succeedWhen(() -> {
            for (Villager villager : List.of(first, second, third)) {
                expect(helper, villager.getHealth() == villager.getMaxHealth() - 5.0F,
                        "each villager should be hit once for 5, health " + villager.getHealth());
            }
            leave(player);
        });
    }

    public static void swarmFiresFiveProjectiles(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "swarm");

        CastResult result = SpellCaster.castVerbal(player, "Examen");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        int count = around(helper, SpellProjectile.class).size();
        expect(helper, count == 5, "swarm should fire 5 projectiles, found " + count);
        leave(player);
        helper.succeed();
    }

    // --- Nota, Perturbo, Res, Pullus ----------------------------------------------------------

    public static void markRaisesDamageTaken(GameTestHelper helper) {
        Villager target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "mark");

        CastResult result = SpellCaster.castVerbal(player, "Nota");
        target.hurt(helper.getLevel().damageSources().generic(), 10.0F);

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, target.hasEffect(ArcaneEffects.marked()), "the villager should be marked");
        expect(helper, target.getHealth() == target.getMaxHealth() - 13.0F,
                "a marked villager should take 30% more (13 of 10), health " + target.getHealth());
        leave(player);
        helper.succeed();
    }

    public static void confusedMobLosesItsTarget(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper, "confuse");
        husk.setTarget(player);

        CastResult result = SpellCaster.castVerbal(player, "Perturbo");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        helper.succeedWhen(() -> {
            expect(helper, husk.hasEffect(ArcaneEffects.confused()), "the husk should be confused");
            expect(helper, husk.getTarget() == null, "a confused mob forgets its target, target " + husk.getTarget());
            leave(player);
        });
    }

    // gametest: confuseSparesPlayersWithoutPvp timeoutTicks = 200, batch = "pvp_off_arcanum"
    public static void confuseSparesPlayersWithoutPvp(GameTestHelper helper) {
        castAtPlayerWithoutPvp(helper, "confuse", "Perturbo", (target, result) -> {
            expect(helper, !target.hasEffect(ArcaneEffects.confused()), "PvP is off, the player must not be confused");
            expect(helper, result == CastResult.NO_TARGET, "expected NO_TARGET, got " + result);
        });
    }

    /** A wither with no AI in the caster's line, the boss the boss-proof spells must refuse. */
    private static WitherBoss boss(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityType.WITHER, 6.5F, 2.0F, 6.5F);
    }

    public static void bossesRefuseConfuseSwapAndPolymorph(GameTestHelper helper) {
        WitherBoss wither = boss(helper);
        Vec3 witherAt = wither.position();
        ServerPlayer player = caster(helper);

        for (String id : List.of("confuse", "swap", "polymorph")) {
            CastResult result = cast(helper, player, id);
            expect(helper, result == CastResult.NO_TARGET, id + " must refuse a boss, got " + result);
        }
        expect(helper, !wither.hasEffect(ArcaneEffects.confused()), "the boss must not be confused");
        expect(helper, wither.isAlive() && !wither.isRemoved() && wither.position().equals(witherAt), "the boss must stay where it is");
        expect(helper, ManaService.get(player).current() == 10.0, "refused casts must not cost mana");
        leave(player);
        helper.succeed();
    }

    public static void swapTradesPlaces(GameTestHelper helper) {
        Villager target = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 6.5F, 2.0F, 6.5F);
        ServerPlayer player = caster(helper, "swap");
        Vec3 casterAt = player.position();
        Vec3 targetAt = target.position();

        CastResult result = SpellCaster.castVerbal(player, "Res");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.position().distanceTo(targetAt) < 0.01, "the caster should stand where the villager stood, at " + player.position());
        expect(helper, target.position().distanceTo(casterAt) < 0.01, "the villager should stand where the caster stood, at " + target.position());
        leave(player);
        helper.succeed();
    }

    // gametest: swapSparesPlayersWithoutPvp timeoutTicks = 200, batch = "pvp_off_arcanum"
    public static void swapSparesPlayersWithoutPvp(GameTestHelper helper) {
        castAtPlayerWithoutPvp(helper, "swap", "Res", (target, result) -> {
            expect(helper, result == CastResult.NO_TARGET, "PvP is off, the player must not be moved, got " + result);
        });
    }

    // gametest: polymorphTurnsAMobIntoAChickenAndBack timeoutTicks = 300
    public static void polymorphTurnsAMobIntoAChickenAndBack(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        husk.setHealth(15.0F);
        ServerPlayer player = caster(helper, "polymorph");

        CastResult result = SpellCaster.castVerbal(player, "Pullus");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, husk.isRemoved(), "the husk should be gone while it is a chicken");
        expect(helper, around(helper, PolymorphChicken.class).size() == 1, "one chicken should stand in for the husk");
        helper.runAfterDelay(spell("polymorph").durationTicks() + 5, () -> {
            List<Husk> husks = around(helper, Husk.class);
            expect(helper, husks.size() == 1, "the husk should be back, found " + husks.size());
            Husk back = husks.get(0);
            expect(helper, back.getHealth() == 15.0F, "the husk keeps its health, health " + back.getHealth());
            expect(helper, back.getMainHandItem().is(Items.IRON_SWORD), "the husk keeps its sword");
            expect(helper, around(helper, PolymorphChicken.class).isEmpty(), "the chicken should be gone");
            leave(player);
            helper.succeed();
        });
    }

    public static void killingThePolymorphChickenKillsTheMob(GameTestHelper helper) {
        standingHusk(helper, 6.5F, 6.5F);
        ServerPlayer player = caster(helper, "polymorph");
        SpellCaster.castVerbal(player, "Pullus");
        PolymorphChicken chicken = around(helper, PolymorphChicken.class).get(0);

        chicken.hurt(helper.getLevel().damageSources().playerAttack(player), 100.0F);

        List<Husk> husks = around(helper, Husk.class);
        expect(helper, husks.size() == 1 && husks.get(0).isDeadOrDying(), "the husk should come back dead, found " + husks);
        leave(player);
        helper.succeed();
    }

    public static void polymorphRefusesNamedMobs(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        husk.setCustomName(Component.literal("Rex"));
        ServerPlayer player = caster(helper, "polymorph");

        CastResult result = SpellCaster.castVerbal(player, "Pullus");

        expect(helper, result == CastResult.NO_TARGET, "a named mob must be refused, got " + result);
        expect(helper, !husk.isRemoved(), "the named husk must stay");
        leave(player);
        helper.succeed();
    }

    public static void invulnerableMobsCannotBeChangedOrMoved(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 6.5F, 6.5F);
        husk.setInvulnerable(true);
        Vec3 huskAt = husk.position();
        ServerPlayer player = caster(helper);

        for (String id : List.of("swap", "polymorph")) {
            CastResult result = cast(helper, player, id);
            expect(helper, result == CastResult.NO_TARGET, id + " must refuse a creature that cannot be hurt, got " + result);
        }
        expect(helper, !husk.isRemoved() && husk.position().equals(huskAt), "the husk must stay where it is");
        leave(player);
        helper.succeed();
    }

    public static void polymorphRefusesPlayers(GameTestHelper helper) {
        ServerPlayer target = casterAt(helper, 6.5, 6.5, 90.0F);
        ServerPlayer player = caster(helper, "polymorph");

        CastResult result = SpellCaster.castVerbal(player, "Pullus");

        expect(helper, result == CastResult.NO_TARGET, "a player must never be polymorphed, got " + result);
        expect(helper, !target.isRemoved(), "the player must stay");
        leave(player);
        leave(target);
        helper.succeed();
    }

    // --- Refectio, Revoca, Capio, Sinus -------------------------------------------------------

    public static void repairRestoresAQuarter(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "repair");
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(1000);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);

        CastResult result = SpellCaster.castVerbal(player, "Refectio");

        int expected = 1000 - (int) Math.ceil(sword.getMaxDamage() * 0.25);
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.getMainHandItem().getDamageValue() == expected,
                "damage should drop to " + expected + ", is " + player.getMainHandItem().getDamageValue());
        // With a wand in the main hand the tool in the off hand is the one that is repaired.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WANDS.get(0).get()));
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.setDamageValue(1000);
        player.setItemInHand(InteractionHand.OFF_HAND, pickaxe);
        CastResult second = cast(helper, player, "repair");
        expect(helper, second == CastResult.SUCCESS && pickaxe.getDamageValue() < 1000, "the off-hand tool is repaired, got " + second);
        leave(player);
        helper.succeed();
    }

    public static void repairRefusesWandsAndWholeItems(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        CastResult whole = cast(helper, player, "repair");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WANDS.get(0).get()));
        CastResult wand = cast(helper, player, "repair");

        expect(helper, whole == CastResult.NO_TARGET, "an undamaged sword is no target, got " + whole);
        expect(helper, wand == CastResult.NO_TARGET, "wands are repaired at the table, got " + wand);
        leave(player);
        helper.succeed();
    }

    public static void recallTakesTheCasterHome(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "recall");
        BlockPos home = helper.absolutePos(new BlockPos(9, 2, 9));
        player.setRespawnPosition(helper.getLevel().dimension(), home, 0.0F, true, false);

        CastResult result = SpellCaster.castVerbal(player, "Revoca");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.position().distanceTo(Vec3.atBottomCenterOf(home)) < 1.0,
                "the caster should stand at their respawn point, at " + player.position());
        leave(player);
        helper.succeed();
    }

    public static void enchantLendsOneEnchantmentForAWhile(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "enchant");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));

        CastResult result = SpellCaster.castVerbal(player, "Capio");

        ItemStack sword = player.getMainHandItem();
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(sword);
        TemporaryEnchantment lent = sword.get(ModDataComponents.TEMPORARY_ENCHANTMENT.get());
        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, enchantments.size() == 1, "the sword should hold one enchantment, holds " + enchantments.size());
        expect(helper, lent != null && enchantments.getLevel(lent.enchantment()) == 1, "the lent enchantment is level 1");
        CastResult again = cast(helper, player, "enchant");
        expect(helper, again == CastResult.NO_TARGET, "an item with a lent enchantment is no target, got " + again);

        EnchantEffect.stripAll(player, now(helper));
        expect(helper, EnchantEffect.isLent(sword), "the enchantment stays until its time is up");
        EnchantEffect.stripAll(player, lent.expiresAt());
        expect(helper, !EnchantEffect.isLent(sword) && EnchantmentHelper.getEnchantmentsForCrafting(sword).isEmpty(),
                "the enchantment is taken back when its time is up");
        leave(player);
        helper.succeed();
    }

    public static void droppedItemLosesItsLentEnchantment(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "enchant");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        SpellCaster.castVerbal(player, "Capio");

        player.drop(true);

        List<ItemEntity> dropped = around(helper, ItemEntity.class);
        expect(helper, dropped.size() == 1, "the sword should be on the ground, found " + dropped.size());
        ItemStack sword = dropped.get(0).getItem();
        expect(helper, !EnchantEffect.isLent(sword) && EnchantmentHelper.getEnchantmentsForCrafting(sword).isEmpty(),
                "a dropped item loses its lent enchantment");
        leave(player);
        helper.succeed();
    }

    public static void anvilAndGrindstoneRefuseLentEnchantments(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "enchant");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        SpellCaster.castVerbal(player, "Capio");
        ItemStack lent = player.getMainHandItem().copy();

        AnvilMenu anvil = new AnvilMenu(0, player.getInventory(), ContainerLevelAccess.NULL);
        anvil.getSlot(0).set(lent.copy());
        anvil.setItemName("Borrowed");
        expect(helper, anvil.getSlot(2).getItem().isEmpty(), "the anvil must offer nothing for a lent enchantment");

        AnvilMenu plainAnvil = new AnvilMenu(0, player.getInventory(), ContainerLevelAccess.NULL);
        plainAnvil.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
        plainAnvil.setItemName("Plain");
        expect(helper, !plainAnvil.getSlot(2).getItem().isEmpty(), "the anvil still renames a plain sword");

        GrindstoneMenu grindstone = new GrindstoneMenu(0, player.getInventory(), ContainerLevelAccess.NULL);
        grindstone.getSlot(0).set(lent.copy());
        expect(helper, grindstone.getSlot(2).getItem().isEmpty(), "the grindstone must offer nothing for a lent enchantment");
        leave(player);
        helper.succeed();
    }

    public static void pocketKeepsItemsBetweenCasts(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "pocket");

        CastResult result = SpellCaster.castVerbal(player, "Sinus");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, player.containerMenu instanceof ChestMenu, "the pocket screen should be open, is " + player.containerMenu);
        player.containerMenu.getSlot(4).set(new ItemStack(Items.DIAMOND, 3));
        player.closeContainer();

        cast(helper, player, "pocket");
        ItemStack kept = player.containerMenu.getSlot(4).getItem();
        expect(helper, kept.is(Items.DIAMOND) && kept.getCount() == 3, "the pocket keeps its items, slot holds " + kept);
        player.closeContainer();
        leave(player);
        helper.succeed();
    }

    // --- Reddo, Porta, Vigil ------------------------------------------------------------------

    /**
     * A bolt from one player at another who carries Reddo. With {@code bothWarded} the attacker
     * carries Reddo too.
     */
    private static void boltAtMirrorWard(GameTestHelper helper, boolean bothWarded, float attackerLoss, float wardedLoss) {
        // Nine blocks apart, so a copy that comes back to the first player arrives after their
        // invulnerability from the first hit (10 ticks) has worn off.
        ServerPlayer warded = casterAt(helper, 10.5, 6.5, 90.0F);
        ServerPlayer attacker = caster(helper, "bolt");
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.getLevel().getServer().setPvpAllowed(true);
            cast(helper, warded, "mirror_ward");
            if (bothWarded) {
                cast(helper, attacker, "mirror_ward");
            }
            float attackerBefore = attacker.getHealth();
            float wardedBefore = warded.getHealth();
            SpellCaster.castVerbal(attacker, "Pessulus");
            helper.runAfterDelay(40, () -> {
                expect(helper, wardedBefore - warded.getHealth() == wardedLoss,
                        "the warded player should lose " + wardedLoss + ", lost " + (wardedBefore - warded.getHealth()));
                expect(helper, attackerBefore - attacker.getHealth() == attackerLoss,
                        "the attacker should lose " + attackerLoss + ", lost " + (attackerBefore - attacker.getHealth()));
                expect(helper, !warded.hasEffect(ArcaneEffects.mirrorWard()), "the ward is used up");
                leave(attacker);
                leave(warded);
                helper.succeed();
            });
        });
    }

    // gametest: mirrorWardCopiesABoltBack timeoutTicks = 200, batch = "pvp_on_mirror"
    public static void mirrorWardCopiesABoltBack(GameTestHelper helper) {
        boltAtMirrorWard(helper, false, 4.0F, 4.0F);
    }

    // gametest: twoMirrorWardsStopAfterOneCopyEach timeoutTicks = 200, batch = "pvp_on_mirror_both"
    public static void twoMirrorWardsStopAfterOneCopyEach(GameTestHelper helper) {
        boltAtMirrorWard(helper, true, 4.0F, 8.0F);
    }

    public static void portalSendsAMobToTheOtherEnd(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "portal");
        lookAt(helper, player, 9.5, 2.0, 6.5);

        CastResult result = SpellCaster.castVerbal(player, "Porta");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        Villager walker = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 1.5F, 2.0F, 6.5F);
        Vec3 exit = helper.absoluteVec(new Vec3(9.5, 2.0, 6.5));
        helper.succeedWhen(() -> {
            expect(helper, walker.position().distanceTo(exit) < 1.0, "the villager should come out at the far end, at " + walker.position());
            leave(player);
        });
    }

    public static void portalNeedsGroundInReach(GameTestHelper helper) {
        ServerPlayer player = caster(helper, "portal");
        player.setXRot(-90.0F);

        CastResult result = SpellCaster.castVerbal(player, "Porta");

        expect(helper, result == CastResult.NO_TARGET, "looking at the open sky finds no ground, got " + result);
        leave(player);
        helper.succeed();
    }

    public static void sentryShootsAHostileMob(GameTestHelper helper) {
        Husk husk = standingHusk(helper, 9.5F, 3.5F);
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, 9.5F, 2.0F, 9.5F);
        ServerPlayer player = caster(helper, "sentry");
        lookAt(helper, player, 5.5, 2.0, 6.5);

        CastResult result = SpellCaster.castVerbal(player, "Vigil");

        expect(helper, result == CastResult.SUCCESS, "expected SUCCESS, got " + result);
        expect(helper, around(helper, Sentry.class).size() == 1, "one sentry should stand on the floor");
        helper.succeedWhen(() -> {
            expect(helper, husk.getHealth() < husk.getMaxHealth(), "the sentry should shoot the husk");
            expect(helper, villager.getHealth() == villager.getMaxHealth(), "the sentry must not shoot a villager");
            leave(player);
        });
    }
}
