package com.magicboom.arena;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.Bridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Where a school's arena stands in the Regnum ({@code docs/combat.md} section 1; owner decision,
 * 2026-12-01: its own floating island beside the school's, joined to it by a bridge). Every number
 * here matches {@code tools/structures.py} (templates {@code arena_arcanum} and
 * {@code bridge_arena_arcanum}, and {@code arena_ignis} and {@code bridge_arena_ignis}); GameTests
 * check that they do.
 *
 * <p>The floor is a circle {@link #FLOOR_RADIUS} blocks out from the center, closed by walls
 * {@link #WALL_HEIGHT} high whose top is the spectators' ledge. The single arch faces
 * {@link #archFacing}; the altar stands just inside it, and the boss appears on the opposite side.
 * Arcanum's arch faces east, toward its bridge (M7c); Ignis's faces west (M8).
 */
public record ArenaSite(SpellSchool school, BlockPos center, int islandRadius, ResourceLocation template,
                        BlockPos templateCenter, Bridge bridge, Direction archFacing) {
    /** The floor's radius: 25 blocks across. */
    public static final int FLOOR_RADIUS = 12;
    /** The walls' outer radius; the ring between the floor and it is the wall and its ledge. */
    public static final int WALL_OUTER_RADIUS = 15;
    /** The walls' height above the floor. */
    public static final int WALL_HEIGHT = 3;
    /** How far below the floor the island's cone reaches. */
    public static final int CONE_DEPTH = 8;
    /** Bridge deck width on each side of its middle; walls one block further out. */
    public static final int BRIDGE_HALF = Bridge.HALF;

    public static final ArenaSite ARCANUM = new ArenaSite(SpellSchool.ARCANUM, new BlockPos(-950, 100, 300), 18,
            MagicBoom.id("arena_arcanum"), new BlockPos(18, CONE_DEPTH, 18),
            new Bridge(new BlockPos(-931, 100, 300), new BlockPos(-915, 100, 300),
                    MagicBoom.id("bridge_arena_arcanum"), new BlockPos(-931, 100, 298)),
            Direction.EAST);

    public static final ArenaSite IGNIS = new ArenaSite(SpellSchool.IGNIS, new BlockPos(465, 100, -1000), 18,
            MagicBoom.id("arena_ignis"), new BlockPos(18, CONE_DEPTH, 18),
            new Bridge(new BlockPos(415, 100, -1000), new BlockPos(446, 100, -1000),
                    MagicBoom.id("bridge_arena_ignis"), new BlockPos(415, 100, -1002)),
            Direction.WEST);

    public static final ArenaSite TERRA = new ArenaSite(SpellSchool.TERRA, new BlockPos(1150, 100, 200), 18,
            MagicBoom.id("arena_terra"), new BlockPos(18, CONE_DEPTH, 18),
            new Bridge(new BlockPos(1131, 100, 200), new BlockPos(1115, 100, 200),
                    MagicBoom.id("bridge_arena_terra"), new BlockPos(1115, 100, 198)),
            Direction.WEST);

    public static final ArenaSite AER = new ArenaSite(SpellSchool.AER, new BlockPos(765, 100, 900), 18,
            MagicBoom.id("arena_aer"), new BlockPos(18, CONE_DEPTH, 18),
            new Bridge(new BlockPos(715, 100, 900), new BlockPos(746, 100, 900),
                    MagicBoom.id("bridge_arena_aer"), new BlockPos(715, 100, 898)),
            Direction.WEST);

    public static final ArenaSite LUMEN = new ArenaSite(SpellSchool.LUMEN, new BlockPos(-565, 100, 1000), 18,
            MagicBoom.id("arena_lumen"), new BlockPos(18, CONE_DEPTH, 18),
            new Bridge(new BlockPos(-546, 100, 1000), new BlockPos(-515, 100, 1000),
                    MagicBoom.id("bridge_arena_lumen"), new BlockPos(-546, 100, 998)),
            Direction.EAST);

    public static final ArenaSite UMBRA = new ArenaSite(SpellSchool.UMBRA, new BlockPos(-1165, 100, -600), 18,
            MagicBoom.id("arena_umbra"), new BlockPos(18, CONE_DEPTH, 18),
            new Bridge(new BlockPos(-1146, 100, -600), new BlockPos(-1115, 100, -600),
                    MagicBoom.id("bridge_arena_umbra"), new BlockPos(-1146, 100, -602)),
            Direction.EAST);

    public static Optional<ArenaSite> of(SpellSchool school) {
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

    /** The arena's id in the players' cleared areas, such as {@code arena_arcanum}. */
    public String areaId() {
        return "arena_" + school.getSerializedName();
    }

    /** Where the template's 0, 0, 0 goes. */
    public BlockPos origin() {
        return center.subtract(templateCenter);
    }

    /** The y of the arena floor. */
    public int floorY() {
        return center.getY();
    }

    private double flatDistance(double x, double z) {
        double dx = x - (center.getX() + 0.5);
        double dz = z - (center.getZ() + 0.5);
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Whether a position is inside the arena: over the floor within the walls, below the top of
     * the walls. The arch and the ledge are not inside.
     */
    public boolean inside(Vec3 pos) {
        return flatDistance(pos.x, pos.z) <= FLOOR_RADIUS + 0.5 && pos.y > floorY() && pos.y < floorY() + WALL_HEIGHT + 1;
    }

    /** The altar that starts a fight: on the floor just inside the arch. */
    public BlockPos altar() {
        return center.offset(archFacing.getStepX() * (FLOOR_RADIUS - 1), 1, archFacing.getStepZ() * (FLOOR_RADIUS - 1));
    }

    /** Where the boss appears: on the side opposite the arch. */
    public BlockPos bossSpawn() {
        return center.offset(-archFacing.getStepX() * 9, 1, -archFacing.getStepZ() * 9);
    }

    /** The inner layer of the arch's opening, which the seal fills while a fight runs. */
    public List<BlockPos> arch() {
        List<BlockPos> arch = new ArrayList<>();
        Direction sideways = archFacing.getClockWise();
        for (int side = -1; side <= 1; side++) {
            for (int dy = 1; dy <= 2; dy++) {
                arch.add(center.offset(archFacing.getStepX() * (FLOOR_RADIUS + 1) + sideways.getStepX() * side, dy,
                        archFacing.getStepZ() * (FLOOR_RADIUS + 1) + sideways.getStepZ() * side));
            }
        }
        return arch;
    }

    /** The floor blocks an arena's hazard takes from phase 2 on, around the center on the diagonals. */
    public List<BlockPos> hazardSpots() {
        // The diagonals are the same whichever way the arch faces.
        return List.of(center.offset(4, 0, 4), center.offset(4, 0, -4), center.offset(-4, 0, 4), center.offset(-4, 0, -4));
    }

    /** Alias for {@link #hazardSpots()}. */
    public List<BlockPos> riftSpots() {
        return hazardSpots();
    }

    /** Spots on the half of the floor opposite the arch where a wave's creatures appear (feet positions). */
    public List<BlockPos> waveSpawns() {
        List<BlockPos> spots = new ArrayList<>();
        Direction opposite = archFacing.getOpposite();
        double base = Math.toDegrees(Math.atan2(opposite.getStepZ(), opposite.getStepX()));
        for (int step = -4; step <= 4; step++) {
            double radians = Math.toRadians(base + step * 20);
            spots.add(center.offset((int) Math.round(Math.cos(radians) * 8), 1, (int) Math.round(Math.sin(radians) * 8)));
        }
        return spots;
    }

    /** The whole arena with its ledge and some air above: where the boss bar shows. */
    public AABB area() {
        return new AABB(center.getX() - islandRadius, floorY() - 2, center.getZ() - islandRadius,
                center.getX() + islandRadius + 1, floorY() + 16, center.getZ() + islandRadius + 1);
    }

    /**
     * Whether the block belongs to the arena: the island (cone, floor, walls, pillars), or its
     * bridge with walls and lanterns.
     */
    public boolean protects(BlockPos pos) {
        int y = pos.getY();
        if (flatDistance(pos.getX() + 0.5, pos.getZ() + 0.5) <= islandRadius + 0.5 && y >= floorY() - CONE_DEPTH
                && y <= floorY() + WALL_HEIGHT + 2) {
            return true;
        }
        return bridge.atBridgeHeight(y) && bridge.onStructure(pos.getX() + 0.5, pos.getZ() + 0.5);
    }

    /**
     * Whether a plant island centered on x, z with this radius keeps {@code margin} blocks clear of
     * the arena island and its bridge.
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
