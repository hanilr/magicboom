package com.magicboom.block;

import com.magicboom.menu.WandCraftingMenu;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * {@code wand_crafting_table} ({@code docs/systems.md} section 1). Right-click opens the
 * three-slot wand menu; like the vanilla crafting table it stores nothing.
 */
public class WandCraftingTableBlock extends Block {
    public static final MapCodec<WandCraftingTableBlock> CODEC = simpleCodec(WandCraftingTableBlock::new);
    private static final Component TITLE = Component.translatable("block.magicboom.wand_crafting_table");

    public WandCraftingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        player.openMenu(state.getMenuProvider(level, pos));
        return InteractionResult.CONSUME;
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new WandCraftingMenu(id, inventory, ContainerLevelAccess.create(level, pos)), TITLE);
    }
}
