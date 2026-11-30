package com.magicboom.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

import java.util.List;

/**
 * The placeholder background shared by the wand table screens: a flat panel with a darker frame
 * and a sunken box behind every slot.
 */
final class TableBackground {
    static final int SYMBOL = 0x404040;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int FRAME = 0xFF555555;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_SHADOW = 0xFF373737;

    private TableBackground() {
    }

    static void draw(GuiGraphics graphics, int left, int top, int width, int height, List<Slot> slots) {
        graphics.fill(left, top, left + width, top + height, FRAME);
        graphics.fill(left + 2, top + 2, left + width - 2, top + height - 2, PANEL);
        for (Slot slot : slots) {
            int x = left + slot.x - 1;
            int y = top + slot.y - 1;
            graphics.fill(x, y, x + 18, y + 18, SLOT_SHADOW);
            graphics.fill(x + 1, y + 1, x + 18, y + 18, SLOT);
        }
    }
}
