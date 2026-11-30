package com.magicboom.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookListLayoutTest {
    @Test
    void fewSpellsKeepTheMinimumPanel() {
        assertEquals(BookListLayout.MIN_PANEL_HEIGHT, BookListLayout.panelHeight(3, 400));
    }

    @Test
    void theDiamondBookFitsOnAnOrdinaryScreen() {
        // 12 spells on a 270-pixel-high GUI: the panel grows so every row is inside it.
        int panel = BookListLayout.panelHeight(12, 270);
        assertTrue(panel <= 270, "the panel must stay on screen, height " + panel);
        assertEquals(12, BookListLayout.visibleRows(panel));
    }

    @Test
    void aShortScreenShowsFewerRowsAndScrolls() {
        int panel = BookListLayout.panelHeight(15, 200);
        assertTrue(panel <= 200 - 2 * BookListLayout.SCREEN_MARGIN, "the panel must leave a margin, height " + panel);
        int visible = BookListLayout.visibleRows(panel);
        assertTrue(visible < 15, "not every row fits, so the list scrolls");
        assertEquals(15 - visible, BookListLayout.clampScroll(99, 15, visible));
    }

    @Test
    void scrollNeverGoesNegativeOrPastTheEnd() {
        assertEquals(0, BookListLayout.clampScroll(-3, 15, 10));
        assertEquals(5, BookListLayout.clampScroll(5, 15, 10));
        assertEquals(5, BookListLayout.clampScroll(8, 15, 10));
        assertEquals(0, BookListLayout.clampScroll(2, 4, 10));
    }
}
