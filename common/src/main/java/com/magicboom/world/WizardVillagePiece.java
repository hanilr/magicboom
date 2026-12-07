package com.magicboom.world;

import com.magicboom.block.ModBlocks;
import com.magicboom.entity.ModEntities;
import com.magicboom.npc.WizardRole;
import com.magicboom.npc.WizardVillagerEntity;
import net.minecraft.world.entity.EntityType;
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

    /** How far the village's flattened ground reaches from its middle. */
    public int radius() {
        return layout.radius();
    }

    /** The village's middle, at ground level. */
    public BlockPos ground() {
        return ground;
    }

    public WizardVillagePiece(BlockPos ground, long seed) {
        super(ModStructures.WIZARD_VILLAGE_PIECE.get(), 0, box(ground, WizardVillageLayout.roll(seed).radius()));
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

    private static BoundingBox box(BlockPos ground, int r) {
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
        int r = layout.radius();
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
        // Magic golems stand guard on the roads off the square.
        int out = layout.square() + 2;
        int[][] posts = {{out, 0}, {-out, 0}, {0, out}};
        for (int i = 0; i < Math.max(1, layout.size().ordinal()); i++) {
            BlockPos post = ground.offset(posts[i][0], 1, posts[i][1]);
            if (inChunk(chunkBox, post.getX(), post.getZ())) {
                spawn(level, ModEntities.MAGIC_GOLEM.get(), post);
            }
        }
    }

    /** The square: paving, a quest board, lanterns on posts, and this kind's centerpiece. */
    private void square(WorldGenLevel level, BoundingBox box, Palette palette) {
        int s = layout.square();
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
        int edge = layout.square() + 1;
        for (int along = edge; along <= layout.radius() - 1; along++) {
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
            // Two cells out of the door toward the square, then along the other axis to the main road.
            for (int out = 0; out < 3; out++) {
                cells.add(cell(x, z));
                x += house.door().getStepX();
                z += house.door().getStepZ();
            }
            for (int guard = 0; guard < 40 && (alongX ? Math.abs(z) > 1 : Math.abs(x) > 1); guard++) {
                cells.add(cell(x, z));
                if (alongX) {
                    z -= Integer.signum(z);
                } else {
                    x -= Integer.signum(x);
                }
            }
        }
        cells.removeIf(c -> inHouse((int) (c >> 32), (int) (long) c, 0));
        return cells;
    }

    private void details(WorldGenLevel level, BoundingBox box, Palette palette) {
        java.util.Set<Long> roads = roads();
        int variant = layout.variant();
        java.util.Set<Long> stallTaken = new java.util.HashSet<>();
        // Roads: gravel and coarse dirt among the paving, trodden flat with the ground.
        for (long c : roads) {
            int dx = (int) (c >> 32);
            int dz = (int) (long) c;
            if (Math.hypot(dx, dz) > layout.radius() - 1) {
                continue;
            }
            int roll = RandomSource.create(seed ^ BlockPos.asLong(dx, 5, dz)).nextInt(5);
            set(level, box, ground.offset(dx, 0, dz), roll < 2 ? Blocks.GRAVEL : roll == 2 ? Blocks.COARSE_DIRT : palette.paving());
        }
        farmsAndPens(level, box, roads, stallTaken);
        // Lamp posts every few cells along the roads' edges.
        for (long c : roads) {
            int dx = (int) (c >> 32);
            int dz = (int) (long) c;
            if (Math.floorMod(dx * 3 + dz * 5, 7) != 0 || Math.hypot(dx, dz) > layout.radius() - 3) {
                continue;
            }
            int sx = Math.abs(dx) >= Math.abs(dz) ? 0 : 1;
            int lx = dx + (sx == 0 ? 0 : (dx >= 0 ? 2 : -2));
            int lz = dz + (sx == 0 ? (dz >= 0 ? 2 : -2) : 0);
            if (roads.contains(cell(lx, lz)) || stallTaken.contains(cell(lx, lz)) || inHouse(lx, lz, 1) || Math.abs(lx) <= layout.square() + 1 && Math.abs(lz) <= layout.square() + 1) {
                continue;
            }
            set(level, box, ground.offset(lx, 1, lz), Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
            set(level, box, ground.offset(lx, 2, lz), Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
            set(level, box, ground.offset(lx, 3, lz), Blocks.SOUL_LANTERN);
        }
        // A low wall round the village with the main roads as gates, a lantern post now and then.
        int wall = layout.radius() - 1;
        for (int dx = -wall; dx <= wall; dx++) {
            for (int dz = -wall; dz <= wall; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < wall - 1.0 || d >= wall || Math.abs(dx) <= 2 || Math.abs(dz) <= 2 || inHouse(dx, dz, 1)) {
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
        // Market stalls round the square, where nothing else stands: one in a small village, up to four in a mega one.
        int stalls = 0;
        int maxStalls = 1 + layout.size().ordinal();
        double stallRing = layout.square() + 3.5;
        for (int i = 0; i < 16 && stalls < maxStalls; i++) {
            double angle = i * Math.PI / 8.0 + 0.4;
            int sx = (int) Math.round(Math.cos(angle) * stallRing);
            int sz = (int) Math.round(Math.sin(angle) * stallRing);
            boolean clear = !inHouse(sx, sz, 2);
            for (int ox = -2; ox <= 2 && clear; ox++) {
                for (int oz = -2; oz <= 2; oz++) {
                    clear &= !roads.contains(cell(sx + ox, sz + oz))
                            && (Math.abs(sx + ox) > layout.square() || Math.abs(sz + oz) > layout.square())
                            && !stallTaken.contains(cell(sx + ox, sz + oz));
                }
            }
            if (clear) {
                for (int ox = -2; ox <= 2; ox++) {
                    for (int oz = -2; oz <= 2; oz++) {
                        stallTaken.add(cell(sx + ox, sz + oz));
                    }
                }
                stall(level, box, ground.offset(sx, 0, sz), CARPETS[(variant + stalls) % CARPETS.length], stalls++);
            }
        }
        // Gardens: flowers, ferns and mushrooms on the bare ground between the buildings.
        int bound = layout.radius() - 2;
        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < layout.square() + 2.0 || d > bound + 0.5 || stallTaken.contains(cell(dx, dz)) || roads.contains(cell(dx, dz)) || inHouse(dx, dz, 1)) {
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

    /** Fields and animal pens, 5 by 5, on free ground: one of each in a small or medium village, up to three in a mega one. */
    private void farmsAndPens(WorldGenLevel level, BoundingBox box, java.util.Set<Long> roads, java.util.Set<Long> taken) {
        int wanted = 2 * Math.max(1, layout.size().ordinal());
        int placed = 0;
        int reach = layout.radius() - 2;
        // Outermost free spots first, spread round the village; the same in every chunk.
        for (int ring = reach - 2; ring > layout.square() + 2 && placed < wanted; ring--) {
            for (int i = 0; i < 48 && placed < wanted; i++) {
                double angle = (i * 17 % 48) * Math.PI / 24.0;
                int px = (int) Math.round(Math.cos(angle) * ring);
                int pz = (int) Math.round(Math.sin(angle) * ring);
                boolean clear = true;
                for (int ox = -2; ox <= 2 && clear; ox++) {
                    for (int oz = -2; oz <= 2 && clear; oz++) {
                        int x = px + ox;
                        int z = pz + oz;
                        clear = Math.hypot(x, z) <= reach && !roads.contains(cell(x, z)) && !inHouse(x, z, 1) && !taken.contains(cell(x, z))
                                && (Math.abs(x) > layout.square() || Math.abs(z) > layout.square());
                    }
                }
                if (!clear) {
                    continue;
                }
                for (int ox = -2; ox <= 2; ox++) {
                    for (int oz = -2; oz <= 2; oz++) {
                        taken.add(cell(px + ox, pz + oz));
                    }
                }
                BlockPos middle = ground.offset(px, 0, pz);
                if (placed % 2 == 0) {
                    field(level, box, middle, placed / 2);
                } else {
                    pen(level, box, middle, placed / 2);
                }
                placed++;
            }
        }
    }

    private void field(WorldGenLevel level, BoundingBox box, BlockPos middle, int kind) {
        Block crop = new Block[] {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES}[(layout.variant() + kind) % 3];
        BlockState grown = ((net.minecraft.world.level.block.CropBlock) crop).getStateForAge(7);
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -2; oz <= 2; oz++) {
                BlockPos soil = middle.offset(ox, 0, oz);
                if (!inChunk(box, soil.getX(), soil.getZ())) {
                    continue;
                }
                if (ox == 0 && oz == 0) {
                    level.setBlock(soil, Blocks.WATER.defaultBlockState(), 2);
                } else {
                    level.setBlock(soil, Blocks.FARMLAND.defaultBlockState().setValue(net.minecraft.world.level.block.FarmBlock.MOISTURE, 7), 2);
                    level.setBlock(soil.above(), grown, 2);
                }
            }
        }
    }

    private void pen(WorldGenLevel level, BoundingBox box, BlockPos middle, int kind) {
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -2; oz <= 2; oz++) {
                BlockPos at = middle.offset(ox, 1, oz);
                if (inChunk(box, at.getX(), at.getZ()) && (Math.abs(ox) == 2 || Math.abs(oz) == 2)) {
                    BlockState fence = ox == 0 && oz == -2 ? Blocks.DARK_OAK_FENCE_GATE.defaultBlockState() : Blocks.DARK_OAK_FENCE.defaultBlockState();
                    // The fences join up when the chunk finishes generating.
                    level.setBlock(at, fence, 2);
                    level.getChunk(at).markPosForPostprocessing(at);
                }
            }
        }
        set(level, box, middle.offset(1, 1, 1), Blocks.HAY_BLOCK);
        EntityType<? extends net.minecraft.world.entity.Mob> animal = switch ((layout.variant() + kind) % 3) {
            case 0 -> ModEntities.MOONCALF.get();
            case 1 -> ModEntities.EMBER_BOAR.get();
            default -> ModEntities.GLIMMERFOWL.get();
        };
        for (BlockPos at : new BlockPos[] {middle.offset(-1, 1, 0), middle.offset(0, 1, 1)}) {
            if (inChunk(box, at.getX(), at.getZ())) {
                spawn(level, animal, at);
            }
        }
    }

    private static void spawn(WorldGenLevel level, EntityType<? extends net.minecraft.world.entity.Mob> type, BlockPos pos) {
        net.minecraft.world.entity.Mob mob = type.create(level.getLevel());
        if (mob != null) {
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
            mob.setPersistenceRequired();
            level.addFreshEntity(mob);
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
        set(level, box, at.offset(0, 1, 0), kind % 2 == 0 ? Blocks.BARREL : Blocks.COMPOSTER);
        set(level, box, at.offset(0, 1, 1), kind % 2 == 0 ? Blocks.LOOM : Blocks.FLETCHING_TABLE);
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
