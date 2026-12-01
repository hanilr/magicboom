package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

/**
 * Where a school stands in the Regnum ({@code docs/world.md} section 5.1): its island, its tower,
 * and the bridge to the hub (owner decision, 2026-12-01). Every number here matches
 * {@code tools/structures.py}; GameTests check that they do. Only the Arcanum site exists so far.
 *
 * <p>The Arcanum island lies west of the hub, at the end of the hub's purple path. Its tower's door
 * faces the bridge (east).
 */
public record SchoolSite(SpellSchool school, BlockPos center, int islandRadius, ResourceLocation template,
                         BlockPos templateCenter, ResourceLocation bridgeTemplate, BlockPos bridgeOrigin,
                         int bridgeLength) {
    /** Half the tower's width: towers are 11×11 ({@code docs/world.md} section 5.1). */
    public static final int TOWER_HALF = 5;
    /** Height of one tower level, floor included. */
    public static final int LEVEL_HEIGHT = 5;
    /** The tower's levels above ground (ground, three floors); the roof is on top of them. */
    public static final int LEVELS = 4;
    /** Bridge deck width; its walls stand one block further out on each side. */
    public static final int BRIDGE_HALF = 1;
    /** Floor number of the master's chamber (ground is 0). */
    public static final int MASTER_LEVEL = 3;

    public static final SchoolSite ARCANUM = new SchoolSite(SpellSchool.ARCANUM,
            new BlockPos(-110, 100, 0), 14, MagicBoom.id("school_arcanum"), new BlockPos(15, 8, 15),
            MagicBoom.id("bridge_arcanum"), new BlockPos(-95, 100, -2), 79);

    /** The master's marker in the school template. */
    public static String masterMarker(SpellSchool school) {
        return "magicboom:master_" + school.getSerializedName();
    }

    public static Optional<SchoolSite> of(SpellSchool school) {
        return school == SpellSchool.ARCANUM ? Optional.of(ARCANUM) : Optional.empty();
    }

    /** Where the master stands: in the middle of his chamber, on its floor. */
    public BlockPos masterSpot() {
        return center.above(MASTER_LEVEL * LEVEL_HEIGHT + 1);
    }

    /** The school vault, in the middle of the basement floor. */
    public BlockPos vaultPos() {
        return center.below(LEVEL_HEIGHT - 1);
    }

    /** Where the school template's 0, 0, 0 goes. */
    public BlockPos origin() {
        return center.subtract(templateCenter);
    }

    /** The y of the island's top (the ground floor of the tower). */
    public int floorY() {
        return center.getY();
    }

    /**
     * The inside of the tower, from the basement to the roof, walls included.
     */
    public AABB tower() {
        return new AABB(center.getX() - TOWER_HALF, floorY() - LEVEL_HEIGHT, center.getZ() - TOWER_HALF,
                center.getX() + TOWER_HALF + 1, floorY() + LEVEL_HEIGHT * (LEVELS + 1) + 3, center.getZ() + TOWER_HALF + 1);
    }

    /**
     * Whether the position is inside the tower.
     */
    public boolean inTower(double x, double y, double z) {
        return tower().contains(x, y, z);
    }

    /**
     * Whether the column at x, z is on the island top (within its radius).
     */
    public boolean onIsland(double x, double z) {
        double dx = x - (center.getX() + 0.5);
        double dz = z - (center.getZ() + 0.5);
        return dx * dx + dz * dz <= islandRadius * islandRadius;
    }

    /**
     * Whether the column at x, z is on the bridge deck.
     */
    public boolean onBridge(double x, double z) {
        int west = bridgeOrigin.getX();
        int deckNorth = bridgeOrigin.getZ() + 1;
        return x >= west && x < west + bridgeLength && z >= deckNorth && z < deckNorth + 2 * BRIDGE_HALF + 1;
    }

    /**
     * The whole site, island and bridge, with some air above: where its creatures live and where
     * its players are looked for.
     */
    public AABB area() {
        return new AABB(center.getX() - islandRadius, floorY() - 2, center.getZ() - islandRadius,
                bridgeOrigin.getX() + bridgeLength, floorY() + LEVEL_HEIGHT * (LEVELS + 1) + 8, center.getZ() + islandRadius + 1);
    }

    /**
     * Whether the block belongs to the school: the island (top and cone) and everything above it up
     * to the tower's roof, or the bridge with its walls and lanterns.
     */
    public boolean protects(BlockPos pos) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        int y = pos.getY();
        int islandBottom = floorY() - templateCenter.getY();
        int top = floorY() + LEVEL_HEIGHT * (LEVELS + 1) + 3;
        if (onIsland(x, z) && y >= islandBottom && y <= top) {
            return true;
        }
        int west = bridgeOrigin.getX();
        return x >= west && x < west + bridgeLength && z >= bridgeOrigin.getZ() && z < bridgeOrigin.getZ() + 2 * BRIDGE_HALF + 3
                && y >= bridgeOrigin.getY() && y <= bridgeOrigin.getY() + 2;
    }

    /**
     * Whether something centered at x, z with the given radius keeps clear of the island (by the
     * given margin) and of the bridge (by the same margin on either side).
     */
    public boolean clearOf(int x, int z, int radius, int margin) {
        double dx = x - center.getX();
        double dz = z - center.getZ();
        if (Math.sqrt(dx * dx + dz * dz) - radius < islandRadius + margin) {
            return false;
        }
        boolean alongBridge = x + radius >= bridgeOrigin.getX() - margin && x - radius <= bridgeOrigin.getX() + bridgeLength + margin;
        boolean acrossBridge = Math.abs(z - (bridgeOrigin.getZ() + 2)) - radius < margin + 2;
        return !(alongBridge && acrossBridge);
    }
}
