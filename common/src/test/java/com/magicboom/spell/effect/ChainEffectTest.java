package com.magicboom.spell.effect;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The chain's visit order ({@code docs/balance.md} section 1): nearest first, then the nearest unhit
 * creature within the jump range, stopping after three targets.
 */
class ChainEffectTest {
    @Test
    void jumpsToTheNearestUnhitTarget() {
        // 0 is the first target; 1 is 2 blocks from it, 2 is 6, 3 is 3.
        List<Vec3> positions = List.of(
                new Vec3(0, 0, 0),
                new Vec3(2, 0, 0),
                new Vec3(8, 0, 0),
                new Vec3(3, 0, 0));

        assertEquals(List.of(0, 1, 3), ChainEffect.jumpOrder(positions, 0, 3, 8.0));
    }

    @Test
    void stopsAfterThreeTargets() {
        List<Vec3> positions = List.of(
                new Vec3(0, 0, 0),
                new Vec3(1, 0, 0),
                new Vec3(2, 0, 0),
                new Vec3(3, 0, 0),
                new Vec3(4, 0, 0));

        assertEquals(List.of(0, 1, 2), ChainEffect.jumpOrder(positions, 0, 3, 8.0));
    }

    @Test
    void stopsWhenTheNextTargetIsOutOfReach() {
        List<Vec3> positions = List.of(
                new Vec3(0, 0, 0),
                new Vec3(10, 0, 0));

        assertEquals(List.of(0), ChainEffect.jumpOrder(positions, 0, 3, 8.0));
    }

    @Test
    void neverVisitsATargetTwice() {
        List<Vec3> positions = List.of(
                new Vec3(0, 0, 0),
                new Vec3(1, 0, 0));

        assertEquals(List.of(0, 1), ChainEffect.jumpOrder(positions, 0, 3, 8.0));
    }

    @Test
    void anEmptyListVisitsNothing() {
        assertEquals(List.of(), ChainEffect.jumpOrder(List.of(), 0, 3, 8.0));
        assertEquals(List.of(), ChainEffect.jumpOrder(List.of(new Vec3(0, 0, 0)), 5, 3, 8.0));
    }
}
