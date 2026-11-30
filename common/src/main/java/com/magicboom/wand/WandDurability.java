package com.magicboom.wand;

import java.util.function.IntSupplier;

/**
 * How failed casts wear a wand ({@code docs/design.md} section 4): every few failed casts, a
 * number rolled once per wand, cost one durability point. Pure logic, so it is unit tested.
 */
public final class WandDurability {
    private WandDurability() {
    }

    /**
     * The state after one more failed cast. Rolls the wand's threshold on its first failure;
     * reaching it removes one point and starts counting again. A broken wand does not change.
     */
    public static WandState afterFailure(WandState state, IntSupplier rollThreshold) {
        if (state.broken()) {
            return state;
        }
        int threshold = state.failThreshold() > 0 ? state.failThreshold() : Math.max(1, rollThreshold.getAsInt());
        int failed = state.failedCasts() + 1;
        if (failed >= threshold) {
            return new WandState(state.durability() - 1, state.maxDurability(), 0, threshold, state.selected());
        }
        return new WandState(state.durability(), state.maxDurability(), failed, threshold, state.selected());
    }
}
