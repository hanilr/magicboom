package com.magicboom.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The black shrine structure ({@code docs/world.md} section 2). Where it may appear (rarity,
 * biomes, distance from villages) is data: {@code worldgen/structure_set/black_shrine.json} and the
 * biome tag. This class only adds the "flat ground" rule: the shrine's corners, its middle, and the
 * portal spot in front of it must lie within {@link #MAX_HEIGHT_DIFFERENCE} blocks of each other,
 * on dry land.
 */
public final class BlackShrineStructure extends Structure {
    public static final MapCodec<BlackShrineStructure> CODEC = simpleCodec(BlackShrineStructure::new);
    static final int MAX_HEIGHT_DIFFERENCE = 2;

    public BlackShrineStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        Rotation rotation = Rotation.getRandom(context.random());
        int x = context.chunkPos().getMinBlockX();
        int z = context.chunkPos().getMinBlockZ();

        BoundingBox box = ShrineLayout.bounds(rotation, new BlockPos(x, 0, z));
        PortalFrame.Frame frame = ShrineLayout.portalFrame(rotation, new BlockPos(x, 0, z));
        List<BlockPos> samples = new ArrayList<>(List.of(
                new BlockPos(box.minX(), 0, box.minZ()),
                new BlockPos(box.maxX(), 0, box.minZ()),
                new BlockPos(box.minX(), 0, box.maxZ()),
                new BlockPos(box.maxX(), 0, box.maxZ()),
                box.getCenter(),
                frame.at(2, 0)));

        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (BlockPos sample : samples) {
            int surface = context.chunkGenerator().getFirstOccupiedHeight(sample.getX(), sample.getZ(),
                    Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
            int floor = context.chunkGenerator().getFirstOccupiedHeight(sample.getX(), sample.getZ(),
                    Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            // Water above the ground: the surface and the ocean floor heightmaps differ.
            if (surface != floor) {
                return Optional.empty();
            }
            lowest = Math.min(lowest, surface);
            highest = Math.max(highest, surface);
        }
        if (highest - lowest > MAX_HEIGHT_DIFFERENCE) {
            return Optional.empty();
        }

        // The floor sits on the lowest sampled ground block, so the shrine never floats; higher
        // ground inside is cleared by the template's air.
        BlockPos origin = new BlockPos(x, lowest, z);
        return Optional.of(new GenerationStub(origin,
                builder -> builder.addPiece(new BlackShrinePiece(context.structureTemplateManager(), origin, rotation))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.BLACK_SHRINE.get();
    }
}
