package com.magicboom.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;

/**
 * What the school artifacts do ({@code docs/combat.md}, school artifacts). An artifact works while
 * it is in the offhand or the hotbar. Only the Arcanum artifact exists so far (M7c), so "one
 * artifact active at a time" has nothing to choose between yet.
 */
public final class SchoolArtifacts {
    /** The Arcanum artifact's spell cooldown multiplier (−10%). */
    public static final double ARCANUM_COOLDOWN = 0.9;

    private SchoolArtifacts() {
    }

    /**
     * The multiplier the player's artifacts put on a spell's cooldown: {@link #ARCANUM_COOLDOWN}
     * with the Arcanum artifact in the offhand or the hotbar, otherwise 1.
     */
    public static double cooldownMultiplier(ServerPlayer player) {
        return carries(player, SchoolItems.ARTIFACT_ARCANUM.get()) ? ARCANUM_COOLDOWN : 1.0;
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
