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

    /** The village's middle, at ground level. */
    public BlockPos ground() {
        return ground;
    }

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
        details(level, chunkBox, palette);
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
        for (int up = 1; up <= 2; up++) {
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

    // --- Life in the village (owner decision, 2026-12-07): roads, lamps, a low wall with gates, stalls, gardens, porches, chimneys ---

    private static final Block[] CARPETS = {Blocks.PURPLE_WOOL, Blocks.WHITE_WOOL, Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.BLACK_WOOL, Blocks.ORANGE_WOOL};
    private static final Block[][] GARDEN = {
            {Blocks.ALLIUM, Blocks.BLUE_ORCHID, Blocks.FERN, Blocks.SHORT_GRASS},
            {Blocks.LILY_OF_THE_VALLEY, Blocks.WHITE_TULIP, Blocks.AZURE_BLUET, Blocks.SHORT_GRASS},
            {Blocks.POPPY, Blocks.RED_TULIP, Blocks.SHORT_GRASS, Blocks.DEAD_BUSH},
            {Blocks.FERN, Blocks.LILY_OF_THE_VALLEY, Blocks.BROWN_MUSHROOM, Blocks.SHORT_GRASS},
            {Blocks.CORNFLOWER, Blocks.ALLIUM, Blocks.FERN, Blocks.DEAD_BUSH},
            {Blocks.ORANGE_TULIP, Blocks.DANDELION, Blocks.SHORT_GRASS, Blocks.DEAD_BUSH}};
    private static final Block[] POTS = {Blocks.POTTED_FERN, Blocks.POTTED_AZURE_BLUET, Blocks.POTTED_ALLIUM, Blocks.POTTED_RED_MUSHROOM,
            Blocks.POTTED_LILY_OF_THE_VALLEY, Blocks.POTTED_BLUE_ORCHID};

    private static long cell(int dx, int dz) {
        return ((long) dx << 32) ^ (dz & 0xFFFFFFFFL);
    }

    private boolean inHouse(int dx, int dz, int margin) {
        for (WizardVillageLayout.House house : layout.houses()) {
            int half = house.size() / 2 + margin;
            if (Math.abs(dx - house.dx()) <= half && Math.abs(dz - house.dz()) <= half) {
                return true;
            }
        }
        return false;
    }

    /** The cells (offsets from the square's middle) of the roads: three-wide main roads along the axes, and a path from every door. */
    private java.util.Set<Long> roads() {
        java.util.Set<Long> cells = new java.util.HashSet<>();
        int edge = WizardVillageLayout.SQUARE + 1;
        for (int along = edge; along <= 17; along++) {
            for (int side = -1; side <= 1; side++) {
                for (int sign : new int[] {-1, 1}) {
                    cells.add(cell(sign * along, side));
                    cells.add(cell(side, sign * along));
                }
            }
        }
        for (WizardVillageLayout.House house : layout.houses()) {
            int half = house.size() / 2;
            int x = house.dx() + house.door().getStepX() * (half + 1);
            int z = house.dz() + house.door().getStepZ() * (half + 1);
            boolean alongX = house.door().getAxis() == Direction.Axis.X;
            // Straight out of the door toward the square, then along the other axis to it.
            for (int guard = 0; guard < 30; guard++) {
                cells.add(cell(x, z));
                if (alongX ? Math.abs(x) > edge : Math.abs(z) > edge) {
                    if (alongX) {
                        x -= Integer.signum(x);
                    } else {
                        z -= Integer.signum(z);
                    }
                } else if (alongX ? Math.abs(z) > WizardVillageLayout.SQUARE : Math.abs(x) > WizardVillageLayout.SQUARE) {
                    if (alongX) {
                        z -= Integer.signum(z);
                    } else {
                        x -= Integer.signum(x);
                    }
                } else {
                    break;
                }
            }
        }
        cells.removeIf(c -> inHouse((int) (c >> 32), (int) (long) c, 0));
        return cells;
    }

    private void details(WorldGenLevel level, BoundingBox box, Palette palette) {
        java.util.Set<Long> roads = roads();
        int variant = layout.variant();
        // Roads: gravel and coarse dirt among the paving, trodden flat with the ground.
        for (long c : roads) {
            int dx = (int) (c >> 32);
            int dz = (int) (long) c;
            if (Math.hypot(dx, dz) > WizardVillageLayout.RADIUS - 1) {
                continue;
            }
            int roll = RandomSource.create(seed ^ BlockPos.asLong(dx, 5, dz)).nextInt(5);
            set(level, box, ground.offset(dx, 0, dz), roll < 2 ? Blocks.GRAVEL : roll == 2 ? Blocks.COARSE_DIRT : palette.paving());
        }
        // Lamp posts every few cells along the roads' edges.
        for (long c : roads) {
            int dx = (int) (c >> 32);
            int dz = (int) (long) c;
            if (Math.floorMod(dx * 3 + dz * 5, 7) != 0 || Math.hypot(dx, dz) > 15) {
                continue;
            }
            int sx = Math.abs(dx) >= Math.abs(dz) ? 0 : 1;
            int lx = dx + (sx == 0 ? 0 : (dx >= 0 ? 2 : -2));
            int lz = dz + (sx == 0 ? (dz >= 0 ? 2 : -2) : 0);
            if (roads.contains(cell(lx, lz)) || inHouse(lx, lz, 1) || Math.abs(lx) <= WizardVillageLayout.SQUARE + 1 && Math.abs(lz) <= WizardVillageLayout.SQUARE + 1) {
                continue;
            }
            set(level, box, ground.offset(lx, 1, lz), Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
            set(level, box, ground.offset(lx, 2, lz), Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
            set(level, box, ground.offset(lx, 3, lz), Blocks.SOUL_LANTERN);
        }
        // A low wall round the village with the main roads as gates, a lantern post now and then.
        for (int dx = -17; dx <= 17; dx++) {
            for (int dz = -17; dz <= 17; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 16.0 || d >= 17.0 || Math.abs(dx) <= 2 || Math.abs(dz) <= 2 || inHouse(dx, dz, 1)) {
                    continue;
                }
                boolean post = Math.floorMod(dx * 5 + dz * 3, 6) == 0;
                set(level, box, ground.offset(dx, 1, dz), post ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.COBBLESTONE_WALL);
                if (post) {
                    set(level, box, ground.offset(dx, 2, dz), Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
                    set(level, box, ground.offset(dx, 3, dz), Blocks.SOUL_LANTERN);
                }
            }
        }
        // Market stalls beside the square, between the houses.
        int stalls = 0;
        for (int i = 0; i < layout.houses().size() && stalls < 2; i++) {
            WizardVillageLayout.House a = layout.houses().get(i);
            WizardVillageLayout.House b = layout.houses().get((i + 1) % layout.houses().size());
            double mx = a.dx() + b.dx();
            double mz = a.dz() + b.dz();
            double len = Math.hypot(mx, mz);
            if (len < 1.0) {
                continue;
            }
            int sx = (int) Math.round(mx / len * 6.0);
            int sz = (int) Math.round(mz / len * 6.0);
            boolean clear = !inHouse(sx, sz, 2);
            for (int ox = -1; ox <= 1 && clear; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    clear &= !roads.contains(cell(sx + ox, sz + oz))
                            && (Math.abs(sx + ox) > WizardVillageLayout.SQUARE || Math.abs(sz + oz) > WizardVillageLayout.SQUARE);
                }
            }
            if (clear) {
                stall(level, box, ground.offset(sx, 0, sz), CARPETS[variant], stalls++);
            }
        }
        // Gardens: flowers, ferns and mushrooms on the bare ground between the buildings.
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -15; dz <= 15; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 5.0 || d > 15.5 || roads.contains(cell(dx, dz)) || inHouse(dx, dz, 1)) {
                    continue;
                }
                RandomSource roll = RandomSource.create(seed ^ BlockPos.asLong(dx, 9, dz));
                if (roll.nextInt(100) < 14) {
                    set(level, box, ground.offset(dx, 1, dz), GARDEN[variant][roll.nextInt(GARDEN[variant].length)]);
                }
            }
        }
        // Porches, chimneys and window boxes on every house.
        int index = 0;
        for (WizardVillageLayout.House house : layout.houses()) {
            BlockPos middle = ground.offset(house.dx(), 0, house.dz());
            int half = house.size() / 2;
            Direction door = house.door();
            BlockPos outside = middle.relative(door, half + 1);
            Direction side = door.getClockWise();
            set(level, box, outside.relative(side, 1).above(), POTS[(variant + index) % POTS.length]);
            set(level, box, outside.relative(side, -1).above(), POTS[(variant + index + 3) % POTS.length]);
            set(level, box, outside.relative(door, 1).relative(side, 2).above(), Blocks.BARREL);
            // The chimney rises through the roof over the far corner and smokes.
            int walls = palette.wallHeight();
            int cx = (half - 1) * (house.dx() >= 0 ? 1 : -1);
            int cz = (half - 1) * (house.dz() >= 0 ? 1 : -1);
            int base = walls + 3;
            for (int up = 0; up < 3; up++) {
                set(level, box, middle.offset(cx, base + up, cz), palette.floor());
            }
            set(level, box, middle.offset(cx, base + 3, cz), Blocks.CAMPFIRE);
            // Window boxes: flowers at the foot of the back wall.
            for (int along = -half + 1; along <= half - 1; along += 2) {
                set(level, box, middle.relative(door.getOpposite(), half + 1).relative(door.getClockWise(), along).above(),
                        GARDEN[variant][Math.floorMod(along + index, GARDEN[variant].length)]);
            }
            index++;
        }
    }

    /** A market stall: four posts, a wool awning, a counter and a hanging lantern; the first sells at a barrel, the second shows wares. */
    private void stall(WorldGenLevel level, BoundingBox box, BlockPos at, Block awning, int kind) {
        for (int ox : new int[] {-1, 1}) {
            for (int oz : new int[] {-1, 1}) {
                set(level, box, at.offset(ox, 1, oz), Blocks.SPRUCE_FENCE);
                set(level, box, at.offset(ox, 2, oz), Blocks.SPRUCE_FENCE);
            }
        }
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                set(level, box, at.offset(ox, 3, oz), awning);
            }
        }
        set(level, box, at.offset(0, 1, 0), kind == 0 ? Blocks.BARREL : Blocks.COMPOSTER);
        set(level, box, at.offset(0, 1, 1), kind == 0 ? Blocks.LOOM : Blocks.FLETCHING_TABLE);
        if (inChunk(box, at.getX(), at.getZ())) {
            level.setBlock(at.offset(0, 2, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true), 2);
        }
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
