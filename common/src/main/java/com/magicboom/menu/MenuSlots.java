package com.magicboom.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.function.Consumer;

/**
 * The player inventory rows shared by the wand tables, at the vanilla 176x166 positions.
 */
final class MenuSlots {
    private static final int SLOT_SIZE = 18;
    private static final int LEFT = 8;
    private static final int INVENTORY_TOP = 84;
    private static final int HOTBAR_TOP = 142;

    private MenuSlots() {
    }

    /**
     * Adds the 27 inventory slots, then the 9 hotbar slots.
     */
    static void addPlayerInventory(Consumer<Slot> addSlot, Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot.accept(new Slot(inventory, column + row * 9 + 9, LEFT + column * SLOT_SIZE, INVENTORY_TOP + row * SLOT_SIZE));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot.accept(new Slot(inventory, column, LEFT + column * SLOT_SIZE, HOTBAR_TOP));
        }
    }
}
