package com.magicboom.block;

import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellFx;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Comparator;
import java.util.Locale;

/**
 * A block that casts on its own while it has redstone power, every two seconds. Right-click turns it
 * between striking nearby monsters, warding nearby players, speeding nearby crops and lighting dark
 * spots. It has its own
 * four effects instead of the spells, which all need a player as caster; it never harms players.
 */
public class SpellPylonBlock extends Block {
    public enum Mode implements StringRepresentable {
        SENTINEL, WARD, BLOOM, LIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final MapCodec<SpellPylonBlock> CODEC = simpleCodec(SpellPylonBlock::new);
    public static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);
    private static final int INTERVAL = com.magicboom.config.Balance.i("SpellPylonBlock.INTERVAL", 40);
    private static final double STRIKE_RANGE = com.magicboom.config.Balance.d("SpellPylonBlock.STRIKE_RANGE", 10.0);
    private static final float STRIKE_DAMAGE = com.magicboom.config.Balance.f("SpellPylonBlock.STRIKE_DAMAGE", 3.0F);
    private static final double WARD_RANGE = com.magicboom.config.Balance.d("SpellPylonBlock.WARD_RANGE", 6.0);
    private static final int BLOOM_RANGE = com.magicboom.config.Balance.i("SpellPylonBlock.BLOOM_RANGE", 4);
    private static final int LIGHT_RANGE = com.magicboom.config.Balance.i("SpellPylonBlock.LIGHT_RANGE", 8);
    private static final int LIGHT_TICKS = com.magicboom.config.Balance.i("SpellPylonBlock.LIGHT_TICKS", 600);
    private static final int DARK = 8;

    public SpellPylonBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MODE, Mode.SENTINEL));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MODE);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            BlockState next = state.cycle(MODE);
            level.setBlock(pos, next, Block.UPDATE_ALL);
            player.displayClientMessage(Component.translatable("message.magicboom.pylon." + next.getValue(MODE).getSerializedName()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        wake(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        wake(level, pos);
    }

    private void wake(Level level, BlockPos pos) {
        if (!level.isClientSide() && level.hasNeighborSignal(pos) && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, INTERVAL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.hasNeighborSignal(pos)) {
            return;
        }
        switch (state.getValue(MODE)) {
            case SENTINEL -> level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(STRIKE_RANGE),
                            entity -> entity instanceof Enemy && entity.isAlive())
                    .stream()
                    .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(pos.getCenter())))
                    .ifPresent(target -> {
                        target.hurt(level.damageSources().magic(), STRIKE_DAMAGE);
                        SpellFx.impact(level, MagicBoom.id("bolt_light"), target.getBoundingBox().getCenter(), target);
                    });
            case WARD -> level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(WARD_RANGE))
                    .forEach(player -> player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, INTERVAL * 2, 0, true, false, true)));
            case BLOOM -> {
                BlockPos at = pos.offset(random.nextInt(BLOOM_RANGE * 2 + 1) - BLOOM_RANGE, random.nextInt(3) - 1,
                        random.nextInt(BLOOM_RANGE * 2 + 1) - BLOOM_RANGE);
                BlockState crop = level.getBlockState(at);
                if (crop.getBlock() instanceof CropBlock block && !block.isMaxAge(crop)) {
                    block.performBonemeal(level, random, at, crop);
                    SpellFx.impact(level, MagicBoom.id("bolt_venom"), at.getCenter(), null);
                }
            }
            case LIGHT -> BlockPos.findClosestMatch(pos, LIGHT_RANGE, 2, at -> level.isEmptyBlock(at)
                            && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)
                            && level.getBrightness(LightLayer.BLOCK, at) < DARK)
                    .ifPresent(at -> {
                        level.setBlock(at, ModBlocks.MAGIC_LIGHT.get().defaultBlockState(), Block.UPDATE_ALL);
                        level.scheduleTick(at, ModBlocks.MAGIC_LIGHT.get(), LIGHT_TICKS);
                    });
        }
        level.scheduleTick(pos, this, INTERVAL);
    }
}
