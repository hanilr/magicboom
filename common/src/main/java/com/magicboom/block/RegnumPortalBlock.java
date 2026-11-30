package com.magicboom.block;

import com.magicboom.particle.ModParticles;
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
 * <p>What happens to an entity standing in it is set by {@link #entryHandler}, which the world code
 * installs; the block itself only knows its shape.
 */
public final class RegnumPortalBlock extends Block {
    public static final MapCodec<RegnumPortalBlock> CODEC = simpleCodec(RegnumPortalBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private static final VoxelShape X_SHAPE = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
    private static final VoxelShape Z_SHAPE = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);

    /**
     * Called on the server for every entity inside a portal block. Installed by
     * {@code RegnumTravel}; does nothing until then.
     */
    public static EntryHandler entryHandler = (level, pos, entity) -> {
    };

    @FunctionalInterface
    public interface EntryHandler {
        void entered(Level level, BlockPos pos, net.minecraft.world.entity.Entity entity);
    }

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
    protected void entityInside(BlockState state, Level level, BlockPos pos, net.minecraft.world.entity.Entity entity) {
        if (!level.isClientSide()) {
            entryHandler.entered(level, pos, entity);
        }
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            level.addParticle(ModParticles.ARCANE.get(), pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0.0, 0.02, 0.0);
        }
    }
}
