package com.magicboom.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * A rare pylon on the Regnum's ground with a pad that carries a player up to the hub (owner
 * decision, 2026-12-06). How rare is data ({@code worldgen/structure_set/ascent_pylons.json}).
 */
public final class AscentPylonStructure extends Structure {
    public static final MapCodec<AscentPylonStructure> CODEC = simpleCodec(AscentPylonStructure::new);

    public AscentPylonStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int y = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
        if (y < 4 || y > 52) {
            return Optional.empty();
        }
        AscentPylonPiece piece = new AscentPylonPiece(new BlockPos(x, y - 1, z));
        return Optional.of(new GenerationStub(new BlockPos(x, y, z), builder -> builder.addPiece(piece)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.ASCENT_PYLON.get();
    }
}
