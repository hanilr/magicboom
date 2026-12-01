package com.magicboom.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.BiConsumer;

/**
 * The arena altar ({@code docs/combat.md} section 1; M7c design): a right-click asks the arena
 * service to start a fight. The handler is installed by {@code ArenaService.init}.
 */
public class ArenaAltarBlock extends Block {
    /** What a right-click does; set by the arena service. */
    public static BiConsumer<ServerPlayer, BlockPos> useHandler = (player, pos) -> { };

    public ArenaAltarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            useHandler.accept(serverPlayer, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
