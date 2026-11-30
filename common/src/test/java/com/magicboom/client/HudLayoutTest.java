package com.magicboom.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudLayoutTest {
    private static final int WIDTH = 480;
    private static final int HEIGHT = 270;

    // The vanilla hotbar is 182 wide and 22 tall, centered at the bottom of the screen.
    private static final int HOTBAR_RIGHT = WIDTH / 2 + 91;
    private static final int HOTBAR_TOP = HEIGHT - 22;

    @Test
    void besideHotbarIsTheDefault() {
        assertEquals(HudPosition.BESIDE_HOTBAR, ClientConfig.DEFAULTS.hudPosition());
    }

    @Test
    void besideHotbarSitsRightOfTheHotbarInsideItsHeight() {
        HudLayout.Bar bar = HudLayout.place(HudPosition.BESIDE_HOTBAR, WIDTH, HEIGHT);
        assertTrue(bar.x() > HOTBAR_RIGHT, "the bar must start right of the hotbar, x " + bar.x());
        assertTrue(bar.y() >= HOTBAR_TOP && bar.y() + bar.height() <= HEIGHT,
                "the bar must stay within the hotbar rows, below hearts and XP; y " + bar.y());
    }

    @Test
    void besideHotbarIsAShortBar() {
        // As wide as the hunger row, so it fits next to the hotbar on small screens.
        assertEquals(81, HudLayout.place(HudPosition.BESIDE_HOTBAR, WIDTH, HEIGHT).width());
    }

    @ParameterizedTest
    @EnumSource(HudPosition.class)
    void levelLabelStaysOnScreenClearOfTheBar(HudPosition position) {
        HudLayout.Bar bar = HudLayout.place(position, WIDTH, HEIGHT);
        HudLayout.Label label = HudLayout.label(bar);
        assertTrue(label.y() >= 0 && label.y() + HudLayout.LABEL_HEIGHT <= HEIGHT, position + " label off screen, y " + label.y());
        int barBottom = HudLayout.xpLineY(bar) + 1;
        assertTrue(label.y() + HudLayout.LABEL_HEIGHT <= bar.y() || label.y() >= barBottom,
                position + " label overlaps the bar or the XP line");
        assertEquals(bar.x(), label.x(), position + " label should line up with the bar");
    }

    @Test
    void xpLineSitsJustUnderTheBar() {
        HudLayout.Bar bar = HudLayout.place(HudPosition.TOP_LEFT, WIDTH, HEIGHT);
        assertEquals(bar.y() + bar.height() + 1, HudLayout.xpLineY(bar));
    }

    @ParameterizedTest
    @EnumSource(HudPosition.class)
    void everyPositionStaysOnScreenWithRoomForOvercharge(HudPosition position) {
        HudLayout.Bar bar = HudLayout.place(position, WIDTH, HEIGHT);
        assertTrue(bar.x() >= 0 && bar.y() >= 0, position + " starts off screen");
        // Overcharge can reach half the bar again past its end (elixir, up to 150%).
        assertTrue(bar.x() + bar.width() * 3 / 2 + 1 <= WIDTH, position + " leaves no room for overcharge");
        assertTrue(bar.y() + bar.height() <= HEIGHT, position + " ends off screen");
    }
}
