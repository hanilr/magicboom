package com.magicboom.mana;

/**
 * Turns elapsed time into mana changes. Both rates come from the server config; no balance number
 * is hardcoded here beyond the tick conversion.
 *
 * <p>Mana below the maximum regenerates. Mana above the maximum is overcharge: it never
 * regenerates and drains back down to the maximum at its own rate.
 */
public record ManaRegen(double regenPerSecond, double overchargeDrainPerSecond) {
    /**
     * Minecraft runs at twenty ticks per second.
     */
    public static final int TICKS_PER_SECOND = 20;

    public ManaRegen {
        if (regenPerSecond < 0.0) {
            throw new IllegalArgumentException("Regeneration rate must not be negative: " + regenPerSecond);
        }
        if (overchargeDrainPerSecond < 0.0) {
            throw new IllegalArgumentException("Overcharge drain must not be negative: " + overchargeDrainPerSecond);
        }
    }

    /**
     * Applies one tick of mana change. The result is clamped so it never overshoots the maximum
     * while regenerating and never drops below it while draining overcharge.
     */
    public ManaPool tick(ManaPool pool) {
        if (pool.current() > pool.max()) {
            return pool.withCurrent(Math.max(pool.max(), pool.current() - overchargeDrainPerSecond / TICKS_PER_SECOND));
        }
        if (pool.current() < pool.max()) {
            return pool.withCurrent(Math.min(pool.max(), pool.current() + regenPerSecond / TICKS_PER_SECOND));
        }
        return pool;
    }
}
