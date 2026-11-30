package com.magicboom.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Where things sit in the black shrine template ({@code docs/world.md} section 2), in template
 * coordinates: x and z run 0–8, y 0–5, the floor is y 0, and the open side faces +z. The template
 * itself is written by {@code tools/structures.py}, which uses the same numbers; a GameTest checks
 * that the two agree.
 *
 * <p>A placed shrine is rotated about its origin (the template's 0, 0, 0), the way vanilla places
 * a structure template with the default pivot.
 */
public final class ShrineLayout {
    public static final int SIZE_X = 9;
    public static final int SIZE_Y = 6;
    public static final int SIZE_Z = 9;

    /** The polished blackstone altar block in the middle of the shrine. */
    public static final BlockPos ALTAR = new BlockPos(4, 1, 3);
    /** The lectern on top of the altar. */
    public static final BlockPos LECTERN = new BlockPos(4, 2, 3);
    /** The loot chest behind the altar. */
    public static final BlockPos CHEST = new BlockPos(4, 1, 1);
    /** Where the Keeper stands: two blocks in front of the altar. */
    public static final BlockPos KEEPER = new BlockPos(4, 1, 5);
    /**
     * The bottom-left cell of the portal frame the Keeper builds, three blocks in front of the open
     * side, outside the template. Unrotated, the frame spans x 2–6 at z 11, flush with the floor.
     */
    public static final BlockPos PORTAL_BOTTOM_LEFT = new BlockPos(2, 0, 11);
    public static final Direction.Axis PORTAL_AXIS = Direction.Axis.X;

    private ShrineLayout() {
    }

    /**
     * Turns a template position into a world position for a shrine placed at {@code origin} with
     * the given rotation.
     */
    public static BlockPos transform(BlockPos local, Rotation rotation, BlockPos origin) {
        return origin.offset(local.rotate(rotation));
    }

    /**
     * The world box a placed shrine takes up.
     */
    public static BoundingBox bounds(Rotation rotation, BlockPos origin) {
        return BoundingBox.fromCorners(
                transform(BlockPos.ZERO, rotation, origin),
                transform(new BlockPos(SIZE_X - 1, SIZE_Y - 1, SIZE_Z - 1), rotation, origin));
    }

    /**
     * The portal frame of a placed shrine.
     */
    public static PortalFrame.Frame portalFrame(Rotation rotation, BlockPos origin) {
        BlockPos first = transform(PORTAL_BOTTOM_LEFT, rotation, origin);
        BlockPos last = transform(PORTAL_BOTTOM_LEFT.offset(PortalFrame.WIDTH - 1, 0, 0), rotation, origin);
        BlockPos bottomLeft = new BlockPos(Math.min(first.getX(), last.getX()), first.getY(), Math.min(first.getZ(), last.getZ()));
        Direction.Axis axis = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90
                ? Direction.Axis.Z
                : PORTAL_AXIS;
        return new PortalFrame.Frame(bottomLeft, axis);
    }
}
