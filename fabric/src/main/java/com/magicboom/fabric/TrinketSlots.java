package com.magicboom.fabric;

import com.magicboom.item.SchoolArtifacts;
import dev.emi.trinkets.api.TrinketsApi;

/** Lets artifacts work from a Trinkets slot. Only loaded when Trinkets is installed. */
final class TrinketSlots {
    private TrinketSlots() {
    }

    static void install() {
        SchoolArtifacts.accessorySlots = (player, item) -> TrinketsApi.getTrinketComponent(player)
                .map(component -> component.isEquipped(item))
                .orElse(false);
    }
}
