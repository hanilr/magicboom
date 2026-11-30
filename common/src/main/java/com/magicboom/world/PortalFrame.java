package com.magicboom.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * The shape of a Regnum portal frame ({@code docs/world.md} section 3): 5 wide and 6 tall, with
 * crying obsidian at the four corners, polished blackstone on the other edge cells, and a 3×4
 * interior. This class knows only the shape; the caller says what each cell holds through
 * {@link Cell}, so the rules can be tested without a world.
 */
public final class PortalFrame {
    public static final int WIDTH = 5;
    public static final int HEIGHT = 6;

    /**
     * What a world cell holds, as far as a frame is concerned.
     */
    public enum Cell {
        /** Crying obsidian: belongs at a corner. */
        CORNER,
        /** Polished blackstone: belongs on an edge between the corners. */
        EDGE,
        /** Air, a {@code magic_light}, or a {@code regnum_portal}: an interior cell may hold it. */
        EMPTY,
        /** Anything else. */
        OTHER
    }

    /**
     * A frame in the world: {@code bottomLeft} is its lowest cell with the smallest coordinate
     * along {@code axis}, the horizontal axis the frame spans ({@link Direction.Axis#X} or
     * {@link Direction.Axis#Z}).
     */
    public record Frame(BlockPos bottomLeft, Direction.Axis axis) {
        public Frame {
            bottomLeft = bottomLeft.immutable();
            if (axis == Direction.Axis.Y) {
                throw new IllegalArgumentException("A portal frame spans a horizontal axis");
            }
        }

        /**
         * The cell {@code along} blocks along the axis and {@code up} blocks above the bottom-left.
         */
        public BlockPos at(int along, int up) {
            return axis == Direction.Axis.X ? bottomLeft.offset(along, up, 0) : bottomLeft.offset(0, up, along);
        }

        /**
         * The 12 interior cells, bottom row first.
         */
        public List<BlockPos> interior() {
            List<BlockPos> cells = new ArrayList<>();
            for (int up = 1; up < HEIGHT - 1; up++) {
                for (int along = 1; along < WIDTH - 1; along++) {
                    cells.add(at(along, up));
                }
            }
            return cells;
        }

        /**
         * The 18 frame cells with the cell kind each must hold.
         */
        public List<FrameBlock> frameBlocks() {
            List<FrameBlock> cells = new ArrayList<>();
            for (int up = 0; up < HEIGHT; up++) {
                for (int along = 0; along < WIDTH; along++) {
                    boolean edgeColumn = along == 0 || along == WIDTH - 1;
                    boolean edgeRow = up == 0 || up == HEIGHT - 1;
                    if (edgeColumn || edgeRow) {
                        cells.add(new FrameBlock(at(along, up), edgeColumn && edgeRow ? Cell.CORNER : Cell.EDGE));
                    }
                }
            }
            return cells;
        }

        public boolean contains(BlockPos pos) {
            return interior().contains(pos) || frameBlocks().stream().anyMatch(block -> block.pos().equals(pos));
        }
    }

    /**
     * One frame cell and the kind it must hold.
     */
    public record FrameBlock(BlockPos pos, Cell cell) {
    }

    private PortalFrame() {
    }

    /**
     * Finds a complete frame with an empty interior that has {@code inside} as one of its interior
     * cells. Both horizontal axes are tried, X first.
     */
    public static Optional<Frame> find(BlockPos inside, Function<BlockPos, Cell> world) {
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            for (int up = 1; up < HEIGHT - 1; up++) {
                for (int along = 1; along < WIDTH - 1; along++) {
                    BlockPos bottomLeft = axis == Direction.Axis.X ? inside.offset(-along, -up, 0) : inside.offset(0, -up, -along);
                    Frame frame = new Frame(bottomLeft, axis);
                    if (isComplete(frame, world)) {
                        return Optional.of(frame);
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Whether every frame cell holds the right block and every interior cell is empty.
     */
    public static boolean isComplete(Frame frame, Function<BlockPos, Cell> world) {
        for (FrameBlock block : frame.frameBlocks()) {
            if (world.apply(block.pos()) != block.cell()) {
                return false;
            }
        }
        for (BlockPos cell : frame.interior()) {
            if (world.apply(cell) != Cell.EMPTY) {
                return false;
            }
        }
        return true;
    }

    /**
     * Whether every frame cell holds the right block, whatever the interior holds.
     */
    public static boolean isFrameIntact(Frame frame, Function<BlockPos, Cell> world) {
        for (FrameBlock block : frame.frameBlocks()) {
            if (world.apply(block.pos()) != block.cell()) {
                return false;
            }
        }
        return true;
    }
}
