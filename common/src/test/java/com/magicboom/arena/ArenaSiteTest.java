package com.magicboom.arena;

import com.magicboom.world.PlantIslandLayout;
import com.magicboom.world.SchoolSite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArenaSiteTest {
    private static final ArenaSite ARCANUM = ArenaSite.ARCANUM;

    @Test
    void arenaLiesWestOfTheSchoolJoinedByABridge() {
        assertEquals(new BlockPos(-160, 100, 0), ARCANUM.center());
        SchoolSite school = SchoolSite.ARCANUM;
        assertEquals(ARCANUM.center().getX() + ARCANUM.islandRadius() + 1, ARCANUM.bridgeOrigin().getX());
        assertEquals(school.center().getX() - school.islandRadius() - 1, ARCANUM.bridgeOrigin().getX() + ARCANUM.bridgeLength() - 1);
    }

    @Test
    void insideIsTheFloorWithinTheWalls() {
        assertTrue(ARCANUM.inside(new Vec3(-160.5, 101.0, 0.5)));
        assertTrue(ARCANUM.inside(new Vec3(-160.5 + 11.5, 101.0, 0.5)));
        assertFalse(ARCANUM.inside(new Vec3(-160.5 + 14.0, 101.0, 0.5)), "the arch is not inside");
        assertFalse(ARCANUM.inside(new Vec3(-160.5 + 13.5, 104.0, 4.5)), "the ledge is not inside");
        assertFalse(ARCANUM.inside(new Vec3(-160.5, 99.0, 0.5)), "under the floor is not inside");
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
        assertTrue(ARCANUM.protects(new BlockPos(-160, 100, 0)));
        assertTrue(ARCANUM.protects(new BlockPos(-147, 102, 0)), "a wall");
        assertTrue(ARCANUM.protects(new BlockPos(-130, 100, 0)), "the bridge deck");
        assertFalse(ARCANUM.protects(new BlockPos(-160, 120, 0)), "high above");
        assertFalse(ARCANUM.protects(new BlockPos(-200, 100, 0)));
    }

    @Test
    void plantIslandsKeepClearOfTheArena() {
        assertFalse(ARCANUM.clearOf(-160, 40, 8, 24));
        assertTrue(ARCANUM.clearOf(-160, 70, 8, 24));
        assertFalse(PlantIslandLayout.clearOfSchools(-185, 0, 6));
    }
}
