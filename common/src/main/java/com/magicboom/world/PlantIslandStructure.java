package com.magicboom.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * A small floating island in the Regnum with one species of wand plant (owner decision,
 * 2026-11-30). How often islands appear is data ({@code worldgen/structure_set/plant_islands.json},
 * listed in the Regnum generator's {@code structure_overrides}); this class keeps them clear of the
 * hub.
 */
public final class PlantIslandStructure extends Structure {
    public static final MapCodec<PlantIslandStructure> CODEC = simpleCodec(PlantIslandStructure::new);

    public PlantIslandStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        long seed = context.random().nextLong();
        PlantIslandPiece piece = new PlantIslandPiece(x, z, seed);
        if (!PlantIslandLayout.clearOfHub(x, z, piece.layout().radius()) || !PlantIslandLayout.clearOfSchools(x, z, piece.layout().radius())) {
            return Optional.empty();
        }
        return Optional.of(new GenerationStub(new BlockPos(x, piece.layout().center().getY(), z), builder -> builder.addPiece(piece)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.PLANT_ISLAND.get();
    }
}
