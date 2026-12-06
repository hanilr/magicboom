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
    void towerIsElevenWideAroundTheCenter() {
        assertTrue(ARCANUM.inTower(-900.5, 101.0, 300.5));
        assertTrue(ARCANUM.inTower(-904.5, 101.0, 295.5));
        assertFalse(ARCANUM.inTower(-893.5, 101.0, 300.5));
        assertTrue(ARCANUM.inTower(-900.5, 96.0, 300.5), "the basement is part of the tower");
    }

    @Test
    void islandIsRoundWithItsRadius() {
        assertTrue(ARCANUM.onIsland(-900.0, 313.0));
        assertFalse(ARCANUM.onIsland(-900.0, 316.0));
    }

    @Test
    void templateOriginPutsTheCenterInPlace() {
        assertEquals(ARCANUM.center(), ARCANUM.origin().offset(ARCANUM.templateCenter()));
        assertEquals(IGNIS.center(), IGNIS.origin().offset(IGNIS.templateCenter()));
    }
    @Test
    void schoolsStandFarApartAndAwayFromEveryArrival() {
        java.util.List<SchoolSite> all = java.util.Arrays.stream(SpellSchool.values()).map(SchoolSite::of)
                .flatMap(java.util.Optional::stream).toList();
        assertEquals(6, all.size());
        for (SchoolSite a : all) {
            for (SchoolSite b : all) {
                if (a != b) {
                    assertTrue(Math.hypot(a.center().getX() - b.center().getX(), a.center().getZ() - b.center().getZ()) >= 800,
                            a.school() + " and " + b.school() + " are too close");
                }
            }
        }
        for (int attempt = 0; attempt < 40; attempt++) {
            BlockPos at = RegnumArrivals.choose(12345L, attempt);
            assertTrue(RegnumArrivals.clearOfSchools(at.getX(), at.getZ()));
        }
    }
}
