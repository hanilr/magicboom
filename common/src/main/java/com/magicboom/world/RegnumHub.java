package com.magicboom.world;

import com.magicboom.MagicBoom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import com.magicboom.entity.ModEntities;
import com.magicboom.npc.IslandGuardianEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The Regnum Arcanum's hub island ({@code docs/world.md} section 4): a plaza at fixed coordinates
 * with the arrival point, the return gate, the launch pads, and the Island Guardian. It is placed
 * from the {@code magicboom:regnum_hub} template the first time anyone travels to the Regnum, and
 * remembered in the Regnum's own saved data with a version, so it is placed once and what is new
 * since an older hub's version is added when the server starts: a hub older than version 2 is
 * placed again over itself, the schools' islands, towers, and bridges ({@link SchoolSites}) come
 * with version 3, the arenas ({@link com.magicboom.arena.ArenaService}) and the tower vaults with
 * version 4, and the Ignis school, its bridge, and its arena with version 5.
 *
 * <p>The template positions match {@code tools/structures.py}; a GameTest checks them.
 */
public final class RegnumHub {
    public static final ResourceKey<Level> REGNUM = ResourceKey.create(Registries.DIMENSION, MagicBoom.id("regnum"));
    public static final ResourceLocation TEMPLATE = MagicBoom.id("regnum_hub");

    /** The plaza's middle floor block, in the world. */
    public static final BlockPos CENTER = new BlockPos(0, 100, 0);
    /** The same block in template coordinates. */
    static final BlockPos TEMPLATE_CENTER = new BlockPos(16, 6, 16);
    /** Where the template's 0, 0, 0 goes. */
    public static final BlockPos ORIGIN = CENTER.subtract(TEMPLATE_CENTER);
    /** Where arriving players stand: on the plaza's middle block. */
    public static final BlockPos ARRIVAL = CENTER.above();
    /** The return gate's frame, north of the arrival point. */
    public static final PortalFrame.Frame GATE = new PortalFrame.Frame(ORIGIN.offset(14, 6, 8), Direction.Axis.X);

    private static final String FILE_ID = "magicboom_regnum";
    /**
     * Version 1: plaza and gate (M6a). Version 2: launch pads and the Island Guardian (M6b).
     * Version 3: the Arcanum island, tower, master, and bridge (M7b). Version 4: the Arcanum arena,
     * its bridge, and the vault in the tower's basement (M7c). Version 5: the Ignis island, tower,
     * bridge, and arena (M8).
     */
    public static final int CURRENT_VERSION = 11;
    /** The first version with the schools; a hub older than this gets them whole. */
    private static final int SCHOOLS_VERSION = 3;
    /** The first version with the arenas and the vaults; a hub older than this gets them. */
    private static final int ARENAS_VERSION = 4;
    /** The first version with the Ignis corner: its school, bridge, and arena. */
    private static final int IGNIS_VERSION = 5;
    /** The first version with the Terra corner: its school, bridge, and arena. */
    private static final int TERRA_VERSION = 6;
    /** The first version with the Aer corner: its school, bridge, and arena. */
    private static final int AER_VERSION = 7;
    /** The first version with the Lumen corner: its school, bridge, and arena. */
    private static final int LUMEN_VERSION = 8;
    /** The first version with the Umbra corner: its school, bridge, and arena. */
    private static final int UMBRA_VERSION = 9;
    /** The first version with the forbidden district island. */
    private static final int DISTRICT_VERSION = 10;

    /** The first version with no launch pads and the paths filled in up to the bridges. */
    private static final int PATHS_VERSION = 11;
    /** The first version with the launch pads; a hub older than this is placed again. */
    private static final int PADS_VERSION = 2;
    public static final String GUARDIAN_MARKER = "magicboom:island_guardian";

    private RegnumHub() {
    }

