package com.magicboom.world;

import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchoolSiteTest {
    private static final SchoolSite ARCANUM = SchoolSite.ARCANUM;
    private static final SchoolSite IGNIS = SchoolSite.IGNIS;
    private static final SchoolSite TERRA = SchoolSite.TERRA;

    @Test
    void bridgeRunsFromTheIslandRimToTheHubsPurplePath() {
        // The island's rim is at x -96; the deck starts on the rim's edge at x -95, and its last
        // block (x -17) meets the hub template's west edge (end of the purple path) at x -16.
        assertEquals(new BlockPos(-95, 100, 0), ARCANUM.bridge().start());
        assertEquals(ARCANUM.center().getX() + ARCANUM.islandRadius() + 1, ARCANUM.bridge().start().getX());
        assertEquals(-17, ARCANUM.bridge().end().getX());
        assertEquals(RegnumHub.CENTER.getY(), ARCANUM.bridge().start().getY());
        assertEquals(new BlockPos(-95, 100, -2), ARCANUM.bridge().templateOrigin());
        assertEquals(79, ARCANUM.bridge().length());
        assertTrue(ARCANUM.onBridge(-50.5, 0.5));
        assertFalse(ARCANUM.onBridge(-50.5, 2.5));
        assertFalse(ARCANUM.onBridge(-10.5, 0.5));
    }

    @Test
    void ignisBridgeRunsFromTheRedsPathEndToItsSouthWestRim() {
        assertEquals(new BlockPos(55, 100, -95), IGNIS.center());
        assertEquals(14, IGNIS.islandRadius());
        assertEquals(new BlockPos(48, 100, -83), IGNIS.bridge().start());
        assertEquals(new BlockPos(9, 100, -15), IGNIS.bridge().end());
        assertEquals(79, IGNIS.bridge().length());
        assertFalse(IGNIS.bridge().templated(), "the diagonal bridge is laid along its segment");
        assertEquals(Direction.SOUTH, IGNIS.door());
        assertEquals(new BlockPos(55, 101, -90), IGNIS.doorPos());
        // A point on the segment's middle, and one beside it.
        assertTrue(IGNIS.onBridge(29.0, -48.5));
        assertFalse(IGNIS.onBridge(29.0, -43.0));
        assertEquals(SpellSchool.IGNIS, IGNIS.school());
        assertTrue(SchoolSite.of(SpellSchool.IGNIS).isPresent());
    }

    @Test
    void terraBridgeRunsFromTheHubsGreenPathToItsWestRim() {
        assertEquals(new BlockPos(110, 100, 0), TERRA.center());
        assertEquals(TERRA.center().getX() - TERRA.islandRadius() - 1, TERRA.bridge().start().getX());
        assertEquals(new BlockPos(17, 100, 0), TERRA.bridge().end());
        assertEquals(new BlockPos(17, 100, -2), TERRA.bridge().templateOrigin());
        assertEquals(79, TERRA.bridge().length());
        assertTrue(TERRA.bridge().templated());
        assertEquals(Direction.SOUTH, TERRA.door());
        assertEquals(new BlockPos(110, 101, 5), TERRA.doorPos());
        assertTrue(TERRA.onBridge(50.5, 0.5));
        assertFalse(TERRA.onBridge(50.5, 2.5));
        assertFalse(TERRA.onBridge(10.5, 0.5));
        assertTrue(TERRA.protects(new net.minecraft.core.BlockPos(50, 100, 2)), "the Terra bridge wall");
        assertFalse(TERRA.clearOf(60, 10, 8, 24), "too close to the Terra bridge");
        assertTrue(TERRA.clearOf(110, 80, 8, 24));
        assertTrue(TERRA.bridge().nearEnd(RegnumHub.CENTER, 17.5, 0.5, 16.0));
        assertFalse(TERRA.bridge().nearEnd(RegnumHub.CENTER, 40.5, 0.5, 16.0));
        assertTrue(SchoolSite.of(SpellSchool.TERRA).isPresent());
        assertEquals(TERRA.center(), TERRA.origin().offset(TERRA.templateCenter()));
    }

    @Test
    void aerBridgeRunsFromTheHubsYellowPathToItsNorthWestRim() {
        SchoolSite aer = SchoolSite.AER;
        assertEquals(new BlockPos(55, 100, 95), aer.center());
        assertEquals(new BlockPos(9, 100, 15), aer.bridge().end());
        assertEquals(new BlockPos(48, 100, 83), aer.bridge().start());
        assertFalse(aer.bridge().templated());
        assertEquals(Direction.SOUTH, aer.door());
        assertEquals(new BlockPos(55, 101, 100), aer.doorPos());
        assertEquals(aer.center(), aer.origin().offset(aer.templateCenter()));
        assertTrue(SchoolSite.of(SpellSchool.AER).isPresent());
    }

    @Test
    void lumenBridgeRunsFromTheHubsWhitePathToItsNorthEastRim() {
        SchoolSite lumen = SchoolSite.LUMEN;
        assertEquals(new BlockPos(-55, 100, 95), lumen.center());
        assertEquals(new BlockPos(-9, 100, 15), lumen.bridge().end());
        assertEquals(new BlockPos(-48, 100, 83), lumen.bridge().start());
        assertFalse(lumen.bridge().templated());
        assertEquals(Direction.SOUTH, lumen.door());
        assertEquals(lumen.center(), lumen.origin().offset(lumen.templateCenter()));
        assertTrue(SchoolSite.of(SpellSchool.LUMEN).isPresent());
    }

    @Test
    void umbraBridgeRunsFromTheHubsBlackPathToItsSouthEastRim() {
        SchoolSite umbra = SchoolSite.UMBRA;
        assertEquals(new BlockPos(-55, 100, -95), umbra.center());
        assertEquals(new BlockPos(-9, 100, -15), umbra.bridge().end());
        assertEquals(new BlockPos(-48, 100, -83), umbra.bridge().start());
        assertFalse(umbra.bridge().templated());
        assertEquals(Direction.SOUTH, umbra.door());
        assertEquals(umbra.center(), umbra.origin().offset(umbra.templateCenter()));
        assertTrue(SchoolSite.of(SpellSchool.UMBRA).isPresent());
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
        assertFalse(IGNIS.clearOf(55, -120, 8, 24), "too close to the Ignis island");
        assertFalse(IGNIS.clearOf(29, -49, 8, 24), "too close to the Ignis bridge");
        assertTrue(IGNIS.clearOf(200, -95, 8, 24));
        assertFalse(PlantIslandLayout.clearOfSchools(-50, 10, 6));
        assertFalse(PlantIslandLayout.clearOfSchools(29, -49, 6));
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
        assertTrue(IGNIS.protects(new net.minecraft.core.BlockPos(55, 100, -95)), "the Ignis island top");
        assertTrue(IGNIS.protects(new net.minecraft.core.BlockPos(29, 100, -49)), "the Ignis bridge deck");
        assertFalse(IGNIS.protects(new net.minecraft.core.BlockPos(55, 104, -49)), "high above the Ignis bridge");
    }

    @Test
    void nearHubKeepsTheGapAtTheHubsEnd() {
        // The hub edge block is x -16: nothing within 16 blocks of it along the deck spawns.
        assertTrue(ARCANUM.bridge().nearEnd(RegnumHub.CENTER, -16.5, 0.5, 16.0));
        assertTrue(ARCANUM.bridge().nearEnd(RegnumHub.CENTER, -31.5, 0.5, 16.0));
        assertFalse(ARCANUM.bridge().nearEnd(RegnumHub.CENTER, -32.5, 0.5, 16.0));
        assertFalse(ARCANUM.bridge().nearEnd(RegnumHub.CENTER, -60.5, 0.5, 16.0));
        // The Ignis bridge's hub end is (9, -15), so the gap is measured along the diagonal.
        assertTrue(IGNIS.bridge().nearEnd(RegnumHub.CENTER, 10.0, -16.0, 16.0));
        assertFalse(IGNIS.bridge().nearEnd(RegnumHub.CENTER, 19.2, -31.4, 16.0));
        assertFalse(IGNIS.bridge().nearEnd(RegnumHub.CENTER, 43.5, -74.0, 16.0));
    }

    @Test
    void templateOriginPutsTheCenterInPlace() {
        assertEquals(ARCANUM.center(), ARCANUM.origin().offset(ARCANUM.templateCenter()));
        assertEquals(IGNIS.center(), IGNIS.origin().offset(IGNIS.templateCenter()));
    }
}
