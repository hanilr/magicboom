package com.magicboom.client;

/**
 * Sizing for the book screen's spell list: the panel grows with the number of spells up to the
 * screen height, and the list scrolls when even that is not enough. Plain arithmetic, unit tested.
 */
public final class BookListLayout {
    public static final int MIN_PANEL_HEIGHT = 170;
    public static final int ROW_HEIGHT = 14;
    public static final int PADDING = 8;
    // Space for the title line above the list.
    public static final int HEADER_HEIGHT = 16;
    // Room kept free above and below the panel.
    public static final int SCREEN_MARGIN = 10;

    private BookListLayout() {
    }

    /**
     * Panel height for a list of {@code entries} rows on a screen {@code screenHeight} tall.
     */
    public static int panelHeight(int entries, int screenHeight) {
        int wanted = PADDING + HEADER_HEIGHT + entries * ROW_HEIGHT + PADDING;
        int available = screenHeight - 2 * SCREEN_MARGIN;
        return Math.min(Math.max(MIN_PANEL_HEIGHT, wanted), Math.max(available, PADDING * 2 + HEADER_HEIGHT + ROW_HEIGHT));
    }

    /**
     * How many rows fit in a panel of the given height.
     */
    public static int visibleRows(int panelHeight) {
        return Math.max(1, (panelHeight - PADDING - HEADER_HEIGHT - PADDING) / ROW_HEIGHT);
    }

    /**
     * Keeps the first shown row between the top of the list and the last full page.
     */
    public static int clampScroll(int scroll, int entries, int visibleRows) {
        return Math.max(0, Math.min(scroll, entries - visibleRows));
    }
}
