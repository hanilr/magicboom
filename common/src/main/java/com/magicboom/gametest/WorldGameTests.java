package com.magicboom.gametest;

import com.magicboom.block.ModBlocks;
import com.magicboom.block.RegnumPortalBlock;
import com.magicboom.entity.ModEntities;
import com.magicboom.npc.KeeperEntity;
import com.magicboom.world.PortalFrame;
import com.magicboom.world.ShrineRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import static com.magicboom.gametest.MagicBoomGameTests.SPAWN_PROTECTION_TICKS;
import static com.magicboom.gametest.MagicBoomGameTests.caster;
import static com.magicboom.gametest.MagicBoomGameTests.expect;
import static com.magicboom.gametest.MagicBoomGameTests.leave;

/**
 * GameTest bodies for the world milestone: the Keeper, the shrine, the portal, and the Regnum.
 * They use the {@code magicboom:world_test} template, a 25x10x25 box with a stone floor at helper
 * y = 0, large enough for a shrine in every rotation with its portal. Each loader declares them in
 * its own thin class, like {@link MagicBoomGameTests}.
 *
 * <p>Shrines registered here are keyed by the test's own absolute positions, so concurrent tests
 * never share a record.
 */
public final class WorldGameTests {
    /** The helper position used as a test shrine's origin: the middle of the floor. */
    static final BlockPos SHRINE_ORIGIN = new BlockPos(12, 0, 12);

    private WorldGameTests() {
    }

    static KeeperEntity keeper(GameTestHelper helper, BlockPos relative) {
        KeeperEntity keeper = ModEntities.KEEPER.get().create(helper.getLevel());
        BlockPos pos = helper.absolutePos(relative);
        keeper.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(keeper);
        return keeper;
    }

    /** Builds a frame of the right blocks, with nothing inside, at an absolute position. */
    static void buildFrame(ServerLevel level, PortalFrame.Frame frame) {
        for (PortalFrame.FrameBlock block : frame.frameBlocks()) {
            level.setBlockAndUpdate(block.pos(), block.cell() == PortalFrame.Cell.CORNER
                    ? Blocks.CRYING_OBSIDIAN.defaultBlockState()
                    : Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        }
    }

    static void fillPortal(ServerLevel level, PortalFrame.Frame frame) {
        BlockState surface = ModBlocks.REGNUM_PORTAL.get().defaultBlockState().setValue(RegnumPortalBlock.AXIS, frame.axis());
        for (BlockPos cell : frame.interior()) {
            level.setBlock(cell, surface, 2 | 16);
        }
    }

    static long portalBlocks(ServerLevel level, PortalFrame.Frame frame) {
        return frame.interior().stream().filter(pos -> level.getBlockState(pos).is(ModBlocks.REGNUM_PORTAL.get())).count();
    }

    public static void keeperIsInvulnerable(GameTestHelper helper) {
        KeeperEntity keeper = keeper(helper, new BlockPos(6, 1, 6));
        ServerPlayer player = caster(helper);
        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            player.attack(keeper);
            keeper.hurt(helper.getLevel().damageSources().magic(), 10.0F);
            expect(helper, keeper.getHealth() == keeper.getMaxHealth(), "the Keeper took damage: " + keeper.getHealth());
            expect(helper, keeper.isAlive(), "the Keeper died");
            leave(player);
            helper.succeed();
        });
    }

    public static void keeperRegistersItsShrine(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(SHRINE_ORIGIN);
        KeeperEntity keeper = keeper(helper, new BlockPos(6, 1, 6));
        keeper.setShrine(origin, Rotation.CLOCKWISE_90);
        helper.runAfterDelay(2, () -> {
            var record = ShrineRegistry.get(helper.getLevel().getServer()).find(origin);
            expect(helper, record.isPresent(), "the shrine was not registered");
            expect(helper, record.get().rotation() == Rotation.CLOCKWISE_90, "wrong rotation " + record.get().rotation());
            helper.succeed();
        });
    }

    public static void portalBlockBreaksWithItsFrame(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PortalFrame.Frame frame = new PortalFrame.Frame(helper.absolutePos(new BlockPos(4, 1, 4)), Direction.Axis.Z);
        buildFrame(level, frame);
        fillPortal(level, frame);
        expect(helper, portalBlocks(level, frame) == 12, "the surface was not placed");

        level.setBlockAndUpdate(frame.at(2, 0), Blocks.AIR.defaultBlockState());

        expect(helper, portalBlocks(level, frame) == 0, "the surface outlived its frame: " + portalBlocks(level, frame) + " left");
        helper.succeed();
    }
}
