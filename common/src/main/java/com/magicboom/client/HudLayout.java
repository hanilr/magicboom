package com.magicboom.client;

/**
 * Where the mana bar goes on screen for each {@link HudPosition}. It only does arithmetic, so the
 * layout is unit tested without a running client.
 */
public final class HudLayout {
    /**
     * Full bar width, the same as the vanilla experience bar.
     */
    public static final int FULL_WIDTH = 182;

    /**
     * Short bar width for the spot next to the hotbar, the same as the hunger row.
     */
    public static final int SHORT_WIDTH = 81;

    public static final int HEIGHT = 5;

    private static final int MARGIN = 4;
    // Half the width and the full height of the vanilla hotbar.
    private static final int HOTBAR_HALF_WIDTH = 91;
    private static final int HOTBAR_HEIGHT = 22;
    // Gap between the hotbar and the bar beside it.
    private static final int HOTBAR_GAP = 6;

    private HudLayout() {
    }

    /**
     * Top-left corner and width of the bar. Overcharge is drawn past the right end.
     */
    public record Bar(int x, int y, int width, int height) {
    }

    public static Bar place(HudPosition position, int screenWidth, int screenHeight) {
        int centered = (screenWidth - FULL_WIDTH) / 2;
        return switch (position) {
            case TOP_LEFT -> new Bar(MARGIN, MARGIN, FULL_WIDTH, HEIGHT);
            case TOP_CENTER -> new Bar(centered, MARGIN, FULL_WIDTH, HEIGHT);
            case BOTTOM_LEFT -> new Bar(MARGIN, screenHeight - MARGIN - HEIGHT, FULL_WIDTH, HEIGHT);
            // Above the hearts, hunger, and armor rows.
            case BOTTOM_CENTER -> new Bar(centered, screenHeight - 56, FULL_WIDTH, HEIGHT);
            // Over the experience bar; in survival the hearts and the experience bar crowd this
            // spot, so it suits creative play best.
            case ABOVE_HOTBAR -> new Bar(centered, screenHeight - 29, FULL_WIDTH, HEIGHT);
            // Right of the hotbar, vertically centered on it: nothing in the vanilla survival HUD
            // is drawn there, however many heart rows the player has.
            case BESIDE_HOTBAR -> new Bar(screenWidth / 2 + HOTBAR_HALF_WIDTH + HOTBAR_GAP,
                    screenHeight - HOTBAR_HEIGHT + (HOTBAR_HEIGHT - HEIGHT) / 2, SHORT_WIDTH, HEIGHT);
        };
    }
}
