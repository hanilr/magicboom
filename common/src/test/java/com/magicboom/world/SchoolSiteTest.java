package com.magicboom.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchoolSiteTest {
    private static final SchoolSite ARCANUM = SchoolSite.ARCANUM;

    @Test
    void bridgeRunsFromTheIslandRimToTheHubsPurplePath() {
        // The island's rim is at x -96; the hub template's west edge (end of the purple path) at x -16.
        assertEquals(ARCANUM.center().getX() + ARCANUM.islandRadius() + 1, ARCANUM.bridgeOrigin().getX());
        assertEquals(-17, ARCANUM.bridgeOrigin().getX() + ARCANUM.bridgeLength() - 1);
        assertEquals(RegnumHub.CENTER.getY(), ARCANUM.bridgeOrigin().getY());
        assertTrue(ARCANUM.onBridge(-50.5, 0.5));
        assertFalse(ARCANUM.onBridge(-50.5, 2.5));
        assertFalse(ARCANUM.onBridge(-10.5, 0.5));
    }

    @Test
    void towerIsElevenWideAroundTheCenter() {
        assertTrue(ARCANUM.inTower(-110.5, 101.0, 0.5));
        assertTrue(ARCANUM.inTower(-114.5, 101.0, -4.5));
        assertFalse(ARCANUM.inTower(-103.5, 101.0, 0.5));
        assertTrue(ARCANUM.inTower(-110.5, 96.0, 0.5), "the basement is part of the tower");
    }

    @Test
    void islandIsRoundWithItsRadius() {
        assertTrue(ARCANUM.onIsland(-110.0, 13.0));
        assertFalse(ARCANUM.onIsland(-110.0, 16.0));
    }

    @Test
    void plantIslandsKeepClearOfIslandAndBridge() {
        assertFalse(ARCANUM.clearOf(-110, 40, 8, 24), "too close to the island");
        assertFalse(ARCANUM.clearOf(-50, 20, 8, 24), "too close to the bridge");
        assertTrue(ARCANUM.clearOf(-50, 60, 8, 24));
        assertTrue(ARCANUM.clearOf(-200, 0, 8, 24));
        assertFalse(PlantIslandLayout.clearOfSchools(-50, 10, 6));
        assertTrue(PlantIslandLayout.clearOfSchools(300, 300, 6));
    }

    @Test
    void protectsTheIslandTowerAndBridgeOnly() {
        assertTrue(ARCANUM.protects(new net.minecraft.core.BlockPos(-110, 100, 0)), "the island top");
        assertTrue(ARCANUM.protects(new net.minecraft.core.BlockPos(-110, 121, 0)), "the roof's beacon");
        assertTrue(ARCANUM.protects(new net.minecraft.core.BlockPos(-110, 93, 0)), "the cone");
        assertTrue(ARCANUM.protects(new net.minecraft.core.BlockPos(-50, 100, 2)), "the bridge wall");
        assertFalse(ARCANUM.protects(new net.minecraft.core.BlockPos(-50, 104, 0)), "high above the bridge");
        assertFalse(ARCANUM.protects(new net.minecraft.core.BlockPos(-10, 100, 0)), "the hub");
        assertFalse(ARCANUM.protects(new net.minecraft.core.BlockPos(-110, 100, 20)), "beside the island");
    }

    @Test
    void templateOriginPutsTheCenterInPlace() {
        assertEquals(ARCANUM.center(), ARCANUM.origin().offset(ARCANUM.templateCenter()));
    }
}
