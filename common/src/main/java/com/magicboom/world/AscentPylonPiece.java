package com.magicboom.world;

import com.magicboom.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * An ascent pylon: a levelled disc of polished blackstone, four tall pillars with soul fire, and the
 * {@link com.magicboom.block.AscentPadBlock} in the middle.
 */
public final class AscentPylonPiece extends StructurePiece {
    private static final int RADIUS = 6;

    private final BlockPos ground;

    public AscentPylonPiece(BlockPos ground) {
        super(ModStructures.ASCENT_PYLON_PIECE.get(), 0, new BoundingBox(ground.getX() - RADIUS, ground.getY() - 4, ground.getZ() - RADIUS,
                ground.getX() + RADIUS, ground.getY() + 10, ground.getZ() + RADIUS));
        this.ground = ground.immutable();
    }

    public AscentPylonPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.ASCENT_PYLON_PIECE.get(), tag);
        this.ground = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("x", ground.getX());
        tag.putInt("y", ground.getY());
        tag.putInt("z", ground.getZ());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double distance = Math.hypot(dx, dz);
                if (distance > RADIUS - 0.5) {
                    continue;
                }
                for (int up = -4; up <= 10; up++) {
                    Block block = up < -1 ? Blocks.DEEPSLATE : up == -1 ? Blocks.SOUL_SOIL
                            : up == 0 ? (distance <= 3.5 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.SOUL_SAND) : Blocks.AIR;
                    set(level, chunkBox, ground.offset(dx, up, dz), block);
                }
            }
        }
        set(level, chunkBox, ground, ModBlocks.ASCENT_PAD.get());
        for (int sx : new int[] {-3, 3}) {
            for (int sz : new int[] {-3, 3}) {
                for (int up = 1; up <= 6; up++) {
                    set(level, chunkBox, ground.offset(sx, up, sz), up == 6 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS);
                }
                set(level, chunkBox, ground.offset(sx, 7, sz), Blocks.SOUL_FIRE);
            }
        }
        for (int d : new int[] {-2, 2}) {
            set(level, chunkBox, ground.offset(d, 1, 0), Blocks.SOUL_LANTERN);
            set(level, chunkBox, ground.offset(0, 1, d), Blocks.SOUL_LANTERN);
        }
    }

    private static void set(WorldGenLevel level, BoundingBox box, BlockPos pos, Block block) {
        if (pos.getX() >= box.minX() && pos.getX() <= box.maxX() && pos.getZ() >= box.minZ() && pos.getZ() <= box.maxZ()) {
            level.setBlock(pos, block.defaultBlockState(), 2);
        }
    }
}
