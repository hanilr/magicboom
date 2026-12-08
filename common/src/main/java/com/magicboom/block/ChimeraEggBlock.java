package com.magicboom.block;

import com.magicboom.entity.ModEntities;
import com.magicboom.entity.PrimordialChimera;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * The Primordial Chimera's egg. Like the Ender Dragon's return: set an end crystal three blocks to each
 * of its four sides, the crystals beam into the egg, and after ten seconds the chimera lives again.
 */
public class ChimeraEggBlock extends net.minecraft.world.level.block.FallingBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 20);
    private static final int STEP_TICKS = 10;
    private static final int REACH = 3;
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 16, 14);

    public ChimeraEggBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    public static final com.mojang.serialization.MapCodec<ChimeraEggBlock> CODEC = simpleCodec(ChimeraEggBlock::new);

    @Override
    protected com.mojang.serialization.MapCodec<ChimeraEggBlock> codec() {
        return CODEC;
    }

    /** Taking it by hand does not work, it only burns the hand. */
    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (!level.isClientSide) {
            player.igniteForSeconds(3.0F);
            player.hurt(level.damageSources().hotFloor(), 2.0F);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.8F, 1.4F);
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        level.scheduleTick(pos, this, STEP_TICKS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isFree(level.getBlockState(pos.below())) && pos.getY() >= level.getMinBuildHeight()) {
            net.minecraft.world.entity.item.FallingBlockEntity.fall(level, pos, state.setValue(STAGE, 0));
            return;
        }
        List<EndCrystal> crystals = crystals(level, pos);
        int stage = state.getValue(STAGE);
        if (crystals.size() < 4 || level.getDifficulty() == Difficulty.PEACEFUL) {
            if (stage > 0) {
                crystals.forEach(crystal -> crystal.setBeamTarget(null));
                level.setBlock(pos, state.setValue(STAGE, 0), UPDATE_CLIENTS);
            }
            level.scheduleTick(pos, this, STEP_TICKS);
            return;
        }
        if (stage < 20) {
            stage++;
            level.setBlock(pos, state.setValue(STAGE, stage), UPDATE_CLIENTS);
            crystals.forEach(crystal -> crystal.setBeamTarget(pos));
            Vec3 heart = pos.getCenter();
            level.sendParticles(ParticleTypes.DRAGON_BREATH, heart.x, heart.y, heart.z, stage * 4, 0.4, 0.8, 0.4, 0.05);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, heart.x, heart.y + stage * 0.2, heart.z, 20, 1.5, 0.3, 1.5, 0.02);
            level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 3.0F, 0.5F + stage * 0.06F);
            if (stage % 5 == 0) {
                lightning(level, crystals.get(stage / 5 - 1).position());
                level.playSound(null, pos, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4.0F, 0.5F);
            }
            level.scheduleTick(pos, this, STEP_TICKS);
        } else {
            hatch(level, pos, crystals);
        }
    }

    private void hatch(ServerLevel level, BlockPos pos, List<EndCrystal> crystals) {
        PrimordialChimera chimera = ModEntities.PRIMORDIAL_CHIMERA.get().create(level);
        if (chimera == null) {
            return;
        }
        for (EndCrystal crystal : crystals) {
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, crystal.getX(), crystal.getY() + 1, crystal.getZ(), 1, 0, 0, 0, 0);
            crystal.discard();
        }
        level.removeBlock(pos, false);
        chimera.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        chimera.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null);
        level.addFreshEntity(chimera);
        lightning(level, chimera.position());
        level.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 6.0F, 0.6F);
    }

    private static void lightning(ServerLevel level, Vec3 at) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(at);
            bolt.setVisualOnly(true);
            level.addFreshEntity(bolt);
        }
    }

    /** One crystal for each side that has one. */
    private static List<EndCrystal> crystals(Level level, BlockPos pos) {
        List<EndCrystal> found = new ArrayList<>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            level.getEntitiesOfClass(EndCrystal.class, new AABB(pos.relative(side, REACH)).inflate(0.25, 1.0, 0.25))
                    .stream().findFirst().ifPresent(found::add);
        }
        return found;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!newState.is(this)) {
            crystals(level, pos).forEach(crystal -> crystal.setBeamTarget(null));
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 3; i++) {
            level.addParticle(i == 0 ? ParticleTypes.FLAME : ParticleTypes.PORTAL,
                    pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0, 0.02, 0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("block.magicboom.chimera_egg.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
