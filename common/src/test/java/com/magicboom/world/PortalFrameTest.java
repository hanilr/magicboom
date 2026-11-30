package com.magicboom.world;

import com.magicboom.world.PortalFrame.Cell;
import com.magicboom.world.PortalFrame.Frame;
import com.magicboom.world.PortalFrame.FrameBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PortalFrameTest {
    private static final BlockPos ORIGIN = new BlockPos(10, 64, -20);

    // A world that holds a frame and treats every other cell as air.
    private static Map<BlockPos, Cell> built(Frame frame) {
        Map<BlockPos, Cell> world = new HashMap<>();
        for (FrameBlock block : frame.frameBlocks()) {
            world.put(block.pos(), block.cell());
        }
        return world;
    }

    private static Function<BlockPos, Cell> lookup(Map<BlockPos, Cell> world) {
        return pos -> world.getOrDefault(pos, Cell.EMPTY);
    }

    @Test
    void frameHasEighteenCellsAndTwelveInteriorCells() {
        Frame frame = new Frame(ORIGIN, Direction.Axis.X);
        assertEquals(18, frame.frameBlocks().size());
        assertEquals(4, frame.frameBlocks().stream().filter(block -> block.cell() == Cell.CORNER).count());
        assertEquals(12, frame.interior().size());
        assertTrue(frame.frameBlocks().stream().anyMatch(block -> block.pos().equals(ORIGIN.offset(4, 5, 0)) && block.cell() == Cell.CORNER));
    }

    @Test
    void foundFromEveryInteriorCellOnBothAxes() {
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            Frame frame = new Frame(ORIGIN, axis);
            Map<BlockPos, Cell> world = built(frame);
            for (BlockPos inside : frame.interior()) {
                assertEquals(Optional.of(frame), PortalFrame.find(inside, lookup(world)), "axis " + axis + " from " + inside);
            }
        }
    }

    @Test
    void notFoundOutsideTheInterior() {
        Frame frame = new Frame(ORIGIN, Direction.Axis.X);
        Map<BlockPos, Cell> world = built(frame);
        assertTrue(PortalFrame.find(ORIGIN.offset(2, 6, 0), lookup(world)).isEmpty());
        assertTrue(PortalFrame.find(ORIGIN.offset(2, 2, 1), lookup(world)).isEmpty());
    }

    @Test
    void missingCornerBreaksTheFrame() {
        Frame frame = new Frame(ORIGIN, Direction.Axis.X);
        Map<BlockPos, Cell> world = built(frame);
        world.remove(ORIGIN.offset(4, 5, 0));
        assertTrue(PortalFrame.find(ORIGIN.offset(2, 2, 0), lookup(world)).isEmpty());
        assertFalse(PortalFrame.isFrameIntact(frame, lookup(world)));
    }

    @Test
    void wrongCornerBlockBreaksTheFrame() {
        Frame frame = new Frame(ORIGIN, Direction.Axis.Z);
        Map<BlockPos, Cell> world = built(frame);
        world.put(ORIGIN, Cell.EDGE);
        assertTrue(PortalFrame.find(ORIGIN.offset(0, 1, 1), lookup(world)).isEmpty());
    }

    @Test
    void blockedInteriorIsNotEmpty() {
        Frame frame = new Frame(ORIGIN, Direction.Axis.X);
        Map<BlockPos, Cell> world = built(frame);
        world.put(ORIGIN.offset(3, 4, 0), Cell.OTHER);
        assertTrue(PortalFrame.find(ORIGIN.offset(1, 1, 0), lookup(world)).isEmpty());
        assertTrue(PortalFrame.isFrameIntact(frame, lookup(world)));
    }

    @Test
    void verticalAxisIsRejected() {
        try {
            new Frame(ORIGIN, Direction.Axis.Y);
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("A vertical frame was accepted");
    }
}
