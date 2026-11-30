package com.magicboom.progression;

import com.magicboom.data.PlayerDataStore;
import net.minecraft.server.level.ServerPlayer;

/**
 * A player's forbidden points ({@code docs/design.md} section 8). Forbidden spells and harming
 * villager-type creatures with spells add them; the daily dawn check reads them.
 */
public final class ForbiddenPoints {
    private ForbiddenPoints() {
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
