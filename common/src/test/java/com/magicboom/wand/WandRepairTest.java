package com.magicboom.wand;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WandRepairTest {
    @Test
    void eachPlankRestoresOnePointUpToTheMaximum() {
        WandState broken = new WandState(0, 3, 2, 5, 2);
        assertEquals(3, WandRepair.planksUsed(broken, 5));
        assertEquals(new WandState(3, 3, 2, 5, 2), WandRepair.repaired(broken, 5));
    }

    @Test
    void fewerPlanksRepairPartly() {
        WandState worn = new WandState(1, 3, 0, 4, 0);
        assertEquals(1, WandRepair.planksUsed(worn, 1));
        assertEquals(new WandState(2, 3, 0, 4, 0), WandRepair.repaired(worn, 1));
    }

    @Test
    void aFullWandNeedsNoRepair() {
        assertEquals(0, WandRepair.planksUsed(WandState.full(3), 4));
        assertEquals(WandState.full(3), WandRepair.repaired(WandState.full(3), 4));
    }
}
