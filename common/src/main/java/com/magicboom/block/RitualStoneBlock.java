package com.magicboom.block;

import com.magicboom.MagicBoom;
import com.magicboom.mana.ManaService;
import com.magicboom.spell.SpellFx;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The heart of a ritual circle: eight candles two blocks around it, a catalyst in the hand and
 * mana. A feather turns the weather, a clock turns day to night and back, a block of bone ripens the
 * crops around, an ender pearl makes this the place Revoca returns to. Weather and time obey the
 * server's own weather and daylight game rules.
 */
public class RitualStoneBlock extends Block {
    public static final MapCodec<RitualStoneBlock> CODEC = simpleCodec(RitualStoneBlock::new);
    private static final int GROWTH_RADIUS = 8;
    private static final int[][] CANDLES = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {2, -2}, {-2, 2}, {-2, -2}};

    public RitualStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (cost(stack) == 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (player instanceof ServerPlayer caster) {
            String problem = perform(caster, pos, stack);
            if (problem != null) {
                caster.displayClientMessage(Component.translatable("message.magicboom.ritual." + problem), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    private static int cost(ItemStack catalyst) {
        if (catalyst.is(Items.FEATHER)) {
            return 6;
        }
        if (catalyst.is(Items.CLOCK)) {
            return 8;
        }
        if (catalyst.is(Items.BONE_BLOCK)) {
            return 5;
        }
        return catalyst.is(Items.ENDER_PEARL) ? 4 : 0;
    }

    /** Runs the ritual the catalyst names. Returns why it did not happen, or null when it did. */
    public static String perform(ServerPlayer player, BlockPos stone, ItemStack catalyst) {
        ServerLevel level = player.serverLevel();
        for (int[] at : CANDLES) {
            if (!level.getBlockState(stone.offset(at[0], 0, at[1])).is(BlockTags.CANDLES)) {
                return "circle";
            }
        }
        boolean weather = catalyst.is(Items.FEATHER);
        boolean time = catalyst.is(Items.CLOCK);
        if ((weather && (!level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE) || !level.dimensionType().hasSkyLight()))
                || (time && !level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT))) {
            return "forbidden";
        }
        if (!ManaService.spend(player, cost(catalyst))) {
            return "mana";
        }
        if (weather) {
            boolean raining = level.isRaining();
            level.setWeatherParameters(raining ? 12000 : 0, raining ? 0 : 12000, !raining, false);
        } else if (time) {
            long now = level.getDayTime();
            long wanted = now % 24000L < 12000L ? 13000L : 0L;
            level.setDayTime(now + Math.floorMod(wanted - now, 24000L));
        } else if (catalyst.is(Items.BONE_BLOCK)) {
            for (BlockPos at : BlockPos.betweenClosed(stone.offset(-GROWTH_RADIUS, -1, -GROWTH_RADIUS),
                    stone.offset(GROWTH_RADIUS, 1, GROWTH_RADIUS))) {
                if (level.getBlockState(at).getBlock() instanceof CropBlock crop) {
                    level.setBlock(at, crop.getStateForAge(crop.getMaxAge()), Block.UPDATE_ALL);
                }
            }
        } else {
            player.setRespawnPosition(level.dimension(), stone.above(), player.getYRot(), true, true);
        }
        // A clock is the key to the hours, not their price.
        if (!time && !player.hasInfiniteMaterials()) {
            catalyst.shrink(1);
        }
        for (int[] at : CANDLES) {
            SpellFx.impact(level, MagicBoom.id("bolt_arcane"), stone.offset(at[0], 0, at[1]).getCenter(), null);
        }
        level.playSound(null, stone, SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.BLOCKS, 1.0F, 1.0F);
        return null;
    }
}
