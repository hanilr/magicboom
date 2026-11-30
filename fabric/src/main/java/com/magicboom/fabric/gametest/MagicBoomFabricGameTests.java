package com.magicboom.fabric.gametest;

import com.magicboom.gametest.MagicBoomGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the shared GameTests for Fabric (the {@code fabric-gametest} entrypoint). Fabric uses
 * the template string as the structure id, so it is fully qualified here.
 */
public final class MagicBoomFabricGameTests {
    private static final String TEMPLATE = "magicboom:empty";

    @GameTest(template = TEMPLATE)
    public void mendHealsALearnedCaster(GameTestHelper helper) {
        MagicBoomGameTests.mendHealsALearnedCaster(helper);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public void mistypeHurtsAndCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.mistypeHurtsAndCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void notLearnedCostsNothing(GameTestHelper helper) {
        MagicBoomGameTests.notLearnedCostsNothing(helper);
    }

    @GameTest(template = TEMPLATE)
    public void cooldownBlocksSecondCast(GameTestHelper helper) {
        MagicBoomGameTests.cooldownBlocksSecondCast(helper);
    }
}
