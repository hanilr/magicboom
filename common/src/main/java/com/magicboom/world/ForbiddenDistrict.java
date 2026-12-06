package com.magicboom.world;

import com.magicboom.MagicBoom;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * The hidden forbidden district ({@code docs/world.md} section 6): a small island east of the Umbra
 * school with the dark altar. The island stands from hub version 10, but the bridge to it is only
 * laid when a player has mastered Umbra and the Master of Ash has revealed it.
 */
public final class ForbiddenDistrict {
    public static final BlockPos CENTER = new BlockPos(-1040, 100, -600);
    public static final int RADIUS = 10;
    public static final ResourceLocation ISLAND = MagicBoom.id("forbidden_district");
    public static final ResourceLocation BRIDGE = MagicBoom.id("bridge_district");
    /** The island template's floor block (its middle). */
    public static final BlockPos TEMPLATE_CENTER = new BlockPos(10, 6, 10);
    /** The bridge's first block and length: from the Umbra school's east rim to the district's west rim. */
    public static final BlockPos BRIDGE_ORIGIN = new BlockPos(-1077, 100, -602);
    public static final int BRIDGE_LENGTH = 27;

    private ForbiddenDistrict() {
    }

    public static BlockPos islandOrigin() {
        return CENTER.subtract(TEMPLATE_CENTER);
    }

    public static void placeIsland(ServerLevel regnum) {
        place(regnum, ISLAND, islandOrigin());
    }

    /** Whether the bridge to the district stands (its middle deck block is not air). */
    public static boolean revealed(ServerLevel regnum) {
        return !regnum.getBlockState(BRIDGE_ORIGIN.offset(BRIDGE_LENGTH / 2, 0, 2)).isAir();
    }

    /** Lays the bridge if it is not there yet. Returns whether it was laid just now. */
    public static boolean reveal(ServerLevel regnum) {
        if (revealed(regnum)) {
            return false;
        }
        place(regnum, BRIDGE, BRIDGE_ORIGIN);
        return true;
    }

    /** Whether a block belongs to the district: its island or its bridge. */
    public static boolean protects(BlockPos pos) {
        double dx = pos.getX() + 0.5 - CENTER.getX();
        double dz = pos.getZ() + 0.5 - CENTER.getZ();
        int y = pos.getY();
        boolean island = Math.sqrt(dx * dx + dz * dz) <= RADIUS + 1 && y >= CENTER.getY() - 8 && y <= CENTER.getY() + 8;
        boolean bridge = pos.getX() >= BRIDGE_ORIGIN.getX() && pos.getX() < BRIDGE_ORIGIN.getX() + BRIDGE_LENGTH
                && pos.getZ() >= BRIDGE_ORIGIN.getZ() && pos.getZ() < BRIDGE_ORIGIN.getZ() + 5
                && y >= BRIDGE_ORIGIN.getY() && y <= BRIDGE_ORIGIN.getY() + 2;
        return island || bridge;
    }

    private static void place(ServerLevel regnum, ResourceLocation id, BlockPos origin) {
        StructureTemplate template = regnum.getStructureManager().getOrCreate(id);
        template.placeInWorld(regnum, origin, origin, new StructurePlaceSettings(), regnum.getRandom(), Block.UPDATE_CLIENTS);
    }
}
