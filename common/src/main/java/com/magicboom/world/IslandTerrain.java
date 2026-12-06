package com.magicboom.world;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What a floating island is made of, by the Regnum realm (biome) it floats in
 * ({@code docs/world.md} section 4.2). The top is always a block plants can root in. No world
 * access: the table is unit tested.
 */
public enum IslandTerrain {
    MEADOW(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, null, null,
            plants(Blocks.SHORT_GRASS, 10, Blocks.TALL_GRASS, 3, Blocks.DANDELION, 2, Blocks.POPPY, 1, Blocks.OXEYE_DAISY, 1, Blocks.AZURE_BLUET, 1)),
    EMBER(Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.BLACKSTONE, Blocks.BLACKSTONE, null,
            plants(Blocks.DEAD_BUSH, 5, Blocks.CRIMSON_ROOTS, 5, Blocks.NETHER_SPROUTS, 2, Blocks.POPPY, 2, Blocks.ORANGE_TULIP, 1)),
    VERDANT(Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.ROOTED_DIRT, Blocks.HANGING_ROOTS,
            plants(Blocks.MOSS_CARPET, 6, Blocks.SHORT_GRASS, 4, Blocks.FERN, 3, Blocks.LARGE_FERN, 1, Blocks.FLOWERING_AZALEA, 1,
                    Blocks.LILY_OF_THE_VALLEY, 2, Blocks.LILAC, 1)),
    GALE(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.CALCITE, null, null,
            plants(Blocks.SHORT_GRASS, 10, Blocks.TALL_GRASS, 3, Blocks.CORNFLOWER, 2, Blocks.BLUE_ORCHID, 1, Blocks.AZURE_BLUET, 2, Blocks.WHITE_TULIP, 1)),
    RADIANT(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.DIORITE, Blocks.SEA_LANTERN, null,
            plants(Blocks.SHORT_GRASS, 6, Blocks.DANDELION, 3, Blocks.OXEYE_DAISY, 3, Blocks.ALLIUM, 1, Blocks.PINK_TULIP, 2, Blocks.PEONY, 1, Blocks.SUNFLOWER, 1)),
    ARCANE(Blocks.PODZOL, Blocks.DIRT, Blocks.TUFF, Blocks.AMETHYST_BLOCK, Blocks.HANGING_ROOTS,
            plants(Blocks.FERN, 6, Blocks.LARGE_FERN, 2, Blocks.BROWN_MUSHROOM, 2, Blocks.RED_MUSHROOM, 1, Blocks.ALLIUM, 2, Blocks.BLUE_ORCHID, 1, Blocks.LILY_OF_THE_VALLEY, 1)),
    UMBRAL(Blocks.MYCELIUM, Blocks.DIRT, Blocks.DEEPSLATE, null, Blocks.HANGING_ROOTS,
            plants(Blocks.BROWN_MUSHROOM, 6, Blocks.RED_MUSHROOM, 2, Blocks.CRIMSON_FUNGUS, 2, Blocks.WARPED_FUNGUS, 2, Blocks.WARPED_ROOTS, 3, Blocks.NETHER_SPROUTS, 2));
    /** Chance per top column of a speckle block replacing the top, and of decor growing on it. */
    public static final double SPECKLE_CHANCE = 0.03;
    public static final double DECOR_CHANCE = 0.3;

    private static final Map<String, IslandTerrain> BY_BIOME = Map.of(
            "ember_barrens", EMBER,
            "verdant_hollows", VERDANT,
            "gale_heights", GALE,
            "radiant_meadows", RADIANT,
            "arcane_reaches", ARCANE,
            "umbral_fens", UMBRAL);

    private final Block top;
    private final Block soil;
    private final Block core;
    @Nullable
    private final Block speckle;
    // What hangs under the island's rim (roots), if anything.
    @Nullable
    private final Block hanging;
    // The plants that grow on the top: each block repeated by its weight.
    private final List<Block> decor;

    IslandTerrain(Block top, Block soil, Block core, @Nullable Block speckle, @Nullable Block hanging, List<Block> decor) {
        this.top = top;
        this.soil = soil;
        this.core = core;
        this.speckle = speckle;
        this.hanging = hanging;
        this.decor = decor;
    }

    /** The terrain for a biome path in the {@code magicboom} namespace; anything unknown is a meadow. */
    public static IslandTerrain forBiome(String path) {
        return BY_BIOME.getOrDefault(path, MEADOW);
    }

    public Block top() {
        return top;
    }

    public Block soil() {
        return soil;
    }

    public Block core() {
        return core;
    }

    @Nullable
    public Block speckle() {
        return speckle;
    }

    @Nullable
    public Block hanging() {
        return hanging;
    }
    /** Every plant that may grow on the top, each repeated by its weight (never empty). */
    public List<Block> decor() {
        return decor;
    }
    /** The plants of the argument pairs (block, weight, block, weight, ...) as one weighted list. */
    private static List<Block> plants(Object... pairs) {
        List<Block> list = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            for (int n = 0; n < (Integer) pairs[i + 1]; n++) {
                list.add((Block) pairs[i]);
            }
        }
        return List.copyOf(list);
    }
}
