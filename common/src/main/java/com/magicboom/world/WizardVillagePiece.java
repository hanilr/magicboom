package com.magicboom.world;

import com.magicboom.block.ModBlocks;
import com.magicboom.entity.ModEntities;
import com.magicboom.npc.WizardRole;
import com.magicboom.npc.WizardVillagerEntity;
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
 * A wizard village: the ground levelled round a square, and a ring of wizards' houses
 * ({@link WizardVillageLayout}), each village one of six kinds with its own materials and its
 * own centerpiece. Built once per chunk it touches, each time only that chunk's columns; the
 * wizards who live in it are added by the chunk their spot is in. No monsters spawn inside it
 * ({@code spawn_overrides} in the structure data).
 */
public final class WizardVillagePiece extends StructurePiece {
    private static final int DEPTH = 10;
    private static final int HEIGHT = 16;

    /** One kind's materials: wall, corner post, floor, window, roof, roof tip, and the square's paving. */
    private record Palette(Block wall, Block post, Block floor, Block window, Block roof, Block tip, Block paving, int wallHeight) {
    }

    private static final Palette[] PALETTES = {
            // 0 Hat Hollow: dark oak under purple roofs.
            new Palette(Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_LOG, Blocks.DEEPSLATE_BRICKS, Blocks.PURPLE_STAINED_GLASS,
                    Blocks.PURPLE_TERRACOTTA, Blocks.AMETHYST_BLOCK, Blocks.POLISHED_BLACKSTONE_BRICKS, 3),
            // 1 Bone Hamlet: bone and basalt.
            new Palette(Blocks.BONE_BLOCK, Blocks.POLISHED_DIORITE, Blocks.SMOOTH_BASALT, Blocks.WHITE_STAINED_GLASS,
                    Blocks.SMOOTH_BASALT, Blocks.BONE_BLOCK, Blocks.POLISHED_ANDESITE, 3),
            // 2 Crimson Cloister: red brick and crimson wood.
            new Palette(Blocks.CRIMSON_PLANKS, Blocks.CRIMSON_STEM, Blocks.RED_NETHER_BRICKS, Blocks.RED_STAINED_GLASS,
                    Blocks.RED_NETHER_BRICKS, Blocks.SHROOMLIGHT, Blocks.POLISHED_BLACKSTONE_BRICKS, 3),
            // 3 Moss Coven: mossy stone and spruce.
            new Palette(Blocks.MOSSY_COBBLESTONE, Blocks.SPRUCE_LOG, Blocks.MOSSY_STONE_BRICKS, Blocks.LIME_STAINED_GLASS,
                    Blocks.MOSS_BLOCK, Blocks.FLOWERING_AZALEA_LEAVES, Blocks.MOSSY_STONE_BRICKS, 3),
            // 4 Black Spires: tall blackstone towers.
            new Palette(Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.GILDED_BLACKSTONE, Blocks.BLACK_STAINED_GLASS,
                    Blocks.DEEPSLATE_TILES, Blocks.CRYING_OBSIDIAN, Blocks.POLISHED_BLACKSTONE, 5),
            // 5 Amber Camp: baked clay and acacia.
            new Palette(Blocks.ORANGE_TERRACOTTA, Blocks.STRIPPED_ACACIA_LOG, Blocks.SMOOTH_SANDSTONE, Blocks.ORANGE_STAINED_GLASS,
                    Blocks.TERRACOTTA, Blocks.SHROOMLIGHT, Blocks.SMOOTH_RED_SANDSTONE, 3),
    };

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
        Palette palette = PALETTES[layout.variant()];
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
        square(level, chunkBox, palette);
        int index = 0;
        for (WizardVillageLayout.House house : layout.houses()) {
            BlockPos middle = ground.offset(house.dx(), 0, house.dz());
            house(level, chunkBox, middle, house, palette);
            // A wizard lives in each house, standing by the doorway inside.
            wizard(level, chunkBox, middle.relative(house.door(), house.size() / 2 - 1).above(),
                    new WizardRole[] {WizardRole.ALCHEMIST, WizardRole.WOODWRIGHT, WizardRole.SCRIBE}[index++ % 3]);
        }
    }

    /** The square: paving, a quest board, lanterns on posts, and this kind's centerpiece. */
    private void square(WorldGenLevel level, BoundingBox box, Palette palette) {
        int s = WizardVillageLayout.SQUARE;
        for (int dx = -s; dx <= s; dx++) {
            for (int dz = -s; dz <= s; dz++) {
                set(level, box, ground.offset(dx, 0, dz), palette.paving());
            }
        }
        for (int sx : new int[] {-s, s}) {
            for (int sz : new int[] {-s, s}) {
                set(level, box, ground.offset(sx, 1, sz), Blocks.POLISHED_BLACKSTONE_WALL);
                set(level, box, ground.offset(sx, 2, sz), Blocks.SOUL_LANTERN);
            }
        }
        set(level, box, ground.offset(-1, 1, 0), ModBlocks.QUEST_BOARD.get());
        switch (layout.variant()) {
            // A cauldron ring.
            case 0 -> set(level, box, ground.offset(1, 1, 0), Blocks.CAULDRON);
            // A heap of bones.
            case 1 -> {
                set(level, box, ground.offset(1, 1, 0), Blocks.BONE_BLOCK);
                set(level, box, ground.offset(1, 2, 0), Blocks.SKELETON_SKULL);
            }
            // A soul fire.
            case 2 -> {
                set(level, box, ground.offset(1, 0, 0), Blocks.SOUL_SOIL);
                set(level, box, ground.offset(1, 1, 0), Blocks.SOUL_CAMPFIRE);
            }
            // A mana basin.
            case 3 -> {
                set(level, box, ground.offset(1, 0, 0), ModBlocks.MANA_POOL.get());
                set(level, box, ground.offset(1, 0, 1), ModBlocks.MANA_POOL.get());
                set(level, box, ground.offset(2, 0, 0), ModBlocks.MANA_POOL.get());
                set(level, box, ground.offset(2, 0, 1), ModBlocks.MANA_POOL.get());
            }
            // An obelisk.
            case 4 -> {
                for (int up = 1; up <= 5; up++) {
                    set(level, box, ground.offset(1, up, 0), up == 5 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN);
                }
            }
            // A lectern with a book to read by the fire.
            default -> {
                set(level, box, ground.offset(1, 1, 0), Blocks.LECTERN);
                set(level, box, ground.offset(2, 1, 1), Blocks.CAMPFIRE);
            }
        }
        // A wizard minds the square.
        wizard(level, box, ground.offset(0, 1, 2), WizardRole.ELDER);
    }

    private void house(WorldGenLevel level, BoundingBox box, BlockPos middle, WizardVillageLayout.House house, Palette palette) {
        int half = house.size() / 2;
        int walls = palette.wallHeight();
        Direction door = house.door();
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                boolean wallX = Math.abs(dx) == half;
                boolean wallZ = Math.abs(dz) == half;
                set(level, box, middle.offset(dx, 0, dz), palette.floor());
                for (int up = 1; up <= walls; up++) {
                    BlockPos pos = middle.offset(dx, up, dz);
                    if (wallX && wallZ) {
                        set(level, box, pos, palette.post());
                    } else if (wallX || wallZ) {
                        boolean window = up == 2 && (dx + dz) % 2 == 0;
                        set(level, box, pos, window ? palette.window() : palette.wall());
                    }
                }
            }
        }
        BlockPos doorway = middle.relative(door, half);
        for (int up = 0; up <= 2; up++) {
            set(level, box, doorway.above(up), Blocks.AIR);
        }
        set(level, box, doorway.above(3), Blocks.SOUL_LANTERN);
        // A stepped roof like a wizard's hat, with a tip.
        int layer = 0;
        for (int reach = half + 1; reach >= 0; reach--) {
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    if (reach == 0 || Math.abs(dx) == reach || Math.abs(dz) == reach) {
                        set(level, box, middle.offset(dx, walls + 1 + layer, dz), palette.roof());
                    }
                }
            }
            layer++;
        }
        set(level, box, middle.offset(0, walls + 1 + layer, 0), palette.tip());
        // Inside: shelves along the back wall, a brewing stand and a lantern.
        Direction back = door.getOpposite();
        for (int along = -half + 1; along <= half - 1; along++) {
            set(level, box, middle.relative(back, half - 1).relative(back.getClockWise(), along).above(), Blocks.BOOKSHELF);
        }
        set(level, box, middle.relative(door.getClockWise(), half - 1).above(), Blocks.BREWING_STAND);
        set(level, box, middle.above(walls), Blocks.LANTERN);
    }

    /** Adds a wizard at the spot, from the chunk the spot is in. */
    private static void wizard(WorldGenLevel level, BoundingBox box, BlockPos pos, WizardRole role) {
        if (!inChunk(box, pos.getX(), pos.getZ())) {
            return;
        }
        WizardVillagerEntity wizard = ModEntities.WIZARD_VILLAGER.get().create(level.getLevel());
        if (wizard != null) {
            wizard.setRole(role);
            wizard.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(wizard);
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
