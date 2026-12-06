package com.magicboom.arena;

import com.magicboom.world.PlantIslandLayout;
import com.magicboom.world.SchoolSite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArenaSiteTest {
    private static final ArenaSite ARCANUM = ArenaSite.ARCANUM;
    private static final ArenaSite IGNIS = ArenaSite.IGNIS;
    private static final ArenaSite TERRA = ArenaSite.TERRA;

    @Test
    void umbraArenaLiesWestOfItsSchoolWithItsArchEast() {
        ArenaSite umbra = ArenaSite.UMBRA;
        assertEquals(new BlockPos(-1165, 100, -600), umbra.center());
        assertEquals(Direction.EAST, umbra.archFacing());
        assertEquals(32, umbra.bridge().length());
        assertTrue(umbra.altar().getX() > umbra.center().getX(), "the altar is inside the east arch");
        assertTrue(umbra.bossSpawn().getX() < umbra.center().getX(), "the boss appears opposite the arch");
        assertEquals(4, umbra.hazardSpots().size());
    }

    @Test
    void lumenArenaLiesWestOfItsSchoolWithItsArchEast() {
        ArenaSite lumen = ArenaSite.LUMEN;
        assertEquals(new BlockPos(-565, 100, 1000), lumen.center());
        assertEquals(Direction.EAST, lumen.archFacing());
        assertEquals(32, lumen.bridge().length());
        assertEquals(lumen.center().getX() + lumen.islandRadius() + 1, lumen.bridge().start().getX());
        assertEquals(SchoolSite.LUMEN.center().getX() - SchoolSite.LUMEN.islandRadius() - 1, lumen.bridge().end().getX());
        assertTrue(lumen.altar().getX() > lumen.center().getX(), "the altar is inside the east arch");
        assertTrue(lumen.bossSpawn().getX() < lumen.center().getX(), "the boss appears opposite the arch");
        assertEquals(4, lumen.hazardSpots().size());
    }

    @Test
    void aerArenaLiesEastOfItsSchoolWithItsArchWest() {
        ArenaSite aer = ArenaSite.AER;
        assertEquals(new BlockPos(765, 100, 900), aer.center());
        assertEquals(Direction.WEST, aer.archFacing());
        assertEquals(32, aer.bridge().length());
        assertEquals(SchoolSite.AER.center().getX() + SchoolSite.AER.islandRadius() + 1, aer.bridge().start().getX());
        assertTrue(aer.altar().getX() < aer.center().getX(), "the altar is inside the west arch");
        assertTrue(aer.bossSpawn().getX() > aer.center().getX(), "the boss appears opposite the arch");
        assertEquals(4, aer.hazardSpots().size());
    }

    @Test
    void arenaLiesWestOfTheSchoolJoinedByABridge() {
        assertEquals(new BlockPos(-950, 100, 300), ARCANUM.center());
        SchoolSite school = SchoolSite.ARCANUM;
        assertEquals(ARCANUM.center().getX() + ARCANUM.islandRadius() + 1, ARCANUM.bridge().start().getX());
        assertEquals(new BlockPos(-931, 100, 300), ARCANUM.bridge().start());
        assertEquals(school.center().getX() - school.islandRadius() - 1, ARCANUM.bridge().end().getX());
        assertEquals(17, ARCANUM.bridge().length());
    }

    @Test
    void ignisArenaLiesEastOfItsSchoolWithItsArchWest() {
        assertEquals(new BlockPos(465, 100, -1000), IGNIS.center());
        assertEquals(18, IGNIS.islandRadius());
        assertEquals(Direction.WEST, IGNIS.archFacing());
        assertEquals(new BlockPos(415, 100, -1000), IGNIS.bridge().start());
        assertEquals(new BlockPos(446, 100, -1000), IGNIS.bridge().end());
        assertEquals(32, IGNIS.bridge().length());
        assertTrue(IGNIS.altar().getX() < IGNIS.center().getX(), "the altar is inside the west arch");
        assertTrue(IGNIS.bossSpawn().getX() > IGNIS.center().getX(), "the boss appears opposite the arch");
        IGNIS.arch().forEach(pos -> assertTrue(pos.getX() < IGNIS.center().getX(), "the arch is in the west wall"));
        IGNIS.waveSpawns().forEach(pos -> assertTrue(pos.getX() > IGNIS.center().getX(), "the waves come from the east half"));
    }

    @Test
    void terraArenaLiesEastOfItsSchoolWithItsArchWest() {
        assertEquals(new BlockPos(1150, 100, 200), TERRA.center());
        SchoolSite school = SchoolSite.TERRA;
        assertEquals(Direction.WEST, TERRA.archFacing());
        assertEquals(TERRA.center().getX() - TERRA.islandRadius() - 1, TERRA.bridge().start().getX());
        assertEquals(school.center().getX() + school.islandRadius() + 1, TERRA.bridge().end().getX());
        assertEquals(17, TERRA.bridge().length());
        assertTrue(TERRA.altar().getX() < TERRA.center().getX(), "the altar is inside the west arch");
        assertTrue(TERRA.bossSpawn().getX() > TERRA.center().getX(), "the boss appears opposite the arch");
        TERRA.arch().forEach(pos -> assertTrue(pos.getX() < TERRA.center().getX(), "the arch is in the west wall"));
        assertEquals(4, TERRA.hazardSpots().size());
        assertFalse(TERRA.clearOf(1150, 240, 8, 24));
        assertTrue(TERRA.clearOf(1150, 300, 8, 24));
    }

    @Test
    void insideIsTheFloorWithinTheWalls() {
        assertTrue(ARCANUM.inside(new Vec3(-950.5, 101.0, 300.5)));
        assertTrue(ARCANUM.inside(new Vec3(-950.5 + 11.5, 101.0, 300.5)));
        assertFalse(ARCANUM.inside(new Vec3(-950.5 + 14.0, 101.0, 300.5)), "the arch is not inside");
        assertFalse(ARCANUM.inside(new Vec3(-950.5 + 13.5, 104.0, 304.5)), "the ledge is not inside");
        assertFalse(ARCANUM.inside(new Vec3(-950.5, 99.0, 300.5)), "under the floor is not inside");
    }

    @Test
    void altarStandsInsideByTheArchAndTheBossOpposite() {
        assertTrue(ARCANUM.inside(Vec3.atBottomCenterOf(ARCANUM.altar())));
        assertTrue(ARCANUM.altar().getX() > ARCANUM.center().getX());
        assertTrue(ARCANUM.inside(Vec3.atBottomCenterOf(ARCANUM.bossSpawn())));
        assertTrue(ARCANUM.bossSpawn().getX() < ARCANUM.center().getX());
        assertEquals(4, ARCANUM.riftSpots().size());
        ARCANUM.riftSpots().forEach(spot -> assertEquals(ARCANUM.floorY(), spot.getY()));
        assertEquals(6, ARCANUM.arch().size());
    }

    @Test
    void protectsIslandWallsAndBridge() {
        assertTrue(ARCANUM.protects(new BlockPos(-950, 100, 300)));
        assertTrue(ARCANUM.protects(new BlockPos(-937, 102, 300)), "a wall");
        assertTrue(ARCANUM.protects(new BlockPos(-920, 100, 300)), "the bridge deck");
        assertFalse(ARCANUM.protects(new BlockPos(-950, 120, 300)), "high above");
        assertFalse(ARCANUM.protects(new BlockPos(-990, 100, 300)));
    }

    @Test
    void plantIslandsKeepClearOfTheArena() {
        assertFalse(ARCANUM.clearOf(-950, 340, 8, 24));
        assertTrue(ARCANUM.clearOf(-950, 370, 8, 24));
        assertFalse(PlantIslandLayout.clearOfSchools(-975, 300, 6));
        assertFalse(IGNIS.clearOf(465, -975, 8, 24));
        assertFalse(IGNIS.clearOf(415, -1000, 8, 24), "the Ignis arena bridge");
        assertTrue(IGNIS.clearOf(465, -1100, 8, 24));
    }
}
