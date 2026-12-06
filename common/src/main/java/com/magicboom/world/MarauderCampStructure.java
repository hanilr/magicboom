package com.magicboom.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * A marauder camp on the Regnum's ground ({@code docs/world.md} section 4.4): the cult's
 * headquarters. How often it appears is data ({@code worldgen/structure_set/marauder_camps.json});
 * this class puts it on the ground the noise made.
 */
public final class MarauderCampStructure extends Structure {
    public static final MapCodec<MarauderCampStructure> CODEC = simpleCodec(MarauderCampStructure::new);
    private static final int MIN_Y = 4;
    private static final int MAX_Y = 52;

    public MarauderCampStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int y = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
        if (y < MIN_Y || y > MAX_Y) {
            return Optional.empty();
        }
        long seed = context.random().nextLong();
        MarauderCampPiece piece = new MarauderCampPiece(new BlockPos(x, y - 1, z), seed);
        return Optional.of(new GenerationStub(new BlockPos(x, y, z), builder -> builder.addPiece(piece)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.MARAUDER_CAMP.get();
    }
}
