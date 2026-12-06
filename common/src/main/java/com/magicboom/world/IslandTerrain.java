package com.magicboom.world;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * What a floating island is made of, by the Regnum realm (biome) it floats in
 * ({@code docs/world.md} section 4.2). The top is always a block plants can root in. No world
 * access: the table is unit tested.
 */
public enum IslandTerrain {
    MEADOW(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, null, null),
    EMBER(Blocks.COARSE_DIRT, Blocks.COARSE_DIRT, Blocks.BLACKSTONE, Blocks.BLACKSTONE, null),
    VERDANT(Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.ROOTED_DIRT, Blocks.MOSS_CARPET),
    GALE(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.CALCITE, null, Blocks.SHORT_GRASS),
    RADIANT(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.DIORITE, Blocks.SEA_LANTERN, null),
    ARCANE(Blocks.PODZOL, Blocks.DIRT, Blocks.TUFF, Blocks.AMETHYST_BLOCK, null),
    UMBRAL(Blocks.MYCELIUM, Blocks.DIRT, Blocks.DEEPSLATE, null, Blocks.BROWN_MUSHROOM);

    /** Chance per top column of a speckle block replacing the top, and of decor growing on it. */
    public static final double SPECKLE_CHANCE = 0.03;
    public static final double DECOR_CHANCE = 0.12;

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
    @Nullable
    private final Block decor;

    IslandTerrain(Block top, Block soil, Block core, @Nullable Block speckle, @Nullable Block decor) {
        this.top = top;
        this.soil = soil;
        this.core = core;
        this.speckle = speckle;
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
    public Block decor() {
        return decor;
    }
}
