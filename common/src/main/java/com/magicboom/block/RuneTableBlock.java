package com.magicboom.block;

import com.magicboom.rune.RuneService;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The rune table: right-click to set runes into learned spells. */
public class RuneTableBlock extends Block {
    public static final MapCodec<RuneTableBlock> CODEC = simpleCodec(RuneTableBlock::new);

    public RuneTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            RuneService.open(server, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
