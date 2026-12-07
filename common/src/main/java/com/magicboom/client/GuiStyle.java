package com.magicboom.client;

import net.minecraft.client.gui.GuiGraphics;

/** The look the mod's screens share: a deep violet panel, gold headings and soft off-white text that is easy on the eyes. */
final class GuiStyle {
    static final int TEXT = 0xFFEDE6DA;
    static final int DIM = 0xFFA99FB8;
    static final int GOLD = 0xFFE8C770;
    static final int MANA = 0xFF8FC4FF;
    static final int LEARNED = 0xFF8FD694;
    static final int PANEL = 0xF0191523;
    static final int CARD = 0xF0242033;
    static final int HOVER = 0xFF332C48;
    static final int SELECTED = 0xFF463666;
    static final int BORDER = 0xFF6E5A94;
    static final int LINE = 0x406E5A94;

    private GuiStyle() {
    }

    /** A framed card with its corners cut by a pixel and a soft shadow. */
    static void panel(GuiGraphics graphics, int x, int y, int width, int height, int fill, int border) {
        graphics.fill(x + 3, y + 3, x + width + 3, y + height + 3, 0x50000000);
        graphics.fill(x + 1, y, x + width - 1, y + height, border);
        graphics.fill(x, y + 1, x + width, y + height - 1, border);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, fill);
    }
}
