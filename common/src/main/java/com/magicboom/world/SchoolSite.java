package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

/**
 * Where a school stands in the Regnum ({@code docs/world.md} section 5.1): its island and its
 * tower. The schools stand far apart from one another and from where players arrive, with no
 * bridges (owner decision, 2026-12-06). Every number here matches {@code tools/structures.py};
 * GameTests check that they do.
 *
 * <p>The Arcanum school is the first one: a compass in the arrival chest points to it.
 */
public record SchoolSite(SpellSchool school, BlockPos center, int islandRadius, ResourceLocation template,
                         BlockPos templateCenter, int levels, Direction door) {
    /** Half the tower's width: towers are 11×11 ({@code docs/world.md} section 5.1). */
    public static final int TOWER_HALF = 5;
    /** Height of one tower level, floor included. */
    public static final int LEVEL_HEIGHT = 5;

    public static final SchoolSite ARCANUM = new SchoolSite(SpellSchool.ARCANUM,
            new BlockPos(-900, 100, 300), 44, MagicBoom.id("school_arcanum"), new BlockPos(45, 8, 45), 4,
            Direction.EAST);

    public static final SchoolSite IGNIS = new SchoolSite(SpellSchool.IGNIS,
            new BlockPos(400, 100, -1000), 44, MagicBoom.id("school_ignis"), new BlockPos(45, 8, 45), 3,
            Direction.SOUTH);

    // Aer sits south-east on the hub's yellow path, the mirror of Ignis; its door faces south.
    public static final SchoolSite AER = new SchoolSite(SpellSchool.AER,
            new BlockPos(700, 100, 900), 44, MagicBoom.id("school_aer"), new BlockPos(45, 8, 45), 6,
            Direction.SOUTH);
    // Lumen sits south-west on the hub's white path, the mirror of Aer; its door faces south.
    public static final SchoolSite LUMEN = new SchoolSite(SpellSchool.LUMEN,
            new BlockPos(-500, 100, 1000), 44, MagicBoom.id("school_lumen"), new BlockPos(45, 8, 45), 4,
            Direction.SOUTH);
    // Umbra sits north-west on the hub's black path, the mirror of Ignis; its door faces south.
    public static final SchoolSite UMBRA = new SchoolSite(SpellSchool.UMBRA,
            new BlockPos(-1100, 100, -600), 44, MagicBoom.id("school_umbra"), new BlockPos(45, 8, 45), 5,
            Direction.SOUTH);
    /** The master's marker in the school template. */
    // Terra sits due east on the hub's green path, the mirror of Arcanum; its door faces south.
    public static final SchoolSite TERRA = new SchoolSite(SpellSchool.TERRA,
            new BlockPos(1100, 100, 200), 44, MagicBoom.id("school_terra"), new BlockPos(45, 8, 45), 5,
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

    /** The tower's levels above ground (ground and floors); the roof is on top of them. */
    public int levels() {
        return levels;
    }

    /** Floor number of the master's chamber, the top floor (ground is 0). */
    public int masterLevel() {
        return levels - 1;
    }

    /** Where the master stands: in the middle of his chamber, on its floor. */
    public BlockPos masterSpot() {
        return center.above(masterLevel() * LEVEL_HEIGHT + 1);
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
                center.getX() + TOWER_HALF + 1, floorY() + LEVEL_HEIGHT * (levels + 1) + 3, center.getZ() + TOWER_HALF + 1);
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
     * The whole site, the island with some air above: where its creatures live and where
     * its players are looked for.
     */
    public AABB area() {
        AABB island = new AABB(center.getX() - islandRadius, floorY() - 2, center.getZ() - islandRadius,
                center.getX() + islandRadius + 1, floorY() + LEVEL_HEIGHT * (levels + 1) + 8, center.getZ() + islandRadius + 1);
        return island;
    }

    /**
     * Whether the block belongs to the school: the island (top and cone) and everything above it up
     * to the tower's roof.
     */
    public boolean protects(BlockPos pos) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        int y = pos.getY();
        int islandBottom = floorY() - templateCenter.getY();
        int top = floorY() + LEVEL_HEIGHT * (levels + 1) + 20;
        return onIsland(x, z) && y >= islandBottom && y <= top;
    }

    /**
     * Whether something centered at x, z with the given radius keeps clear of the island (by the
     * given margin).
     */
    public boolean clearOf(int x, int z, int radius, int margin) {
        double dx = x - center.getX();
        double dz = z - center.getZ();
        return Math.sqrt(dx * dx + dz * dz) - radius >= islandRadius + margin;
    }
}
