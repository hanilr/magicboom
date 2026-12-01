package com.magicboom.world;

import com.magicboom.plant.WandPlant;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of one floating plant island ({@code docs/world.md} section 4), worked out from a seed
 * alone so every chunk the island touches builds the same island. No world access: the rules are
 * unit tested.
 */
public record PlantIslandLayout(BlockPos center, int radius, WandPlant species, List<BlockPos> plants) {
    public static final int MIN_RADIUS = 6;
    public static final int MAX_RADIUS = 11;
    public static final int MIN_TOP = 80;
    public static final int MAX_TOP = 110;
    /** No island comes closer to the hub center than this, counted from the island's rim. */
    public static final int HUB_CLEARANCE = 48;
    /** No island comes closer to a school's island rim or bridge than this, counted from its rim. */
    public static final int SCHOOL_CLEARANCE = 24;

    public PlantIslandLayout {
        center = center.immutable();
        plants = List.copyOf(plants);
    }

    /**
     * Whether an island of this radius centered at x, z keeps clear of the hub.
     */
    public static boolean clearOfHub(int x, int z, int radius) {
        double dx = x - RegnumHub.CENTER.getX();
        double dz = z - RegnumHub.CENTER.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        return distance - radius >= HUB_CLEARANCE;
    }

    /**
     * Whether an island of this radius centered at x, z keeps clear of every school's island and
     * bridge, and of its arena island and that bridge (by {@link #SCHOOL_CLEARANCE} blocks).
     */
    public static boolean clearOfSchools(int x, int z, int radius) {
        for (com.magicboom.spell.SpellSchool school : com.magicboom.spell.SpellSchool.values()) {
            if (SchoolSite.of(school).filter(site -> !site.clearOf(x, z, radius, SCHOOL_CLEARANCE)).isPresent()) {
                return false;
            }
            // The school's arena island and its bridge are kept clear the same way (M7c).
            if (com.magicboom.arena.ArenaSite.of(school).filter(arena -> !arena.clearOf(x, z, radius, SCHOOL_CLEARANCE)).isPresent()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Rolls an island centered on x, z. The plants stand on the top layer (y = center.y + 1), at
     * least two blocks inside the rim, spaced by their kind: trees 5 apart, bushes 3, flowers 1.
     */
    public static PlantIslandLayout roll(int x, int z, long seed) {
        RandomSource random = RandomSource.create(seed);
        int radius = MIN_RADIUS + random.nextInt(MAX_RADIUS - MIN_RADIUS + 1);
        int top = MIN_TOP + random.nextInt(MAX_TOP - MIN_TOP + 1);
        WandPlant species = WandPlant.values()[random.nextInt(WandPlant.values().length)];
        BlockPos center = new BlockPos(x, top, z);

        int wanted;
        int spacing;
        switch (species.kind()) {
            case TREE -> {
                wanted = 1 + random.nextInt(3);
                spacing = 5;
            }
            case BUSH -> {
                wanted = 3 + random.nextInt(4);
                spacing = 3;
            }
            default -> {
                wanted = 8 + random.nextInt(7);
                spacing = 1;
            }
        }
        List<BlockPos> plants = new ArrayList<>();
        int reach = radius - 2;
        for (int attempt = 0; attempt < 200 && plants.size() < wanted; attempt++) {
            int dx = random.nextInt(2 * reach + 1) - reach;
            int dz = random.nextInt(2 * reach + 1) - reach;
            if (dx * dx + dz * dz > reach * reach) {
                continue;
            }
            BlockPos spot = center.offset(dx, 1, dz);
            if (plants.stream().allMatch(other -> Math.max(Math.abs(other.getX() - spot.getX()), Math.abs(other.getZ() - spot.getZ())) >= spacing)) {
                plants.add(spot);
            }
        }
        return new PlantIslandLayout(center, radius, species, plants);
    }

    /**
     * How deep the island reaches below its top at a column {@code distance} blocks from the
     * center: an upside-down cone, ragged by {@code wobble} (0–1), at least one block.
     */
    public int depthAt(double distance, double wobble) {
        if (distance > radius + 0.5) {
            return 0;
        }
        return Math.max(1, (int) Math.round((radius + 0.5 - distance) * 1.3 + wobble * 2.0));
    }
}
