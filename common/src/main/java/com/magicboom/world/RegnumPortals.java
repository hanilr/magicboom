package com.magicboom.world;

import com.magicboom.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Reads Regnum portal frames from a world ({@code docs/world.md} section 3), turning blocks into
 * the {@link PortalFrame.Cell} kinds the frame rules work with.
 */
public final class RegnumPortals {
    private RegnumPortals() {
    }

    public static PortalFrame.Cell cell(BlockState state) {
        if (state.is(Blocks.CRYING_OBSIDIAN)) {
            return PortalFrame.Cell.CORNER;
        }
        if (state.is(Blocks.POLISHED_BLACKSTONE)) {
            return PortalFrame.Cell.EDGE;
        }
        if (state.isAir() || state.is(ModBlocks.MAGIC_LIGHT.get()) || state.is(ModBlocks.REGNUM_PORTAL.get())) {
            return PortalFrame.Cell.EMPTY;
        }
        return PortalFrame.Cell.OTHER;
    }

    public static PortalFrame.Cell cell(BlockGetter level, BlockPos pos) {
        return cell(level.getBlockState(pos));
    }
}
