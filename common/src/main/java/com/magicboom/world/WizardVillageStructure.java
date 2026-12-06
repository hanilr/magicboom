package com.magicboom.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * A village of wizards' houses on the Regnum's ground (owner decision, 2026-12-06). How often it
 * appears is data ({@code worldgen/structure_set/wizard_villages.json}); this class puts it on the
 * ground the noise made, ignoring the islands above.
 */
public final class WizardVillageStructure extends Structure {
    public static final MapCodec<WizardVillageStructure> CODEC = simpleCodec(WizardVillageStructure::new);
    /** The ground this high or low is too steep or too deep for a village. */
    private static final int MIN_Y = 4;
    private static final int MAX_Y = 52;

    public WizardVillageStructure(StructureSettings settings) {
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
        WizardVillagePiece piece = new WizardVillagePiece(new BlockPos(x, y - 1, z), seed);
        return Optional.of(new GenerationStub(new BlockPos(x, y, z), builder -> builder.addPiece(piece)));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.WIZARD_VILLAGE.get();
    }
}
