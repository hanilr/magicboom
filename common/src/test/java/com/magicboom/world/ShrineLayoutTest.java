package com.magicboom.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShrineLayoutTest {
    private static final BlockPos ORIGIN = new BlockPos(100, 70, -50);

    @Test
    void everyRotationKeepsTheLayoutInsideTheBox() {
        for (Rotation rotation : Rotation.values()) {
            BoundingBox box = ShrineLayout.bounds(rotation, ORIGIN);
            assertEquals(9, box.getXSpan());
            assertEquals(6, box.getYSpan());
            assertEquals(9, box.getZSpan());
            for (BlockPos local : new BlockPos[] {ShrineLayout.ALTAR, ShrineLayout.LECTERN, ShrineLayout.CHEST, ShrineLayout.KEEPER,
                    BlockPos.ZERO, new BlockPos(8, 5, 8)}) {
                assertTrue(box.isInside(ShrineLayout.transform(local, rotation, ORIGIN)), rotation + " " + local);
            }
        }
    }

    @Test
    void unrotatedShrineIsOnlyShifted() {
        assertEquals(ORIGIN.offset(4, 1, 5), ShrineLayout.transform(ShrineLayout.KEEPER, Rotation.NONE, ORIGIN));
    }

    @Test
    void keeperStaysTwoBlocksInFrontOfTheAltar() {
        for (Rotation rotation : Rotation.values()) {
            BlockPos altar = ShrineLayout.transform(ShrineLayout.ALTAR, rotation, ORIGIN);
            BlockPos keeper = ShrineLayout.transform(ShrineLayout.KEEPER, rotation, ORIGIN);
            assertEquals(2, altar.distManhattan(keeper));
        }
    }

    @Test
    void portalFrameFollowsTheRotation() {
        for (Rotation rotation : Rotation.values()) {
            PortalFrame.Frame frame = ShrineLayout.portalFrame(rotation, ORIGIN);
            boolean quarterTurn = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
            assertEquals(quarterTurn ? Direction.Axis.Z : Direction.Axis.X, frame.axis());
            assertEquals(ORIGIN.getY(), frame.bottomLeft().getY());
            // Every frame cell is one of the unrotated frame cells, turned.
            for (int along = 0; along < PortalFrame.WIDTH; along++) {
                BlockPos expected = ShrineLayout.transform(ShrineLayout.PORTAL_BOTTOM_LEFT.offset(along, 0, 0), rotation, ORIGIN);
                assertTrue(frame.contains(expected), rotation + " " + expected);
            }
            // The frame stands outside the shrine, three blocks in front of it.
            assertFalse(ShrineLayout.bounds(rotation, ORIGIN).isInside(frame.bottomLeft()));
            BlockPos keeper = ShrineLayout.transform(ShrineLayout.KEEPER, rotation, ORIGIN);
            BlockPos middle = frame.at(2, 0);
            assertEquals(6, Math.abs(middle.getX() - keeper.getX()) + Math.abs(middle.getZ() - keeper.getZ()));
        }
    }
}
