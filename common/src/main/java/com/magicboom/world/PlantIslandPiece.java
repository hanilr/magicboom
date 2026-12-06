package com.magicboom.world;

import com.magicboom.plant.ModPlants;
import com.magicboom.plant.WandPlant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * One floating plant island, built from its seed ({@link PlantIslandLayout}). It is placed once per
 * chunk it touches, each time building only that chunk's columns and the plants rooted there.
 */
public final class PlantIslandPiece extends StructurePiece {
    // Room above the top for the tallest tree (a Celtis), so the piece box holds it.
    private static final int HEADROOM = 18;
    // Room beside the rim for wide crowns (a Celtis or a Vitex) that reach past the ground.
    private static final int CROWN_REACH = 4;

    private final long seed;
    private final PlantIslandLayout layout;

    public PlantIslandPiece(int x, int z, long seed) {
        this(PlantIslandLayout.roll(x, z, seed), seed);
    }

    private PlantIslandPiece(PlantIslandLayout layout, long seed) {
        super(ModStructures.PLANT_ISLAND_PIECE.get(), 0, box(layout));
        this.seed = seed;
        this.layout = layout;
    }

    public PlantIslandPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.PLANT_ISLAND_PIECE.get(), tag);
        this.seed = tag.getLong("seed");
        this.layout = PlantIslandLayout.roll(tag.getInt("x"), tag.getInt("z"), seed);
    }

    private static BoundingBox box(PlantIslandLayout layout) {
        BlockPos center = layout.center();
        int radius = layout.radius();
        int depth = layout.depthAt(0.0, 1.0);
        int reach = radius + 1 + CROWN_REACH;
        return new BoundingBox(center.getX() - reach, center.getY() - depth, center.getZ() - reach,
                center.getX() + reach, center.getY() + HEADROOM, center.getZ() + reach);
    }

    public PlantIslandLayout layout() {
        return layout;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putLong("seed", seed);
        tag.putInt("x", layout.center().getX());
        tag.putInt("z", layout.center().getZ());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        BlockPos center = layout.center();
        int radius = layout.radius();
        // The realm the island floats in decides what it is made of; the same answer in every chunk pass.
        IslandTerrain terrain = level.getBiome(center).unwrapKey()
                .map(key -> IslandTerrain.forBiome(key.location().getPath())).orElse(IslandTerrain.MEADOW);
        for (int x = center.getX() - radius - 1; x <= center.getX() + radius + 1; x++) {
            for (int z = center.getZ() - radius - 1; z <= center.getZ() + radius + 1; z++) {
                if (x < chunkBox.minX() || x > chunkBox.maxX() || z < chunkBox.minZ() || z > chunkBox.maxZ()) {
                    continue;
                }
                double distance = Math.hypot(x - center.getX(), z - center.getZ());
                // The same wobble for a column in every chunk pass: a hash of the column and seed.
                double wobble = RandomSource.create(seed ^ BlockPos.asLong(x, 0, z)).nextDouble();
                int depth = layout.depthAt(distance, wobble);
                RandomSource column = RandomSource.create(seed ^ BlockPos.asLong(x, 1, z));
                for (int down = 0; down < depth; down++) {
                    var block = down == 0 ? terrain.top() : down <= 2 ? terrain.soil() : terrain.core();
                    if (down == 0 && terrain.speckle() != null && column.nextDouble() < IslandTerrain.SPECKLE_CHANCE) {
                        block = terrain.speckle();
                    }
                    level.setBlock(new BlockPos(x, center.getY() - down, z), block.defaultBlockState(), 2);
                }
                BlockPos top = new BlockPos(x, center.getY(), z);
                if (depth > 0 && column.nextDouble() < IslandTerrain.DECOR_CHANCE && level.getBlockState(top).is(terrain.top())) {
                    var plant = terrain.decor().get(column.nextInt(terrain.decor().size())).defaultBlockState();
                    if (plant.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock) {
                        net.minecraft.world.level.block.DoublePlantBlock.placeAt(level, plant, top.above(), 2);
                    } else {
                        level.setBlock(top.above(), plant, 2);
                    }
                }
                // Roots hang from the underside, mostly toward the rim.
                if (depth > 0 && terrain.hanging() != null && column.nextDouble() < 0.08 + 0.1 * (distance / radius)) {
                    level.setBlock(new BlockPos(x, center.getY() - depth, z), terrain.hanging().defaultBlockState(), 2);
                }
            }
        }
        var features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for (BlockPos root : layout.plants()) {
            if (!chunkBox.isInside(root)) {
                continue;
            }
            RandomSource plantRandom = RandomSource.create(seed ^ root.asLong());
            if (layout.species() == WandPlant.ECHINACEA) {
                level.setBlock(root, ModPlants.ECHINACEA.get().defaultBlockState(), 2);
            } else {
                features.getOptional(ModPlants.tree(layout.species()))
                        .ifPresent(feature -> feature.place(level, generator, plantRandom, root));
            }
        }
    }
}
