package com.magicboom.world;

import com.magicboom.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A wizard village: the ground levelled round a square with a quest board, and a ring of
 * wizards' houses ({@link WizardVillageLayout}). Built once per chunk it touches, each time only
 * that chunk's columns. The village is empty of people for now; no monsters spawn inside it
 * ({@code spawn_overrides} in the structure data).
 */
public final class WizardVillagePiece extends StructurePiece {
    private static final int DEPTH = 10;
    private static final int HEIGHT = 14;

    private final BlockPos ground;
    private final long seed;
    private final WizardVillageLayout layout;

    public WizardVillagePiece(BlockPos ground, long seed) {
        super(ModStructures.WIZARD_VILLAGE_PIECE.get(), 0, box(ground));
        this.ground = ground.immutable();
        this.seed = seed;
        this.layout = WizardVillageLayout.roll(seed);
    }

    public WizardVillagePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.WIZARD_VILLAGE_PIECE.get(), tag);
        this.ground = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        this.seed = tag.getLong("seed");
        this.layout = WizardVillageLayout.roll(seed);
    }

    private static BoundingBox box(BlockPos ground) {
        int r = WizardVillageLayout.RADIUS;
        return new BoundingBox(ground.getX() - r, ground.getY() - DEPTH, ground.getZ() - r,
                ground.getX() + r, ground.getY() + HEIGHT, ground.getZ() + r);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("x", ground.getX());
        tag.putInt("y", ground.getY());
        tag.putInt("z", ground.getZ());
        tag.putLong("seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        int r = WizardVillageLayout.RADIUS;
        // Level the ground: soul sand on top, soul soil and deepslate under it, air above.
        for (int x = ground.getX() - r; x <= ground.getX() + r; x++) {
            for (int z = ground.getZ() - r; z <= ground.getZ() + r; z++) {
                if (!inChunk(chunkBox, x, z) || Math.hypot(x - ground.getX(), z - ground.getZ()) > r) {
                    continue;
                }
                for (int y = ground.getY() - DEPTH; y <= ground.getY() + HEIGHT; y++) {
                    BlockState state = y == ground.getY() ? Blocks.SOUL_SAND.defaultBlockState()
                            : y > ground.getY() ? Blocks.AIR.defaultBlockState()
                            : y >= ground.getY() - 3 ? Blocks.SOUL_SOIL.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
                    level.setBlock(new BlockPos(x, y, z), state, 2);
                }
            }
        }
        // The square: a ring of blackstone bricks round a quest board, soul lanterns on its corners.
        int s = WizardVillageLayout.SQUARE;
        for (int dx = -s; dx <= s; dx++) {
            for (int dz = -s; dz <= s; dz++) {
                set(level, chunkBox, ground.offset(dx, 0, dz), Blocks.POLISHED_BLACKSTONE_BRICKS);
            }
        }
        set(level, chunkBox, ground.above(), ModBlocks.QUEST_BOARD.get());
        for (int sx : new int[] {-s, s}) {
            for (int sz : new int[] {-s, s}) {
                set(level, chunkBox, ground.offset(sx, 1, sz), Blocks.POLISHED_BLACKSTONE_WALL);
                set(level, chunkBox, ground.offset(sx, 2, sz), Blocks.SOUL_LANTERN);
            }
        }
        for (WizardVillageLayout.House house : layout.houses()) {
            house(level, chunkBox, ground.offset(house.dx(), 0, house.dz()), house);
        }
    }

    private void house(WorldGenLevel level, BoundingBox box, BlockPos middle, WizardVillageLayout.House house) {
        int half = house.size() / 2;
        Direction door = house.door();
        // Floor, walls with corner logs and windows, and the doorway.
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                boolean wallX = Math.abs(dx) == half;
                boolean wallZ = Math.abs(dz) == half;
                set(level, box, middle.offset(dx, 0, dz), Blocks.DEEPSLATE_BRICKS);
                for (int up = 1; up <= 3; up++) {
                    BlockPos pos = middle.offset(dx, up, dz);
                    if (wallX && wallZ) {
                        set(level, box, pos, Blocks.DARK_OAK_LOG);
                    } else if (wallX || wallZ) {
                        boolean window = up == 2 && (dx + dz) % 2 == 0;
                        set(level, box, pos, window ? Blocks.PURPLE_STAINED_GLASS : Blocks.DARK_OAK_PLANKS);
                    }
                }
            }
        }
        BlockPos doorway = middle.relative(door, half);
        set(level, box, doorway.above(0), Blocks.AIR);
        set(level, box, doorway.above(1), Blocks.AIR);
        set(level, box, doorway.above(2), Blocks.AIR);
        set(level, box, doorway.above(3), Blocks.SOUL_LANTERN);
        // A stepped roof like a wizard's hat, with an amethyst tip.
        int layer = 0;
        for (int reach = half + 1; reach >= 0; reach--) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (reach == 0 || Math.abs(dx) == reach || Math.abs(dz) == reach) {
                        set(level, box, middle.offset(dx, 4 + layer, dz), Blocks.PURPLE_TERRACOTTA);
                    }
                }
            }
            layer++;
        }
        set(level, box, middle.offset(0, 4 + layer, 0), Blocks.AMETHYST_BLOCK);
        // Inside: shelves along the back wall, a brewing stand and a lantern.
        Direction back = door.getOpposite();
        for (int along = -half + 1; along <= half - 1; along++) {
            BlockPos shelf = middle.relative(back, half - 1).relative(back.getClockWise(), along);
            set(level, box, shelf.above(), Blocks.BOOKSHELF);
        }
        set(level, box, middle.relative(door.getClockWise(), half - 1).above(), Blocks.BREWING_STAND);
        set(level, box, middle.above(3), Blocks.LANTERN);
    }

    private static boolean inChunk(BoundingBox box, int x, int z) {
        return x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ();
    }

    private static void set(WorldGenLevel level, BoundingBox box, BlockPos pos, Block block) {
        if (inChunk(box, pos.getX(), pos.getZ())) {
            level.setBlock(pos, block.defaultBlockState(), 2);
        }
    }
}
