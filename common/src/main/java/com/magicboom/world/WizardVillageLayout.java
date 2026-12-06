package com.magicboom.world;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the houses of a wizard village stand around its square ({@code docs/world.md} section 4.3),
 * as offsets from the square's middle, worked out from a seed alone so every chunk the village
 * touches builds the same village. No world access: the rules are unit tested.
 */
public record WizardVillageLayout(int variant, List<House> houses) {
    /** How many kinds of village there are: each has its own look and its own square. */
    public static final int VARIANTS = 6;
    /** The village's flattened ground reaches this far from the middle. */
    public static final int RADIUS = 18;
    /** The square in the middle is this far across on each side of the quest board. */
    public static final int SQUARE = 3;

    /** A house: its middle's offset, its width (odd), and the side its door is on, toward the square. */
    public record House(int dx, int dz, int size, Direction door) {
    }

    public WizardVillageLayout {
        houses = List.copyOf(houses);
    }

    public static WizardVillageLayout roll(long seed) {
        RandomSource random = RandomSource.create(seed);
        int variant = random.nextInt(VARIANTS);
        int count = 3 + random.nextInt(3);
        double start = random.nextDouble() * Math.PI * 2.0;
        List<House> houses = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double angle = start + i * Math.PI * 2.0 / count + (random.nextDouble() - 0.5) * 0.3;
            int dx = (int) Math.round(Math.cos(angle) * 11.0);
            int dz = (int) Math.round(Math.sin(angle) * 11.0);
            int size = random.nextBoolean() ? 5 : 7;
            // The door faces the square along the axis the house is furthest out on.
            Direction door = Math.abs(dx) >= Math.abs(dz)
                    ? (dx > 0 ? Direction.WEST : Direction.EAST)
                    : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
            houses.add(new House(dx, dz, size, door));
        }
        return new WizardVillageLayout(variant, houses);
    }
}
