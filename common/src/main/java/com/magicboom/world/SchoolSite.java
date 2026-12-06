package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

/**
 * Where a school stands in the Regnum ({@code docs/world.md} section 5.1): its island, its tower,
 * and the bridge to the hub (owner decision, 2026-12-01). Every number here matches
 * {@code tools/structures.py}; GameTests check that they do.
 *
 * <p>The Arcanum island lies west of the hub, at the end of the hub's purple path; its tower's door
 * faces the bridge (east), and its bridge runs along x. The Ignis island lies north-east of the hub,
 * at the end of the red path; its tower's door faces south, and its diagonal bridge is laid along
 * its {@link Bridge} segment (M8).
 */
public record SchoolSite(SpellSchool school, BlockPos center, int islandRadius, ResourceLocation template,
                         BlockPos templateCenter, Bridge bridge, Direction door) {
    /** Half the tower's width: towers are 11×11 ({@code docs/world.md} section 5.1). */
    public static final int TOWER_HALF = 5;
    /** Height of one tower level, floor included. */
    public static final int LEVEL_HEIGHT = 5;
    /** The tower's levels above ground (ground, three floors); the roof is on top of them. */
    public static final int LEVELS = 4;
    /** Bridge deck width; its walls stand one block further out on each side. */
    public static final int BRIDGE_HALF = Bridge.HALF;
    /** Floor number of the master's chamber (ground is 0). */
    public static final int MASTER_LEVEL = 3;

    public static final SchoolSite ARCANUM = new SchoolSite(SpellSchool.ARCANUM,
            new BlockPos(-110, 100, 0), 14, MagicBoom.id("school_arcanum"), new BlockPos(15, 8, 15),
            new Bridge(new BlockPos(-95, 100, 0), new BlockPos(-17, 100, 0), MagicBoom.id("bridge_arcanum"),
                    new BlockPos(-95, 100, -2)),
            Direction.EAST);

    public static final SchoolSite IGNIS = new SchoolSite(SpellSchool.IGNIS,
            new BlockPos(55, 100, -95), 14, MagicBoom.id("school_ignis"), new BlockPos(15, 8, 15),
            new Bridge(new BlockPos(48, 100, -83), new BlockPos(9, 100, -15), null, null),
            Direction.SOUTH);

    // Aer sits south-east on the hub's yellow path, the mirror of Ignis; its door faces south.
    public static final SchoolSite AER = new SchoolSite(SpellSchool.AER,
            new BlockPos(55, 100, 95), 14, MagicBoom.id("school_aer"), new BlockPos(15, 8, 15),
            new Bridge(new BlockPos(48, 100, 83), new BlockPos(9, 100, 15), null, null),
            Direction.SOUTH);
    // Lumen sits south-west on the hub's white path, the mirror of Aer; its door faces south.
    public static final SchoolSite LUMEN = new SchoolSite(SpellSchool.LUMEN,
            new BlockPos(-55, 100, 95), 14, MagicBoom.id("school_lumen"), new BlockPos(15, 8, 15),
            new Bridge(new BlockPos(-48, 100, 83), new BlockPos(-9, 100, 15), null, null),
            Direction.SOUTH);
    // Umbra sits north-west on the hub's black path, the mirror of Ignis; its door faces south.
    public static final SchoolSite UMBRA = new SchoolSite(SpellSchool.UMBRA,
            new BlockPos(-55, 100, -95), 14, MagicBoom.id("school_umbra"), new BlockPos(15, 8, 15),
            new Bridge(new BlockPos(-48, 100, -83), new BlockPos(-9, 100, -15), null, null),
            Direction.SOUTH);
    /** The master's marker in the school template. */
    // Terra sits due east on the hub's green path, the mirror of Arcanum; its door faces south.
    public static final SchoolSite TERRA = new SchoolSite(SpellSchool.TERRA,
            new BlockPos(110, 100, 0), 14, MagicBoom.id("school_terra"), new BlockPos(15, 8, 15),
            new Bridge(new BlockPos(95, 100, 0), new BlockPos(17, 100, 0), MagicBoom.id("bridge_terra"),
                    new BlockPos(17, 100, -2)),
            Direction.SOUTH);

    public static String masterMarker(SpellSchool school) {
        return "magicboom:master_" + school.getSerializedName();
    }

    public static Optional<SchoolSite> of(SpellSchool school) {
        return switch (school) {
            case ARCANUM -> Optional.of(ARCANUM);
            case IGNIS -> Optional.of(IGNIS);
            case TERRA -> Optional.of(TERRA);
            case AER -> Optional.of(AER);
            case LUMEN -> Optional.of(LUMEN);
            case UMBRA -> Optional.of(UMBRA);
            default -> Optional.empty();
        };
    }

    /** Where the master stands: in the middle of his chamber, on its floor. */
    public BlockPos masterSpot() {
        return center.above(MASTER_LEVEL * LEVEL_HEIGHT + 1);
    }

    /** The school vault, in the middle of the basement floor. */
    public BlockPos vaultPos() {
        return center.below(LEVEL_HEIGHT - 1);
    }

    /** Where the tower's door stands, on the ground floor. */
    public BlockPos doorPos() {
        return center.offset(door.getStepX() * TOWER_HALF, 1, door.getStepZ() * TOWER_HALF);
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
        return bridge.onDeck(x, z);
    }

    /**
     * The whole site, island and bridge, with some air above: where its creatures live and where
     * its players are looked for.
     */
    public AABB area() {
        AABB island = new AABB(center.getX() - islandRadius, floorY() - 2, center.getZ() - islandRadius,
                center.getX() + islandRadius + 1, floorY() + LEVEL_HEIGHT * (LEVELS + 1) + 8, center.getZ() + islandRadius + 1);
        AABB deck = bridge.bounds();
        return new AABB(Math.min(island.minX, deck.minX), Math.min(island.minY, deck.minY),
                Math.min(island.minZ, deck.minZ), Math.max(island.maxX, deck.maxX),
                Math.max(island.maxY, deck.maxY), Math.max(island.maxZ, deck.maxZ));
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
        return bridge.atBridgeHeight(y) && bridge.onStructure(x, z);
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
        return bridge.clearOf(x, z, radius, margin);
    }
}
