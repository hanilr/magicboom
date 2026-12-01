package com.magicboom.arena;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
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
 * {@code bridge_arena_arcanum}); GameTests check that they do. Only the Arcanum arena exists so far.
 *
 * <p>The floor is a circle {@link #FLOOR_RADIUS} blocks out from the center, closed by walls
 * {@link #WALL_HEIGHT} high whose top is the spectators' ledge. The single arch is in the east
 * wall, toward the bridge; the altar stands just inside it, and the boss appears on the west side.
 */
public record ArenaSite(SpellSchool school, BlockPos center, int islandRadius, ResourceLocation template,
                        BlockPos templateCenter, ResourceLocation bridgeTemplate, BlockPos bridgeOrigin, int bridgeLength) {
    /** The floor's radius: 25 blocks across. */
    public static final int FLOOR_RADIUS = 12;
    /** The walls' outer radius; the ring between the floor and it is the wall and its ledge. */
    public static final int WALL_OUTER_RADIUS = 15;
    /** The walls' height above the floor. */
    public static final int WALL_HEIGHT = 3;
    /** How far below the floor the island's cone reaches. */
    public static final int CONE_DEPTH = 8;
    /** Bridge deck width on each side of its middle; walls one block further out. */
    public static final int BRIDGE_HALF = 1;

    public static final ArenaSite ARCANUM = new ArenaSite(SpellSchool.ARCANUM, new BlockPos(-160, 100, 0), 18,
            MagicBoom.id("arena_arcanum"), new BlockPos(18, CONE_DEPTH, 18),
            MagicBoom.id("bridge_arena_arcanum"), new BlockPos(-141, 100, -2), 17);

    public static Optional<ArenaSite> of(SpellSchool school) {
        return school == SpellSchool.ARCANUM ? Optional.of(ARCANUM) : Optional.empty();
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
        return center.offset(FLOOR_RADIUS - 1, 1, 0);
    }

    /** Where the boss appears: on the west side, opposite the arch. */
    public BlockPos bossSpawn() {
        return center.offset(-9, 1, 0);
    }

    /** The inner layer of the arch's opening, which the seal fills while a fight runs. */
    public List<BlockPos> arch() {
        List<BlockPos> arch = new ArrayList<>();
        for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 1; dy <= 2; dy++) {
                arch.add(center.offset(FLOOR_RADIUS + 1, dy, dz));
            }
        }
        return arch;
    }

    /** The floor blocks the rift pads take from phase 2 on, around the center on the diagonals. */
    public List<BlockPos> riftSpots() {
        return List.of(center.offset(4, 0, 4), center.offset(4, 0, -4), center.offset(-4, 0, 4), center.offset(-4, 0, -4));
    }

    /** Spots on the west half of the floor where a wave's creatures appear (feet positions). */
    public List<BlockPos> waveSpawns() {
        List<BlockPos> spots = new ArrayList<>();
        for (int angle = 100; angle <= 260; angle += 20) {
            double radians = Math.toRadians(angle);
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
        int west = bridgeOrigin.getX();
        return pos.getX() >= west && pos.getX() < west + bridgeLength && pos.getZ() >= bridgeOrigin.getZ()
                && pos.getZ() < bridgeOrigin.getZ() + 2 * BRIDGE_HALF + 3 && y >= bridgeOrigin.getY() && y <= bridgeOrigin.getY() + 2;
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
        boolean alongBridge = x + radius >= bridgeOrigin.getX() - margin && x - radius <= bridgeOrigin.getX() + bridgeLength + margin;
        boolean acrossBridge = Math.abs(z - (bridgeOrigin.getZ() + 2)) - radius < margin + 2;
        return !(alongBridge && acrossBridge);
    }
}
