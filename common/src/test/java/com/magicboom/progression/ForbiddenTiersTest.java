package com.magicboom.progression;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ForbiddenTiersTest {
    private static final List<Integer> THRESHOLDS = List.of(1, 3, 5, 8);

    @Test
    void tiersFollowTheBalanceTable() {
        int[][] cases = {{0, 0}, {1, 1}, {2, 1}, {3, 2}, {4, 2}, {5, 3}, {7, 3}, {8, 4}, {100, 4}};
        for (int[] pair : cases) {
            assertEquals(pair[1], ForbiddenTiers.tier(pair[0], THRESHOLDS), pair[0] + " points");
        }
    }

    @Test
    void noThresholdsMeansNoFight() {
        assertEquals(0, ForbiddenTiers.tier(10, List.of()));
    }
}
