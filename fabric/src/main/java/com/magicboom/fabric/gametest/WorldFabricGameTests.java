package com.magicboom.fabric.gametest;

import com.magicboom.gametest.WorldGameTests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Declares the world milestone's GameTests for Fabric (the {@code fabric-gametest} entrypoint),
 * on the {@code magicboom:world_test} template. Generated from {@link WorldGameTests}; keep the
 * two in step.
 */
public final class WorldFabricGameTests {
    private static final String TEMPLATE = "magicboom:world_test";

    @GameTest(template = TEMPLATE)
    public void keeperIsInvulnerable(GameTestHelper helper) {
        WorldGameTests.keeperIsInvulnerable(helper);
    }

    @GameTest(template = TEMPLATE)
    public void keeperRegistersItsShrine(GameTestHelper helper) {
        WorldGameTests.keeperRegistersItsShrine(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineTemplateMatchesLayout(GameTestHelper helper) {
        WorldGameTests.shrineTemplateMatchesLayout(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineStructureIsRegistered(GameTestHelper helper) {
        WorldGameTests.shrineStructureIsRegistered(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineRotatedClockwise(GameTestHelper helper) {
        WorldGameTests.shrineRotatedClockwise(helper);
    }

    @GameTest(template = TEMPLATE)
    public void shrineRotatedHalfway(GameTestHelper helper) {
        WorldGameTests.shrineRotatedHalfway(helper);
    }

    @GameTest(template = TEMPLATE)
    public void portalBlockBreaksWithItsFrame(GameTestHelper helper) {
        WorldGameTests.portalBlockBreaksWithItsFrame(helper);
    }
}
