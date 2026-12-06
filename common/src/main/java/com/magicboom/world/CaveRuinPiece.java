package com.magicboom.world;

import com.magicboom.MagicBoom;
import com.magicboom.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * One ruined chamber under the ground: a round room six blocks across the middle and five high,
 * one of three kinds ({@link #VARIANTS}), carved out of the rock with its chest. Built once per
 * chunk it touches.
 */
public final class CaveRuinPiece extends StructurePiece {
    /** Crypt, mana grotto, shrine. */
    public static final int VARIANTS = 3;
    private static final int RADIUS = 6;
    private static final int HEIGHT = 5;
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, MagicBoom.id("chests/regnum_ruin"));

    private final BlockPos middle;
    private final long seed;
    private final int variant;
    /** The ground's surface above the ruin: a ladder shaft climbs to it. */
    private final int top;

    public CaveRuinPiece(BlockPos middle, long seed, int top) {
        super(ModStructures.CAVE_RUIN_PIECE.get(), 0, box(middle, top));
        this.middle = middle.immutable();
        this.top = top;
        this.seed = seed;
        this.variant = (int) Math.floorMod(seed, (long) VARIANTS);
    }

    public CaveRuinPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModStructures.CAVE_RUIN_PIECE.get(), tag);
        this.middle = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
        this.seed = tag.getLong("seed");
        this.top = tag.getInt("top");
        this.variant = (int) Math.floorMod(seed, (long) VARIANTS);
    }

    public int variant() {
        return variant;
    }

    private static BoundingBox box(BlockPos middle, int top) {
        return new BoundingBox(middle.getX() - RADIUS - 1, middle.getY() - 2, middle.getZ() - RADIUS - 1,
                middle.getX() + RADIUS + 1, Math.max(middle.getY() + HEIGHT + 2, top + 1), middle.getZ() + RADIUS + 1);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("x", middle.getX());
        tag.putInt("y", middle.getY());
        tag.putInt("z", middle.getZ());
        tag.putLong("seed", seed);
        tag.putInt("top", top);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunk, BlockPos pivot) {
        Block floor = switch (variant) {
            case 0 -> Blocks.DEEPSLATE_TILES;
            case 1 -> Blocks.CALCITE;
            default -> Blocks.POLISHED_BLACKSTONE_BRICKS;
        };
        // The room: a floor, then air up to the ceiling, ragged at the rim.
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                double distance = Math.hypot(dx, dz);
                double wobble = RandomSource.create(seed ^ BlockPos.asLong(dx, 0, dz)).nextDouble();
                if (distance > RADIUS - 0.5 - wobble) {
                    continue;
                }
                set(level, chunkBox, middle.offset(dx, -1, dz), floor);
                for (int up = 0; up < HEIGHT; up++) {
                    set(level, chunkBox, middle.offset(dx, up, dz), Blocks.AIR);
                }
            }
        }
        shaft(level, chunkBox, floor);
        switch (variant) {
            case 0 -> crypt(level, chunkBox);
            case 1 -> grotto(level, chunkBox);
            default -> shrine(level, chunkBox);
        }
    }

    /** A way in: a brick pillar in the room and a ladder up a one-block shaft to the surface. */
    private void shaft(WorldGenLevel level, BoundingBox box, Block pillar) {
        for (int up = 0; up < HEIGHT; up++) {
            set(level, box, middle.offset(RADIUS - 4, up, 0), pillar);
        }
        net.minecraft.world.level.block.state.BlockState ladder = Blocks.LADDER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.EAST);
        for (int y = middle.getY(); y <= top; y++) {
            BlockPos pos = new BlockPos(middle.getX() + RADIUS - 3, y, middle.getZ());
            if (y >= middle.getY() + HEIGHT) {
                set(level, box, pos, Blocks.AIR);
                set(level, box, pos.west(), y < top - 1 ? Blocks.DEEPSLATE_BRICKS : Blocks.SOUL_SOIL);
            }
            if (inChunk(box, pos.getX(), pos.getZ())) {
                level.setBlock(pos, ladder, 2);
            }
        }
    }

    /** Stone coffins along the walls, bones and cobwebs, and the chest in the middle. */
    private void crypt(WorldGenLevel level, BoundingBox box) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos coffin = middle.relative(side, 4);
            set(level, box, coffin, Blocks.STONE_BRICK_SLAB);
            set(level, box, coffin.relative(side.getClockWise()), Blocks.STONE_BRICK_SLAB);
            set(level, box, coffin.above(), Blocks.SKELETON_SKULL);
            set(level, box, coffin.relative(side.getOpposite()).relative(side.getClockWise(), 3), Blocks.BONE_BLOCK);
            set(level, box, coffin.above(HEIGHT - 1), Blocks.COBWEB);
            set(level, box, middle.relative(side, 2).above(HEIGHT - 1), Blocks.SOUL_LANTERN);
        }
        chest(level, box, middle, Direction.NORTH);
    }

    /** A pool of mana in the middle, amethyst in the walls, and the chest at the rim. */
    private void grotto(WorldGenLevel level, BoundingBox box) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.hypot(dx, dz) <= 2.3) {
                    set(level, box, middle.offset(dx, -1, dz), ModBlocks.MANA_POOL.get());
                    set(level, box, middle.offset(dx, -2, dz), Blocks.SOUL_SOIL);
                }
            }
        }
        for (int i = 0; i < 14; i++) {
            RandomSource r = RandomSource.create(seed + i);
            int dx = r.nextInt(2 * RADIUS - 1) - RADIUS + 1;
            int dz = r.nextInt(2 * RADIUS - 1) - RADIUS + 1;
            if (Math.hypot(dx, dz) > 3.0 && Math.hypot(dx, dz) < RADIUS - 1.0) {
                set(level, box, middle.offset(dx, HEIGHT - 1 - r.nextInt(2), dz), r.nextBoolean() ? Blocks.AMETHYST_BLOCK : Blocks.GLOWSTONE);
            }
        }
        chest(level, box, middle.offset(4, 0, 2), Direction.WEST);
    }

    /** An obsidian altar with pillars and soul lanterns, and the chest behind it. */
    private void shrine(WorldGenLevel level, BoundingBox box) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                set(level, box, middle.offset(dx, 0, dz), Blocks.OBSIDIAN);
            }
        }
        set(level, box, middle.above(), Blocks.CRYING_OBSIDIAN);
        set(level, box, middle.above(2), Blocks.SOUL_FIRE);
        for (int sx : new int[] {-3, 3}) {
            for (int sz : new int[] {-3, 3}) {
                for (int up = 0; up < HEIGHT - 1; up++) {
                    set(level, box, middle.offset(sx, up, sz), Blocks.POLISHED_BLACKSTONE);
                }
                set(level, box, middle.offset(sx, HEIGHT - 1, sz), Blocks.SOUL_LANTERN);
            }
        }
        chest(level, box, middle.offset(0, 0, -4), Direction.SOUTH);
    }

    private void chest(WorldGenLevel level, BoundingBox box, BlockPos pos, Direction facing) {
        if (inChunk(box, pos.getX(), pos.getZ())) {
            com.magicboom.entity.ForestStalker.RuinWarden warden = com.magicboom.entity.ModEntities.RUIN_WARDEN.get().create(level.getLevel());
            if (warden != null) {
                warden.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0.0F, 0.0F);
                warden.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), net.minecraft.world.entity.MobSpawnType.STRUCTURE, null);
                level.addFreshEntity(warden);
            }
            level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING, facing), 2);
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(seed ^ pos.asLong()), pos, LOOT);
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
