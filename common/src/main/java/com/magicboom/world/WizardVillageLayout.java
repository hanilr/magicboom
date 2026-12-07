package com.magicboom.world;

import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the houses of a wizard village stand around its square ({@code docs/world.md} section 4.3),
 * as offsets from the square's middle, worked out from a seed alone so every chunk the village
 * touches builds the same village. A village is small, medium, large or mega (owner decision,
 * 2026-12-07): bigger ones have more rings of houses and a wider ground. No world access: the
 * rules are unit tested.
 */
public record WizardVillageLayout(int variant, Size size, List<House> houses) {
    /** How many kinds of village there are: each has its own look and its own centerpiece. */
    public static final int VARIANTS = 6;

    /**
     * The four sizes: how far the flattened ground reaches, how wide the square is on each side of
     * the quest board, the distance of each ring of houses from the middle with how many houses it
     * holds (min, max), and how likely this size is (percent).
     */
    public enum Size {
        SMALL(14, 3, 30, new int[][] {{8, 2, 3}}),
        MEDIUM(18, 3, 35, new int[][] {{11, 3, 5}}),
        LARGE(27, 4, 25, new int[][] {{11, 4, 5}, {20, 5, 7}}),
        MEGA(36, 5, 10, new int[][] {{11, 5, 5}, {20, 8, 9}, {29, 11, 13}});

        private final int radius;
        private final int square;
        private final int chance;
        private final int[][] rings;

        Size(int radius, int square, int chance, int[][] rings) {
            this.radius = radius;
            this.square = square;
            this.chance = chance;
            this.rings = rings;
        }

        public int radius() {
            return radius;
        }

        public int square() {
            return square;
        }

        public int minHouses() {
            int total = 0;
            for (int[] ring : rings) {
                total += ring[1];
            }
            return total;
        }

        public int maxHouses() {
            int total = 0;
            for (int[] ring : rings) {
                total += ring[2];
            }
            return total;
        }
    }

    /** A house: its middle's offset, its width (odd), and the side its door is on, toward the square. */
    public record House(int dx, int dz, int size, Direction door) {
    }

    public WizardVillageLayout {
        houses = List.copyOf(houses);
    }

    /** The flattened ground reaches this far from the middle. */
    public int radius() {
        return size.radius;
    }

    /** The square in the middle is this far across on each side of the quest board. */
    public int square() {
        return size.square;
    }

    public static WizardVillageLayout roll(long seed) {
        RandomSource random = RandomSource.create(seed);
        int variant = random.nextInt(VARIANTS);
        int pick = random.nextInt(100);
        Size size = Size.SMALL;
        int sum = 0;
        for (Size candidate : Size.values()) {
            sum += candidate.chance;
            if (pick < sum) {
                size = candidate;
                break;
            }
        }
        List<House> houses = new ArrayList<>();
        for (int[] ring : size.rings) {
            int count = ring[1] + random.nextInt(ring[2] - ring[1] + 1);
            double start = random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < count; i++) {
                double angle = start + i * Math.PI * 2.0 / count + (random.nextDouble() - 0.5) * 0.2;
                int dx = (int) Math.round(Math.cos(angle) * ring[0]);
                int dz = (int) Math.round(Math.sin(angle) * ring[0]);
                // The smallest villages have only small houses.
                int width = size == Size.SMALL || random.nextBoolean() ? 5 : 7;
                // The door faces the square along the axis the house is furthest out on.
                Direction door = Math.abs(dx) >= Math.abs(dz)
                        ? (dx > 0 ? Direction.WEST : Direction.EAST)
                        : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
                houses.add(new House(dx, dz, width, door));
            }
        }
        return new WizardVillageLayout(variant, size, houses);
    }
}