    /**
     * Places the hub unless it already stands, and returns the arrival point.
     */
    public static BlockPos ensurePlaced(ServerLevel regnum) {
        HubData data = regnum.getDataStorage().computeIfAbsent(HubData.FACTORY, FILE_ID);
        if (data.version < CURRENT_VERSION) {
            // Only what is new since the stored version is placed, so a version 2 hub is not
            // placed over itself again just to add the school.
            if (data.version < PADS_VERSION) {
                place(regnum);
            }
            // A version 3 tower only lacks its vault; an older hub gets the whole school, vault
            // included.
            if (data.version < SCHOOLS_VERSION) {
                SchoolSites.place(regnum, SchoolSite.ARCANUM);
            } else if (data.version < ARENAS_VERSION) {
                SchoolSites.placeVault(regnum, SchoolSite.ARCANUM);
            }
            // The Arcanum arena came with version 4; a version 4 hub already has it, so placing it
            // again would only overwrite the arena.
            if (data.version < ARENAS_VERSION) {
                com.magicboom.arena.ArenaService.place(regnum, com.magicboom.arena.ArenaSite.ARCANUM);
            }
            if (needsIgnisCorner(data.version)) {
                SchoolSites.place(regnum, SchoolSite.IGNIS);
                com.magicboom.arena.ArenaService.place(regnum, com.magicboom.arena.ArenaSite.IGNIS);
            }
            if (needsTerraCorner(data.version)) {
                SchoolSites.place(regnum, SchoolSite.TERRA);
                com.magicboom.arena.ArenaService.place(regnum, com.magicboom.arena.ArenaSite.TERRA);
            }
            if (needsAerCorner(data.version)) {
                SchoolSites.place(regnum, SchoolSite.AER);
                com.magicboom.arena.ArenaService.place(regnum, com.magicboom.arena.ArenaSite.AER);
            }
            if (needsLumenCorner(data.version)) {
                SchoolSites.place(regnum, SchoolSite.LUMEN);
                com.magicboom.arena.ArenaService.place(regnum, com.magicboom.arena.ArenaSite.LUMEN);
            }
            if (needsUmbraCorner(data.version)) {
                SchoolSites.place(regnum, SchoolSite.UMBRA);
                com.magicboom.arena.ArenaService.place(regnum, com.magicboom.arena.ArenaSite.UMBRA);
            }
            if (needsDistrict(data.version)) {
                ForbiddenDistrict.placeIsland(regnum);
            }
            if (data.version < PATHS_VERSION) {
                joinPathsToBridges(regnum);
            }
            data.version = CURRENT_VERSION;
            data.setDirty();
        }
        return ARRIVAL;
    }

    /**
     * Brings a hub placed by an older version up to date; a Regnum nobody has visited is left
     * alone. Runs when the server starts.
     */
    public static void upgrade(ServerLevel regnum) {
        HubData data = regnum.getDataStorage().computeIfAbsent(HubData.FACTORY, FILE_ID);
        if (data.version > 0 && data.version < CURRENT_VERSION) {
            ensurePlaced(regnum);
        }
    }

    /** The school colors of the hub's paths, in path order (see {@code PATH_COLORS} in tools/structures.py). */
    private static final String[] PATH_COLORS = {"red", "green", "yellow", "white", "purple", "black"};

