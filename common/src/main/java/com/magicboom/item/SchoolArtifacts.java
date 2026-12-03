package com.magicboom.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;

/**
 * What the school artifacts do ({@code docs/combat.md}, school artifacts). An artifact works while
 * it is in the offhand or the hotbar. The Arcanum artifact (M7c) shortens cooldowns; the Ignis one
 * (M8) makes spells burn their targets longer. "One artifact active at a time" is not enforced yet.
 */
public final class SchoolArtifacts {
    /** The Arcanum artifact's spell cooldown multiplier (−10%). */
    public static final double ARCANUM_COOLDOWN = 0.9;

    /** The extra burn the Ignis artifact gives a spell's fire, in ticks (2 s). */
    public static final int IGNIS_IGNITE_BONUS = 40;

    private SchoolArtifacts() {
    }

    /**
     * The multiplier the player's artifacts put on a spell's cooldown: {@link #ARCANUM_COOLDOWN}
     * with the Arcanum artifact in the offhand or the hotbar, otherwise 1.
     */
    public static double cooldownMultiplier(ServerPlayer player) {
        return carries(player, SchoolItems.ARTIFACT_ARCANUM.get()) ? ARCANUM_COOLDOWN : 1.0;
    }

    /**
     * The extra burn the player's artifact gives a spell that sets a target on fire:
     * {@link #IGNIS_IGNITE_BONUS} with the Ignis artifact in the offhand or the hotbar, otherwise 0.
     */
    public static int igniteBonus(ServerPlayer player) {
        return carries(player, SchoolItems.ARTIFACT_IGNIS.get()) ? IGNIS_IGNITE_BONUS : 0;
    }

    private static boolean carries(ServerPlayer player, net.minecraft.world.item.Item artifact) {
        if (player.getOffhandItem().is(artifact)) {
            return true;
        }
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            if (player.getInventory().getItem(slot).is(artifact)) {
                return true;
            }
        }
        return false;
    }
}
