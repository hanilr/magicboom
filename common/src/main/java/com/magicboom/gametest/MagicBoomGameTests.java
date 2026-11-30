package com.magicboom.gametest;

import com.magicboom.MagicBoom;
import com.magicboom.data.PlayerDataStore;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.SpellCaster;
import com.magicboom.spell.cast.CastResult;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * GameTest bodies shared by both loaders. Each loader declares the tests in its own thin class,
 * because Fabric and NeoForge resolve the {@code @GameTest} template name differently; every
 * declaration there calls one method here. All tests use the {@code magicboom:empty} template:
 * a 12x6x12 box with a stone floor at y = 0.
 */
public final class MagicBoomGameTests {
    /**
     * New players cannot be hurt for their first 60 ticks; tests that check damage wait this long.
     */
    public static final int SPAWN_PROTECTION_TICKS = 61;

    private MagicBoomGameTests() {
    }

    /**
     * A survival player standing on the floor near the west edge, looking east (+X), who has
     * learned the given spells.
     */
    // Mojang marks the mock player as deprecated, but 1.21.1 offers no other way to get a server
    // player inside a GameTest.
    @SuppressWarnings("removal")
    static ServerPlayer caster(GameTestHelper helper, String... learned) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(new Vec3(1.5, 1.0, 6.5));
        // Yaw -90 faces east (+X).
        player.moveTo(position.x, position.y, position.z, -90.0F, 0.0F);
        for (String spell : learned) {
            PlayerDataStore.learn(player.serverLevel(), player.getUUID(), MagicBoom.id(spell));
        }
        return player;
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
}
