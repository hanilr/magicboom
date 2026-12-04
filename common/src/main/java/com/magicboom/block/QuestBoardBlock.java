package com.magicboom.block;

import com.magicboom.quest.MasterService;
import com.magicboom.spell.SpellSchool;
import com.magicboom.world.SchoolSite;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The quest board in a master's chamber ({@code docs/registry.md} section 2): a right-click shows
 * the player's progress in that school's quests. A board outside a tower reports the Arcanum
 * quests, the fallback school.
 */
public final class QuestBoardBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<QuestBoardBlock> CODEC = simpleCodec(QuestBoardBlock::new);

    public QuestBoardBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(MasterService.report(serverPlayer, schoolAt(pos)));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The school whose tower holds the board, or Arcanum for a board outside every tower. */
    public static SpellSchool schoolAt(BlockPos pos) {
        for (SpellSchool school : SpellSchool.values()) {
            if (SchoolSite.of(school).filter(site -> site.inTower(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)).isPresent()) {
                return school;
            }
        }
        return SpellSchool.ARCANUM;
    }
}
