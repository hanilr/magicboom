package com.magicboom.block;

import com.magicboom.arena.ArenaService;
import com.magicboom.arena.ArenaSite;
import com.magicboom.spell.SpellSchool;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A rift pad, the Arcanum arena's hazard from the boss's second phase ({@code docs/combat.md}
 * section 1): a player stepping on it is thrown to a random spot on the arena floor.
 */
public class ArenaRiftBlock extends Block {
    public ArenaRiftBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof ServerPlayer player && !player.isSpectator()) {
            for (SpellSchool school : SpellSchool.values()) {
                ArenaSite.of(school).filter(site -> site.protects(pos)).ifPresent(site -> ArenaService.rift(player, site));
            }
        }
        super.stepOn(level, pos, state, entity);
    }
}
