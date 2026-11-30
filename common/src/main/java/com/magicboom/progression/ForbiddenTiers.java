package com.magicboom.progression;

import java.util.List;

/**
 * Which daily fight tier a number of forbidden points calls ({@code docs/balance.md} section 3).
 * The thresholds come from the server config ({@code forbidden_fight_tiers}).
 */
public final class ForbiddenTiers {
    private ForbiddenTiers() {
    }

    /**
     * The tier for the points: 0 for no fight, otherwise how many thresholds the points reach.
     *
     * @param thresholds the points at which tiers 1, 2, ... start, ascending
     */
    public static int tier(int points, List<Integer> thresholds) {
        int tier = 0;
        for (int threshold : thresholds) {
            if (points >= threshold) {
                tier++;
            }
        }
        return tier;
    }
}
