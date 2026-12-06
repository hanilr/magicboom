package com.magicboom.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * A ruined chamber deep under the Regnum's ground (owner decision, 2026-12-06): a crypt, a mana
 * grotto, or a shrine, with a chest of the wands' materials. How often is data
 * ({@code worldgen/structure_set/cave_ruins.json}).
 */
public final class CaveRuinStructure extends Structure {
    public static final MapCodec<CaveRuinStructure> CODEC = simpleCodec(CaveRuinStructure::new);
    private static final int LOWEST = -48;

    public CaveRuinStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int surface = context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
        // Well below the surface, and above the lava at the bottom.
        int highest = Math.min(-10, surface - 14);
        if (highest <= LOWEST) {
            return Optional.empty();
        }
        int y = LOWEST + context.random().nextInt(highest - LOWEST + 1);
        long seed = context.random().nextLong();
        CaveRuinPiece piece = new CaveRuinPiece(new BlockPos(x, y, z), seed, surface);
        return Optional.of(new GenerationStub(new BlockPos(x, y, z), builder -> builder.addPiece(piece)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.CAVE_RUIN.get();
    }
}
