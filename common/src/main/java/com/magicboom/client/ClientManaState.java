package com.magicboom.client;

/**
 * The client's copy of the player's mana, as last sent by the server. Only the HUD reads it.
 */
public final class ClientManaState {
    private static double current;
    private static double max;
    private static long lastSpentMillis = Long.MIN_VALUE;

    private ClientManaState() {
    }

    public static void update(double newCurrent, double newMax) {
        current = newCurrent;
        max = newMax;
    }

    /**
     * Records that a cast spent mana, which shows the bar.
     */
    public static void markSpent(long nowMillis) {
        lastSpentMillis = nowMillis;
    }

    public static double current() {
        return current;
    }

    public static double max() {
        return max;
    }

    static long lastSpentMillis() {
        return lastSpentMillis;
    }
}
