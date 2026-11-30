package com.magicboom.world;

import com.magicboom.block.ModBlocks;
import com.magicboom.block.RegnumPortalBlock;
import com.magicboom.npc.KeeperDialogue;
import com.magicboom.particle.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * Regnum portal frames in a world ({@code docs/world.md} section 3): reading blocks as the
 * {@link PortalFrame.Cell} kinds the frame rules work with, and opening a shrine's frame.
 */
public final class RegnumPortals {
    private RegnumPortals() {
    }

    /**
     * Opens a shrine portal when {@code inside} is an interior cell of a registered shrine's
     * complete, empty frame in the overworld: the interior fills with {@code regnum_portal} and the
     * shrine is marked open. Returns whether it opened; a frame that is already open, a
     * player-built frame, or a broken one does not.
     */
    public static boolean tryOpen(ServerLevel level, BlockPos inside) {
        if (level.dimension() != Level.OVERWORLD) {
            return false;
        }
        ShrineRegistry registry = ShrineRegistry.get(level.getServer());
        // Most casts are nowhere near a shrine; skip the frame search then.
        boolean nearShrinePortal = registry.all().stream().anyMatch(record -> !record.collapsed()
                && record.portal() != KeeperDialogue.Portal.NONE && record.portalFrame().at(2, 2).closerThan(inside, 4.0));
        if (!nearShrinePortal) {
            return false;
        }
        Optional<PortalFrame.Frame> found = PortalFrame.find(inside, pos -> cell(level, pos));
        if (found.isEmpty()) {
            return false;
        }
        PortalFrame.Frame frame = found.get();
        Optional<ShrineRecord> shrine = registry.findByFrame(frame);
        // The Keeper must have built it: a frame a player put on the spot before that stays inert.
        if (shrine.isEmpty() || shrine.get().portal() == KeeperDialogue.Portal.NONE || frame.interior().stream().allMatch(pos -> level.getBlockState(pos).is(ModBlocks.REGNUM_PORTAL.get()))) {
            return false;
        }
        fill(level, frame);
        registry.update(shrine.get().withPortal(KeeperDialogue.Portal.OPEN));
        BlockPos middle = frame.at(2, 2);
        level.playSound(null, middle, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.6F, 1.4F);
        level.sendParticles(ModParticles.ARCANE.get(), middle.getX() + 0.5, middle.getY() + 0.5, middle.getZ() + 0.5,
                40, 1.0, 1.5, 1.0, 0.05);
        return true;
    }

    /**
     * Fills a frame's interior with the portal surface. The neighbor checks are skipped while
     * filling (the frame is known to be whole), so the cells do not clear each other.
     */
    public static void fill(ServerLevel level, PortalFrame.Frame frame) {
        BlockState surface = ModBlocks.REGNUM_PORTAL.get().defaultBlockState().setValue(RegnumPortalBlock.AXIS, frame.axis());
        for (BlockPos cell : frame.interior()) {
            level.setBlock(cell, surface, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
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
