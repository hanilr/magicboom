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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The Regnum Arcanum's hub island ({@code docs/world.md} section 4): a plaza at fixed coordinates
 * with the arrival point and the return gate. It is placed from the {@code magicboom:regnum_hub}
 * template the first time anyone travels to the Regnum, and remembered in the Regnum's own saved
 * data so it is placed only once.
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

    private RegnumHub() {
    }

    /**
     * Places the hub unless it already stands, and returns the arrival point.
     */
    public static BlockPos ensurePlaced(ServerLevel regnum) {
        HubData data = regnum.getDataStorage().computeIfAbsent(HubData.FACTORY, FILE_ID);
        if (!data.placed) {
            StructureTemplate template = regnum.getStructureManager().getOrCreate(TEMPLATE);
            template.placeInWorld(regnum, ORIGIN, ORIGIN, new StructurePlaceSettings(), regnum.getRandom(), Block.UPDATE_CLIENTS);
            data.placed = true;
            data.setDirty();
        }
        return ARRIVAL;
    }

    /**
     * Whether the hub has been placed in this Regnum.
     */
    public static boolean isPlaced(ServerLevel regnum) {
        return regnum.getDataStorage().computeIfAbsent(HubData.FACTORY, FILE_ID).placed;
    }

    private static final class HubData extends SavedData {
        // No vanilla data fixer fits this file (see PlayerDataStore).
        static final SavedData.Factory<HubData> FACTORY = new SavedData.Factory<>(HubData::new, HubData::load, (DataFixTypes) null);

        boolean placed;

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putBoolean("hub_placed", placed);
            return tag;
        }

        static HubData load(CompoundTag tag, HolderLookup.Provider registries) {
            HubData data = new HubData();
            data.placed = tag.getBoolean("hub_placed");
            return data;
        }
    }
}
