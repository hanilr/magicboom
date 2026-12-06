package com.magicboom.progression;

import com.magicboom.MagicBoom;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.data.PlayerDataStore;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BiConsumer;

/**
 * A player's forbidden points ({@code docs/design.md} section 8). Forbidden spells and harming
 * villager-type creatures with spells add them; the daily dawn check reads them.
 *
 * <p>The check runs once per in-game day on overworld time, when the day number changes (dawn), for
 * everyone online; a player who was away is checked once when they next join.
 */
public final class ForbiddenPoints {
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/forbidden");

    /**
     * Starts the daily fight of the given tier for a player. The dread enemies arrive with the
     * forbidden milestone; until then the fight is only logged.
     */
    public static BiConsumer<ServerPlayer, Integer> fightHook = (player, tier) ->
            LOGGER.info("{} would face a tier {} forbidden fight today.", player.getGameProfile().getName(), tier);

    // The overworld day the server last checked everyone on; -1 before the first tick.
    private static long checkedDay = -1;

    private ForbiddenPoints() {
    }

    public static void init() {
        TickEvent.SERVER_POST.register(ForbiddenPoints::onServerTick);
        PlayerEvent.PLAYER_JOIN.register(player -> checkDawn(player, WizardXp.currentDay(player), fightHook));
        LifecycleEvent.SERVER_STOPPED.register(server -> checkedDay = -1);
    }

    private static void onServerTick(MinecraftServer server) {
        long day = server.overworld().getDayTime() / 24000L;
        if (day == checkedDay) {
            return;
        }
        checkedDay = day;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            checkDawn(player, day, fightHook);
        }
    }

    /**
     * Checks the player for the given day, once: a tier above 0 calls the fight hook. A second call
     * for the same day does nothing. When time went back ({@code /time set day} returns to day 0),
     * the earlier day is only recorded, with no fight, so the checks carry on from there.
     */
    public static void checkDawn(ServerPlayer player, long day, BiConsumer<ServerPlayer, Integer> fight) {
        long last = PlayerDataStore.get(player.serverLevel(), player.getUUID()).lastForbiddenCheckDay();
        if (last == day) {
            return;
        }
        if (last > day) {
            PlayerDataStore.setLastForbiddenCheckDay(player.serverLevel(), player.getUUID(), day);
            return;
        }
        PlayerDataStore.setLastForbiddenCheckDay(player.serverLevel(), player.getUUID(), day);
        // The full Umbra uniform forgives one forbidden point at each check.
        if (com.magicboom.item.SchoolUniform.UMBRA.full(player) && get(player) > 0) {
            set(player, get(player) - 1);
        }
        int tier = ForbiddenTiers.tier(get(player), ServerConfigLoader.get().forbiddenFightTiers());
        if (tier > 0) {
            fight.accept(player, tier);
        }
    }

    public static int get(ServerPlayer player) {
        return PlayerDataStore.get(player.serverLevel(), player.getUUID()).forbiddenPoints();
    }

    /**
     * Adds points; nothing happens for 0 or less.
     */
    public static void add(ServerPlayer player, int points) {
        if (points > 0) {
            set(player, get(player) + points);
        }
    }

    /**
     * Sets the points, never below 0.
     */
    public static void set(ServerPlayer player, int points) {
        PlayerDataStore.setForbiddenPoints(player.serverLevel(), player.getUUID(), points);
    }
}
