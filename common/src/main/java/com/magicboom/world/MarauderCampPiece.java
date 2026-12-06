package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.entity.DreadRaider;
import com.magicboom.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A marauder camp: a palisade round a fire pit, three tents (the warlord's holds the chest), a
 * watchtower with a hexer on it, and a war banner. Built once per chunk it touches, each time only
 * that chunk's columns; its guards are added by the chunk their spot is in, and stay.
 */
public final class MarauderCampPiece extends StructurePiece {
    public static final int RADIUS = 15;
    private static final int DEPTH = 10;
    private static final int HEIGHT = 14;
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, MagicBoom.id("chests/marauder_camp"));
    private static final Block[] WOOL = {Blocks.BLACK_WOOL, Blocks.GRAY_WOOL, Blocks.RED_WOOL, Blocks.BROWN_WOOL, Blocks.PURPLE_WOOL};

    private final BlockPos ground;
    private final long seed;

    public MarauderCampPiece(BlockPos ground, long seed) {
        super(ModStructures.MARAUDER_CAMP_PIECE.get(), 0, box(ground));
        this.ground = ground.immutable();
        this.seed = seed;
    }

    public MarauderCampPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.MARAUDER_CAMP_PIECE.get(), tag);
        this.ground = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        this.seed = tag.getLong("seed");
    }

    private static BoundingBox box(BlockPos ground) {
        return new BoundingBox(ground.getX() - RADIUS, ground.getY() - DEPTH, ground.getZ() - RADIUS,
                ground.getX() + RADIUS, ground.getY() + HEIGHT, ground.getZ() + RADIUS);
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
        // Level the ground: packed soul soil and coarse dirt on top, then soul soil and deepslate, air above.
        for (int x = ground.getX() - RADIUS; x <= ground.getX() + RADIUS; x++) {
            for (int z = ground.getZ() - RADIUS; z <= ground.getZ() + RADIUS; z++) {
                if (!inChunk(chunkBox, x, z) || Math.hypot(x - ground.getX(), z - ground.getZ()) > RADIUS) {
                    continue;
                }
                boolean trampled = RandomSource.create(seed ^ BlockPos.asLong(x, 7, z)).nextInt(3) == 0;
                for (int y = ground.getY() - DEPTH; y <= ground.getY() + HEIGHT; y++) {
                    BlockState state = y == ground.getY() ? (trampled ? Blocks.COARSE_DIRT : Blocks.SOUL_SOIL).defaultBlockState()
                            : y > ground.getY() ? Blocks.AIR.defaultBlockState()
                            : y >= ground.getY() - 3 ? Blocks.SOUL_SOIL.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
                    level.setBlock(new BlockPos(x, y, z), state, 2);
                }
            }
        }
        palisade(level, chunkBox);
        firePit(level, chunkBox);
        RandomSource rolls = RandomSource.create(seed);
        // Three tents round the fire; the one in the back is the warlord's.
        tent(level, chunkBox, new BlockPos(0, 0, -8), WOOL[rolls.nextInt(WOOL.length)], true);
        tent(level, chunkBox, new BlockPos(-8, 0, 3), WOOL[rolls.nextInt(WOOL.length)], false);
        tent(level, chunkBox, new BlockPos(7, 0, 8), WOOL[rolls.nextInt(WOOL.length)], false);
        tower(level, chunkBox);
        banner(level, chunkBox);
        // The guards: four marauders at the fire, a hexer on the tower, the warlord in his tent.
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2.0 + 0.6;
            guard(level, chunkBox, ground.offset((int) Math.round(Math.cos(angle) * 3), 1, (int) Math.round(Math.sin(angle) * 3)), ModEntities.MARAUDER.get());
        }
        guard(level, chunkBox, ground.offset(10, 8, 0), ModEntities.HEXER.get());
        guard(level, chunkBox, ground.offset(0, 1, -9), ModEntities.WARLORD.get());
    }

    private void palisade(WorldGenLevel level, BoundingBox box) {
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 12.0 || d >= 13.0) {
                    continue;
                }
                // Two gates, north and south of the fire, three wide.
                if (Math.abs(dx) <= 1) {
                    continue;
                }
                int height = 3 + ((dx * 7 + dz * 13) & 1);
                for (int up = 1; up <= height; up++) {
                    set(level, box, ground.offset(dx, up, dz), Blocks.SPRUCE_LOG);
                }
                set(level, box, ground.offset(dx, height + 1, dz), Blocks.SPRUCE_FENCE);
            }
        }
        // Skulls on spikes either side of the gates.
        for (int sz : new int[] {-12, 12}) {
            for (int sx : new int[] {-3, 3}) {
                set(level, box, ground.offset(sx, 1, sz), Blocks.SPRUCE_FENCE);
                set(level, box, ground.offset(sx, 2, sz), Blocks.SPRUCE_FENCE);
                set(level, box, ground.offset(sx, 3, sz), Blocks.SKELETON_SKULL);
            }
        }
    }

    private void firePit(WorldGenLevel level, BoundingBox box) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, box, ground.offset(dx, 0, dz), Blocks.BLACKSTONE);
                if (Math.max(Math.abs(dx), Math.abs(dz)) == 2 && (dx + dz) % 2 == 0) {
                    set(level, box, ground.offset(dx, 1, dz), Blocks.BLACKSTONE_SLAB);
                }
            }
        }
        set(level, box, ground.offset(0, 1, 0), Blocks.SOUL_CAMPFIRE);
        // Stumps to sit on, and a cauldron of something that bubbles.
        for (int[] at : new int[][] {{4, 1}, {-4, -1}, {1, 4}, {-1, -4}}) {
            set(level, box, ground.offset(at[0], 1, at[1]), Blocks.STRIPPED_SPRUCE_LOG);
        }
        set(level, box, ground.offset(3, 1, -3), Blocks.CAULDRON);
        set(level, box, ground.offset(-3, 1, 3), Blocks.BARREL);
    }

    /** A tent 5 wide and 7 long, its door on the south end; the warlord's also has a chest and a lantern. */
    private void tent(WorldGenLevel level, BoundingBox box, BlockPos at, Block wool, boolean warlord) {
        BlockPos middle = ground.offset(at.getX(), 0, at.getZ());
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, box, middle.offset(dx, 0, dz), Blocks.BLACK_CARPET);
                int h = 3 - Math.abs(dz);
                // The roof is a single layer of wool; the north end is closed, the south end open at the door.
                set(level, box, middle.offset(dx, h, dz), wool);
                if (dx == -3) {
                    for (int up = 1; up < h; up++) {
                        set(level, box, middle.offset(dx, up, dz), wool);
                    }
                }
                if (dx == 3 && dz != 0) {
                    for (int up = 1; up < h; up++) {
                        set(level, box, middle.offset(dx, up, dz), wool);
                    }
                }
            }
        }
        set(level, box, middle.offset(0, 2, 0), Blocks.LANTERN);
        set(level, box, middle.offset(-2, 1, 0), Blocks.BARREL);
        if (warlord) {
            BlockPos chest = middle.offset(-2, 1, 1);
            if (inChunk(box, chest.getX(), chest.getZ())) {
                level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.EAST), 2);
                RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed ^ chest.asLong()), chest, LOOT);
            }
            set(level, box, middle.offset(-2, 1, -1), Blocks.RED_CARPET);
            set(level, box, middle.offset(1, 1, 1), Blocks.LECTERN);
        } else {
            set(level, box, middle.offset(-2, 1, 1), Blocks.HAY_BLOCK);
            set(level, box, middle.offset(-2, 1, -1), Blocks.HAY_BLOCK);
            set(level, box, middle.offset(1, 0, -1), Blocks.RED_CARPET);
        }
    }

    /** A watchtower east of the fire: four legs, a railed platform and a ladder. */
    private void tower(WorldGenLevel level, BoundingBox box) {
        for (int sx : new int[] {8, 10}) {
            for (int sz : new int[] {-1, 1}) {
                for (int up = 1; up <= 7; up++) {
                    set(level, box, ground.offset(sx, up, sz), Blocks.SPRUCE_LOG);
                }
            }
        }
        for (int dx = 7; dx <= 11; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                set(level, box, ground.offset(dx, 7, dz), Blocks.SPRUCE_PLANKS);
                if (dx == 7 || dx == 11 || dz == -2 || dz == 2) {
                    set(level, box, ground.offset(dx, 8, dz), Blocks.SPRUCE_FENCE);
                }
            }
        }
        // The ladder up the west side, and a hole for it.
        for (int up = 1; up <= 7; up++) {
            if (inChunk(box, ground.getX() + 7, ground.getZ() + 1)) {
                level.setBlock(ground.offset(7, up, 1), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST), 2);
            }
        }
        set(level, box, ground.offset(7, 7, 1), Blocks.AIR);
        set(level, box, ground.offset(7, 8, 1), Blocks.AIR);
        set(level, box, ground.offset(9, 8, 0), Blocks.SOUL_LANTERN);
        set(level, box, ground.offset(9, 9, 0), Blocks.AIR);
    }

    /** A tall pole behind the fire flying the cult's black banner. */
    private void banner(WorldGenLevel level, BoundingBox box) {
        for (int up = 1; up <= 6; up++) {
            set(level, box, ground.offset(-1, up, 6), Blocks.SPRUCE_FENCE);
        }
        set(level, box, ground.offset(-1, 7, 6), Blocks.BLACK_BANNER);
    }

    /** Adds a camp guard at the spot, from the chunk the spot is in; it never despawns. */
    private void guard(WorldGenLevel level, BoundingBox box, BlockPos pos, EntityType<? extends DreadRaider> type) {
        if (!inChunk(box, pos.getX(), pos.getZ())) {
            return;
        }
        DreadRaider guard = type.create(level.getLevel());
        if (guard != null) {
            guard.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
            guard.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            guard.setPersistenceRequired();
            level.addFreshEntity(guard);
        }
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
