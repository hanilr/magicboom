package com.magicboom.block;

import com.magicboom.particle.ModParticles;
import com.magicboom.world.RegnumTravel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.portal.DimensionTransition;
import org.jetbrains.annotations.Nullable;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The surface of an open Regnum portal ({@code docs/world.md} section 3): a thin, walk-through,
 * dark violet pane that spans the frame's {@link #AXIS}. Like a nether portal it vanishes when a
 * neighbor in its own plane is neither portal nor frame, so breaking one frame block clears the
 * whole surface.
 *
 * <p>It uses the vanilla portal timing: a player standing in it travels after
 * {@link RegnumTravel#TRANSITION_TICKS}; where to is {@link RegnumTravel}'s decision.
 */
public final class RegnumPortalBlock extends Block implements Portal {
    public static final MapCodec<RegnumPortalBlock> CODEC = simpleCodec(RegnumPortalBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private static final VoxelShape X_SHAPE = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
    private static final VoxelShape Z_SHAPE = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

    public RegnumPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.Z ? Z_SHAPE : X_SHAPE;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        boolean inPlane = direction.getAxis() == Direction.Axis.Y || direction.getAxis() == state.getValue(AXIS);
        if (inPlane && !holdsPortal(neighbor)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    // A portal surface may touch only more surface or the frame's two blocks.
    private static boolean holdsPortal(BlockState neighbor) {
        return neighbor.getBlock() instanceof RegnumPortalBlock
                || neighbor.is(Blocks.POLISHED_BLACKSTONE)
                || neighbor.is(Blocks.CRYING_OBSIDIAN);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        // Only players travel; other entities are not even marked as inside, so they never wait.
        if (entity instanceof Player && entity.canUsePortal(false)) {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return entity instanceof Player player && player.getAbilities().invulnerable ? 1 : RegnumTravel.TRANSITION_TICKS;
    }

    @Nullable
    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return RegnumTravel.destination(level, entity, pos);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, com.magicboom.entity.ModSounds.get("portal.ambient"),
                    net.minecraft.sounds.SoundSource.BLOCKS, 0.5F, 1.0F, false);
        }
        if (random.nextInt(3) == 0) {
            level.addParticle(ModParticles.ARCANE.get(), pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
        }
    }
}
