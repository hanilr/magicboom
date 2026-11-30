package com.magicboom.world;

import com.magicboom.plant.WandPlant;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlantIslandLayoutTest {
    @Test
    void islandsKeepClearOfTheHub() {
        assertFalse(PlantIslandLayout.clearOfHub(0, 0, 6));
        assertFalse(PlantIslandLayout.clearOfHub(50, 0, 6));
        assertTrue(PlantIslandLayout.clearOfHub(54, 0, 6));
        assertFalse(PlantIslandLayout.clearOfHub(54, 0, 11));
        assertTrue(PlantIslandLayout.clearOfHub(-40, 40, 8));
    }

    @Test
    void sameSeedSameIsland() {
        assertEquals(PlantIslandLayout.roll(100, 200, 42L), PlantIslandLayout.roll(100, 200, 42L));
    }

    @Test
    void everyIslandFitsItsRules() {
        Set<WandPlant> seen = EnumSet.noneOf(WandPlant.class);
        for (long seed = 0; seed < 400; seed++) {
            PlantIslandLayout island = PlantIslandLayout.roll(500, -300, seed);
            seen.add(island.species());
            assertTrue(island.radius() >= PlantIslandLayout.MIN_RADIUS && island.radius() <= PlantIslandLayout.MAX_RADIUS);
            assertTrue(island.center().getY() >= PlantIslandLayout.MIN_TOP && island.center().getY() <= PlantIslandLayout.MAX_TOP);
            assertFalse(island.plants().isEmpty(), "seed " + seed + " has no plants");
            int spacing = switch (island.species().kind()) {
                case TREE -> 5;
                case BUSH -> 3;
                case FLOWER -> 1;
            };
            for (BlockPos plant : island.plants()) {
                assertEquals(island.center().getY() + 1, plant.getY());
                double distance = Math.hypot(plant.getX() - island.center().getX(), plant.getZ() - island.center().getZ());
                assertTrue(distance <= island.radius() - 2, "a plant stands on the rim");
                assertTrue(island.depthAt(distance, 0.0) >= 1, "a plant stands over air");
                for (BlockPos other : island.plants()) {
                    if (other != plant) {
                        int gap = Math.max(Math.abs(other.getX() - plant.getX()), Math.abs(other.getZ() - plant.getZ()));
                        assertTrue(gap >= spacing, "plants too close on seed " + seed);
                    }
                }
            }
        }
        assertEquals(EnumSet.allOf(WandPlant.class), seen, "some species never appears");
    }

    @Test
    void depthIsAConeWithAFloorOfOne() {
        PlantIslandLayout island = PlantIslandLayout.roll(0, 0, 7L);
        assertTrue(island.depthAt(0.0, 0.0) > island.depthAt(island.radius() - 1, 0.0));
        assertEquals(1, island.depthAt(island.radius() + 0.4, 0.0));
        assertEquals(0, island.depthAt(island.radius() + 1.0, 0.0));
    }
}
