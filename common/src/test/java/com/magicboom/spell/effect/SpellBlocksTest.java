package com.magicboom.spell.effect;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The meteor's block volume ({@code docs/balance.md} section 6): a shallow dome two blocks below the
 * impact, radius 3.
 */
class SpellBlocksTest {
    private static final BlockPos IMPACT = new BlockPos(10, 64, -4);

    @Test
    void theDomeReachesTwoBlocksBelowTheImpact() {
        List<BlockPos> dome = SpellBlocks.dome(IMPACT, 3.0, 2);

        assertTrue(dome.contains(IMPACT));
        assertTrue(dome.contains(IMPACT.below()));
        assertTrue(dome.contains(IMPACT.below(2)));
        assertFalse(dome.contains(IMPACT.below(3)));
    }

    @Test
    void theDomeNarrowsTowardItsRim() {
        List<BlockPos> dome = SpellBlocks.dome(IMPACT, 3.0, 2);

        assertTrue(dome.contains(IMPACT.offset(3, 0, 0)));
        assertFalse(dome.contains(IMPACT.offset(3, -1, 0)));
        assertFalse(dome.contains(IMPACT.offset(4, 0, 0)));
    }

    @Test
    void theDomeHasTheExpectedVolume() {
        assertEquals(51, SpellBlocks.dome(IMPACT, 3.0, 2).size());
    }
}
