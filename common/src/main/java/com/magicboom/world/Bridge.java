package com.magicboom.world;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * A school's bridge as its deck's center line ({@code docs/world.md} section 5.1): {@link #start}
 * and {@link #end} are the centers of the deck's two end blocks, the deck is {@link #HALF} blocks
 * on either side of the line, and the low walls stand one block further out.
 *
 * <p>A bridge that runs along an axis is placed from a template ({@link #template}, at
 * {@link #templateOrigin}); a diagonal one has no template and is laid along this segment in its
 * school's palette (the Ignis school bridge, M8). The segment methods reproduce the old
 * axis-aligned bridge's block bounds exactly, so Arcanum's site numbers do not change.
 */
public record Bridge(BlockPos start, BlockPos end, @Nullable ResourceLocation template,
                     @Nullable BlockPos templateOrigin) {
    /** Bridge deck width on each side of its middle; walls one block further out. */
    public static final int HALF = 1;

    public Bridge {
        start = start.immutable();
        end = end.immutable();
        if (templateOrigin != null) {
            templateOrigin = templateOrigin.immutable();
        }
    }

    /** Whether an axis-aligned template is used instead of laying the bridge along the segment. */
    public boolean templated() {
        return template != null;
    }

    /** Whether the deck runs along x (the only axis-aligned case the sites use). */
    public boolean alongX() {
        return start.getZ() == end.getZ();
    }

    /** The number of blocks along the deck's center line, both ends counted. */
    public int length() {
        return (int) Math.floor(horizontalDistance()) + 1;
    }

    public double horizontalDistance() {
        double dx = end.getX() - start.getX();
        double dz = end.getZ() - start.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Whether the world position (x, z) is over the deck. The axis-aligned case is the exact span
     * of the deck's blocks; a diagonal deck is everything within half a block of it.
     */
    public boolean onDeck(double x, double z) {
        if (alongX()) {
            int west = Math.min(start.getX(), end.getX());
            int east = Math.max(start.getX(), end.getX());
            return x >= west && x < east + 1
                    && z >= start.getZ() - HALF && z < start.getZ() + HALF + 1;
        }
        return distanceTo(x, z) <= HALF + 0.5;
    }

    /**
     * Whether the world position (x, z) is over the deck or its low walls and lanterns.
     */
    public boolean onStructure(double x, double z) {
        if (alongX()) {
            int west = Math.min(start.getX(), end.getX());
            int east = Math.max(start.getX(), end.getX());
            return x >= west && x < east + 1
                    && z >= start.getZ() - HALF - 1 && z < start.getZ() + HALF + 2;
        }
        return distanceTo(x, z) <= HALF + 1.5;
    }

    /**
     * The bridge's blocks at the given y: the deck, walls, and lanterns are at {@code start.y}
     * through {@code start.y + 2}.
     */
    public boolean atBridgeHeight(int y) {
        return y >= start.getY() && y <= start.getY() + 2;
    }

    /**
     * The distance from the world position (x, z) to the center line, measured between the block
     * centers of the two ends.
     */
    public double distanceTo(double x, double z) {
        return distance(start.getX() + 0.5, start.getZ() + 0.5, end.getX() + 0.5, end.getZ() + 0.5, x, z);
    }

    /**
     * The distance from the block column (x, z) to the center line, in block coordinates: the
     * convention {@link SchoolSite#clearOf} and {@link com.magicboom.arena.ArenaSite#clearOf} use.
     */
    public double distanceFromBlock(int x, int z) {
        return distance(start.getX(), start.getZ(), end.getX(), end.getZ(), x, z);
    }

    private static double distance(double sx, double sz, double ex, double ez, double x, double z) {
        double dx = ex - sx;
        double dz = ez - sz;
        double lengthSqr = dx * dx + dz * dz;
        double t = lengthSqr == 0.0 ? 0.0 : ((x - sx) * dx + (z - sz) * dz) / lengthSqr;
        t = Math.max(0.0, Math.min(1.0, t));
        return Math.hypot(x - (sx + dx * t), z - (sz + dz * t));
    }

    /**
     * Whether something centered on the block column (x, z) with the given radius keeps
     * {@code margin} blocks clear of the deck and its walls.
     */
    public boolean clearOf(int x, int z, int radius, int margin) {
        if (alongX()) {
            int west = Math.min(start.getX(), end.getX());
            int east = Math.max(start.getX(), end.getX());
            boolean along = x + radius >= west - margin && x - radius <= east + 1 + margin;
            boolean across = Math.abs(z - start.getZ()) - radius < margin + 2;
            return !(along && across);
        }
        return distanceFromBlock(x, z) - radius >= margin + 2;
    }

    /**
     * Whether a position is within {@code gap} blocks of the deck's end nearest {@code target},
     * measured along the segment from that end's outer edge: used to keep creatures away from the
     * hub's edge. Arcanum's numbers reproduce the old axis-aligned check exactly.
     */
    public boolean nearEnd(BlockPos target, double x, double z, double gap) {
        BlockPos hub = start.distSqr(target) <= end.distSqr(target) ? start : end;
        BlockPos outer = hub == start ? end : start;
        double dx = hub.getX() - outer.getX();
        double dz = hub.getZ() - outer.getZ();
        double length = Math.hypot(dx, dz);
        if (length == 0.0) {
            return Math.hypot(x - (hub.getX() + 0.5), z - (hub.getZ() + 0.5)) < gap;
        }
        // The outer edge of the end block, half a block past its center away from the bridge.
        double edgeX = hub.getX() + 0.5 + dx / length * 0.5;
        double edgeZ = hub.getZ() + 0.5 + dz / length * 0.5;
        double along = (x - edgeX) * dx / length + (z - edgeZ) * dz / length;
        // Along is positive beyond the hub and negative down the bridge; only the first gap blocks
        // of the bridge are too near it.
        return along > -gap;
    }

    /** The deck and its low walls, with a block of air above the lanterns. */
    public AABB bounds() {
        if (alongX()) {
            int west = Math.min(start.getX(), end.getX());
            int east = Math.max(start.getX(), end.getX());
            return new AABB(west, start.getY() - 1, start.getZ() - 2,
                    east + 1, start.getY() + 3, start.getZ() + 3);
        }
        double reach = HALF + 1.5;
        return new AABB(Math.min(start.getX(), end.getX()) - reach, start.getY() - 1,
                Math.min(start.getZ(), end.getZ()) - reach,
                Math.max(start.getX(), end.getX()) + reach + 1, start.getY() + 3,
                Math.max(start.getZ(), end.getZ()) + reach + 1);
    }
}
