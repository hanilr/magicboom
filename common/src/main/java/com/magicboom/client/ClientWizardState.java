package com.magicboom.client;

/**
 * The player's wizard level as last sent by the server, for the HUD.
 */
public final class ClientWizardState {
    private static int level;
    private static int xp;
    private static int xpToNext;

    private ClientWizardState() {
    }

    public static void update(int newLevel, int newXp, int newXpToNext) {
        level = newLevel;
        xp = newXp;
        xpToNext = newXpToNext;
    }

    /**
     * The level, or 0 before the server has sent one (the HUD then shows no label).
     */
    public static int level() {
        return level;
    }

    /**
     * How full the XP line is, 0 to 1; full at the level cap.
     */
    public static float xpFill() {
        if (xpToNext <= 0) {
            return 1.0F;
        }
        return Math.clamp((float) xp / xpToNext, 0.0F, 1.0F);
    }

    /**
     * Forgets everything when leaving a world or server.
     */
    public static void reset() {
        update(0, 0, 0);
    }
}
