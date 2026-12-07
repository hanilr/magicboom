package com.magicboom.neoforge;

import com.magicboom.item.SchoolArtifacts;
import top.theillusivec4.curios.api.CuriosApi;

/** Lets artifacts work from a Curios slot. Only loaded when Curios is installed. */
final class CuriosSlots {
    private CuriosSlots() {
    }

    static void install() {
        SchoolArtifacts.accessorySlots = (player, item) -> CuriosApi.getCuriosInventory(player)
                .map(inventory -> inventory.isEquipped(item))
                .orElse(false);
    }
}