    /**
     * Replaces the launch pads with path and fills the gap between each path's end and its bridge
     * (owner decision, 2026-12-06). Only air and pads are replaced, so a bridge is left alone.
     */
    static void joinPathsToBridges(ServerLevel regnum) {
        for (int i = 0; i < PATH_COLORS.length; i++) {
            double angle = Math.toRadians(30 + 60 * i);
            double dx = Math.sin(angle);
            double dz = -Math.cos(angle);
            var path = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .get(ResourceLocation.withDefaultNamespace(PATH_COLORS[i] + "_concrete")).defaultBlockState();
            for (int step = 11; step <= 20; step++) {
                for (int side = -1; side <= 1; side++) {
                    BlockPos pos = CENTER.offset((int) Math.round(dx * step + dz * side), 0, (int) Math.round(dz * step - dx * side));
                    var state = regnum.getBlockState(pos);
                    if (state.isAir() || state.is(com.magicboom.block.ModBlocks.LAUNCH_PAD.get())) {
                        regnum.setBlock(pos, path, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static void place(ServerLevel regnum) {
        StructureTemplate template = regnum.getStructureManager().getOrCreate(TEMPLATE);
        StructurePlaceSettings settings = new StructurePlaceSettings();
        template.placeInWorld(regnum, ORIGIN, ORIGIN, settings, regnum.getRandom(), Block.UPDATE_CLIENTS);
        // Placing a template outside world generation leaves its data markers as structure blocks.
        for (StructureTemplate.StructureBlockInfo marker : template.filterBlocks(ORIGIN, settings, Blocks.STRUCTURE_BLOCK)) {
            regnum.setBlock(marker.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (marker.nbt() != null && GUARDIAN_MARKER.equals(marker.nbt().getString("metadata"))) {
                spawnGuardian(regnum, marker.pos());
            }
        }
    }

    // The hub version is what keeps this to one Guardian (he is only placed on the way to version
    // 2). This look around is a safety net only: the hub's entities may not be loaded yet.
    private static void spawnGuardian(ServerLevel regnum, BlockPos pos) {
        if (!regnum.getEntitiesOfClass(IslandGuardianEntity.class, new AABB(pos).inflate(8.0)).isEmpty()) {
            return;
        }
        IslandGuardianEntity guardian = ModEntities.ISLAND_GUARDIAN.get().create(regnum);
        if (guardian == null) {
            return;
        }
        // He faces the arrival point.
        guardian.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 90.0F, 0.0F);
        guardian.setYHeadRot(90.0F);
        regnum.addFreshEntity(guardian);
    }

    /**
     * Whether the hub has been placed in this Regnum.
     */
    /**
     * The hub version stored in a saved tag. M6a saves have only {@code hub_placed}: version 1.
     */
    public static int versionOf(CompoundTag tag) {
        return tag.contains("hub_version") ? tag.getInt("hub_version") : (tag.getBoolean("hub_placed") ? 1 : 0);
    }

    public static boolean isPlaced(ServerLevel regnum) {
        return regnum.getDataStorage().computeIfAbsent(HubData.FACTORY, FILE_ID).version > 0;
    }

    /**
     * Whether a hub stored at this version still needs the Ignis corner (its school, bridge, and
     * arena, version 5). A fresh Regnum reads as version 0 and needs it as well.
     */
    public static boolean needsIgnisCorner(int version) {
        return version < IGNIS_VERSION;
    }

    /**
     * Whether a hub stored at this version still needs the Terra corner (its school, bridge, and
     * arena, version 6). A fresh Regnum reads as version 0 and needs it as well.
     */
    public static boolean needsTerraCorner(int version) {
        return version < TERRA_VERSION;
    }

    /**
     * Whether a hub stored at this version still needs the Aer corner (its school, bridge, and
     * arena, version 7). A fresh Regnum reads as version 0 and needs it as well.
     */
    public static boolean needsAerCorner(int version) {
        return version < AER_VERSION;
    }

    /**
     * Whether a hub stored at this version still needs the Lumen corner (its school, bridge, and
     * arena, version 8). A fresh Regnum reads as version 0 and needs it as well.
     */
    public static boolean needsLumenCorner(int version) {
        return version < LUMEN_VERSION;
    }

    /**
     * Whether a hub stored at this version still needs the Umbra corner (its school, bridge, and
     * arena, version 9). A fresh Regnum reads as version 0 and needs it as well.
     */
    public static boolean needsUmbraCorner(int version) {
        return version < UMBRA_VERSION;
    }

    /** Whether a hub stored at this version still needs the forbidden district island (version 10). */
    public static boolean needsDistrict(int version) {
        return version < DISTRICT_VERSION;
    }

    private static final class HubData extends SavedData {
        // No vanilla data fixer fits this file (see PlayerDataStore).
        static final SavedData.Factory<HubData> FACTORY = new SavedData.Factory<>(HubData::new, HubData::load, (DataFixTypes) null);

        // 0 until the hub is first placed.
        int version;

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("hub_placed", version > 0);
            tag.putInt("hub_version", version);
            return tag;
        }

        static HubData load(CompoundTag tag, HolderLookup.Provider registries) {
            HubData data = new HubData();
            data.version = versionOf(tag);
            return data;
        }
    }
}
