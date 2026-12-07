package com.magicboom.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * The background shared by the wand table screens, in the look of the mod's other screens.
 */
final class TableBackground {
    static final int SYMBOL = GuiStyle.GOLD;

    private TableBackground() {
    }

    static void draw(GuiGraphics graphics, int left, int top, int width, int height, List<Slot> slots) {
        GuiStyle.panel(graphics, left, top, width, height, GuiStyle.PANEL, GuiStyle.BORDER);
        for (Slot slot : slots) {
            GuiStyle.panel(graphics, left + slot.x - 1, top + slot.y - 1, 18, 18, GuiStyle.CARD, GuiStyle.BORDER);
        }
    }
}
