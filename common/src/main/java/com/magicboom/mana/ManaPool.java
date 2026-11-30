package com.magicboom.mana;

/**
 * A player's mana at one point in time: how much is left and what the maximum is. Instances are
 * immutable, so every change returns a new pool and the caller decides when to write the result
 * back to the saved data.
 *
 * <p>Values above the maximum are allowed: they represent overcharge, which does not regenerate
 * and drains back down to the maximum on its own (see {@link ManaRegen}).
 */
public record ManaPool(double current, double max) {
    public ManaPool {
        if (max < 0.0) {
            throw new IllegalArgumentException("Maximum mana must not be negative: " + max);
        }
        if (current < 0.0) {
            throw new IllegalArgumentException("Current mana must not be negative: " + current);
        }
    }

    /**
     * Creates a pool with no mana left.
     */
    public static ManaPool empty(double max) {
        return new ManaPool(0.0, max);
    }

    /**
     * Creates a pool that is completely full.
     */
    public static ManaPool full(double max) {
        return new ManaPool(max, max);
    }

    public boolean isFull() {
        return current >= max;
    }

    /**
     * Returns whether the caster can pay the given cost right now.
     */
    public boolean canSpend(double cost) {
        return cost >= 0.0 && current >= cost;
    }

    /**
     * Spends mana. The caller must have checked {@link #canSpend(double)} first; an unaffordable
     * spend is a bug and throws instead of silently clamping.
     */
    public ManaPool spend(double cost) {
        if (!canSpend(cost)) {
            throw new IllegalArgumentException("Cannot spend " + cost + " mana with " + current + " available");
        }
        return new ManaPool(current - cost, max);
    }

    /**
     * Restores mana up to the maximum. Anything beyond the maximum is dropped, because only an
     * explicit overcharge may exceed it.
     */
    public ManaPool restore(double amount) {
        if (amount < 0.0) {
            throw new IllegalArgumentException("Restored mana must not be negative: " + amount);
        }
        return new ManaPool(Math.min(max, current + amount), max);
    }

    /**
     * Returns a pool with a new current value. Negative values are clamped to zero; values above
     * the maximum are kept as overcharge.
     */
    public ManaPool withCurrent(double value) {
        return new ManaPool(Math.max(0.0, value), max);
    }

    /**
     * Returns a pool with a new maximum, keeping the current value in range. Used when the maximum
     * changes while the player is logged in.
     *
     * <p>Overcharge is kept: a pool that was already above its old maximum keeps its current value
     * and drains on its own (see {@link ManaRegen}). Otherwise the current value is pulled down to
     * the new maximum, so lowering the maximum never creates overcharge.
     */
    public ManaPool withMax(double value) {
        if (current > max) {
            return new ManaPool(current, value);
        }
        return new ManaPool(Math.min(current, value), value);
    }
}
