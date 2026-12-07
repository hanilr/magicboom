package com.magicboom.client;

/**
 * The client's copy of the player's mana, as last sent by the server, and when the bar should
 * show. Only the HUD reads it. Times are passed in, so the fade rules are unit tested.
 */
public final class ClientManaState {
    /**
     * The bar stays fully visible this long after the last spend ({@code docs/systems.md} section 3).
     */
    public static final long VISIBLE_MILLIS = 3000L;

    // Length of the fade-out after the visible time.
    private static final long FADE_MILLIS = 500L;

    private static double current;
    private static double max;
    // No spend yet: the bar stays hidden.
    private static long lastSpentMillis = Long.MIN_VALUE;

    // A jump larger than any regeneration step (2 a second under a surge) is a refill, such as a potion.
    // shortcut: a potion that restores less than this shows no bar, send a flag from the server if that matters.
    private static final double REFILL_JUMP = 2.5;
    private static final long REFILL_MILLIS = 800L;

    private static double refillFrom;
    private static long refillMillis = Long.MIN_VALUE;

    private ClientManaState() {
    }

    /** A server sync: a refill shows the bar and lets it fill up from where it was. */
    public static void receive(double newCurrent, double newMax, long nowMillis) {
        if (max > 0.0 && newCurrent - current > REFILL_JUMP) {
            refillFrom = fill();
            refillMillis = nowMillis;
            lastSpentMillis = nowMillis;
        }
        update(newCurrent, newMax);
    }

    /** {@link #fill()} as drawn: still rising for a moment after a refill. */
    public static double fill(long nowMillis) {
        if (refillMillis == Long.MIN_VALUE || nowMillis - refillMillis >= REFILL_MILLIS) {
            return fill();
        }
        return refillFrom + (fill() - refillFrom) * (nowMillis - refillMillis) / REFILL_MILLIS;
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

    /**
     * Forgets everything, for a new connection or a test.
     */
    public static void reset() {
        current = 0.0;
        max = 0.0;
        lastSpentMillis = Long.MIN_VALUE;
        refillMillis = Long.MIN_VALUE;
    }

    public static double current() {
        return current;
    }

    public static double max() {
        return max;
    }

    /**
     * Opacity of the bar: 1 while visible, fading linearly to 0, and 0 before any spend.
     */
    public static float alpha(long nowMillis) {
        if (lastSpentMillis == Long.MIN_VALUE) {
            return 0.0F;
        }
        long since = nowMillis - lastSpentMillis;
        if (since < VISIBLE_MILLIS) {
            return 1.0F;
        }
        long fading = since - VISIBLE_MILLIS;
        return fading >= FADE_MILLIS ? 0.0F : 1.0F - (float) fading / FADE_MILLIS;
    }

    /**
     * Filled share of the bar, 0 to 1. Overcharge is drawn separately.
     */
    public static double fill() {
        return max <= 0.0 ? 0.0 : Math.min(current, max) / max;
    }

    /**
     * Overcharge as a share of the maximum, drawn as a lighter segment past the end of the bar.
     */
    public static double overchargeFill() {
        return max <= 0.0 ? 0.0 : Math.max(0.0, current - max) / max;
    }
}
