package com.magicboom.wand;

/**
 * How the wand repair table mends a wand ({@code docs/systems.md} section 2): each wood plank
 * restores one point, never above the wand's maximum. Everything else on the wand stays as it is.
 */
public final class WandRepair {
    private WandRepair() {
    }

    /**
     * How many of the offered planks a repair uses.
     */
    public static int planksUsed(WandState state, int planks) {
        return Math.max(0, Math.min(planks, state.maxDurability() - state.durability()));
    }

    /**
     * The state after repairing with up to the offered planks.
     */
    public static WandState repaired(WandState state, int planks) {
        return new WandState(state.durability() + planksUsed(state, planks), state.maxDurability(), state.failedCasts(),
                state.failThreshold(), state.selected());
    }
}
