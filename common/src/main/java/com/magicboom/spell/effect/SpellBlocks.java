package com.magicboom.spell.effect;

import com.magicboom.arena.ArenaSite;
import com.magicboom.config.ServerConfigLoader;
import com.magicboom.world.BlockPermissions;
import com.magicboom.world.RegnumHub;
import com.magicboom.world.SchoolSite;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * What a spell may break ({@code docs/balance.md} section 6): only when the server config
 * {@code spell_block_damage} is true, never an unbreakable block, never a block entity, never a
 * block of a Regnum structure (a school site, its bridge, or an arena), and only through
 * {@link BlockPermissions}, so adventure mode, spawn protection, and claim mods are respected.
 * Shared by {@code meteor} and, later, {@code unmake}.
 */
public final class SpellBlocks {
    /** How far below the impact the meteor's shallow dome reaches, in blocks. */
    public static final int DOME_DEPTH = 2;

    private SpellBlocks() {
    }

    /**
     * The blocks of a shallow dome around the impact: every position within {@code radius}
     * horizontally, from the impact block down to {@code depth} below it, inside an ellipsoid whose
     * vertical half-axis is {@code depth}. Pure, so the volume can be unit tested.
     */
    public static List<BlockPos> dome(BlockPos impact, double radius, int depth) {
        List<BlockPos> blocks = new ArrayList<>();
        int horizontal = (int) Math.ceil(radius);
        for (int dx = -horizontal; dx <= horizontal; dx++) {
            for (int dz = -horizontal; dz <= horizontal; dz++) {
                double flat = dx * dx + dz * dz;
                if (flat > radius * radius) {
                    continue;
                }
                for (int dy = 0; dy >= -depth; dy--) {
                    double vertical = (double) (dy * dy) / (double) (depth * depth);
                    if (flat / (radius * radius) + vertical <= 1.0) {
                        blocks.add(impact.offset(dx, dy, dz));
                    }
                }
            }
        }
        return blocks;
    }

    /**
     * Breaks the dome below the impact if the server allows it, and returns how many blocks broke.
     */
    public static int breakDome(ServerPlayer caster, BlockPos impact, double radius, int depth) {
        if (!ServerConfigLoader.get().spellBlockDamage()) {
            return 0;
        }
        int broken = 0;
        for (BlockPos pos : dome(impact, radius, depth)) {
            if (mayBreak(caster, pos)) {
                // No drops, also not from torches or flowers that lose their support.
                caster.serverLevel().setBlock(pos, caster.serverLevel().getFluidState(pos).createLegacyBlock(),
                        net.minecraft.world.level.block.Block.UPDATE_ALL | net.minecraft.world.level.block.Block.UPDATE_SUPPRESS_DROPS);
                broken++;
            }
        }
        return broken;
    }

    /**
     * Whether this spell cast may break the block.
     */
    public static boolean mayBreak(ServerPlayer caster, BlockPos pos) {
        BlockState state = caster.serverLevel().getBlockState(pos);
        if (state.isAir() || state.hasBlockEntity()) {
            return false;
        }
        // Bedrock, barriers, and other blocks with no breaking time.
        if (state.getDestroySpeed(caster.serverLevel(), pos) < 0.0F) {
            return false;
        }
        if (caster.serverLevel().dimension().equals(RegnumHub.REGNUM) && inStructure(pos)) {
            return false;
        }
        return BlockPermissions.mayBreak(caster, pos);
    }

    /**
     * Whether the block belongs to a Regnum structure that spells must leave alone.
     */
    private static boolean inStructure(BlockPos pos) {
        if (com.magicboom.world.ForbiddenDistrict.protects(pos)) {
            return true;
        }
        for (SpellSchool school : SpellSchool.values()) {
            if (SchoolSite.of(school).map(site -> site.protects(pos)).orElse(false)) {
                return true;
            }
            if (ArenaSite.of(school).map(site -> site.protects(pos)).orElse(false)) {
                return true;
            }
        }
        return false;
    }
}
