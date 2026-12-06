package com.magicboom.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class VillageRaidsTest {
    @Test
    void wavesGrowAndEndWithAWarlord() {
        assertArrayEquals(new int[] {3, 0, 0}, VillageRaids.composition(1, 1));
        assertArrayEquals(new int[] {3, 2, 0}, VillageRaids.composition(2, 1));
        assertArrayEquals(new int[] {4, 2, 1}, VillageRaids.composition(3, 1));
    }

    @Test
    void morePlayersBringMoreMarauders() {
        assertArrayEquals(new int[] {5, 0, 0}, VillageRaids.composition(1, 3));
        assertArrayEquals(new int[] {8, 2, 1}, VillageRaids.composition(3, 20));
    }
}
