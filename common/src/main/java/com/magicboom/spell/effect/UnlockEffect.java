package com.magicboom.spell.effect;

import com.magicboom.world.BlockPermissions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code magicboom:unlock} ({@code unlock}): opens or closes the door, trapdoor, or fence gate the
 * caster looks at within {@code range}, including iron ones that need redstone by hand. Only where
 * the caster may use the block, claim mods included ({@link BlockPermissions}); vanilla container
 * lock codes are never touched.
 */
public final class UnlockEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(context.scaled(context.spell().range())));
        // The outline, not the collision box: an open door or gate still has a shape to aim at.
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, caster));
        if (hit.getType() == HitResult.Type.MISS) {
            return false;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        boolean toggles = block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock;
        // Only ask about blocks the spell would change, so other blocks never reach claim mods.
        if (!toggles || !BlockPermissions.mayUse(caster, hit)) {
            return false;
        }
        if (block instanceof DoorBlock door) {
            door.setOpen(caster, level, state, pos, !door.isOpen(state));
            return true;
        }
        if (block instanceof TrapDoorBlock || block instanceof FenceGateBlock) {
            boolean open = !state.getValue(BlockStateProperties.OPEN);
            BlockState next = state.setValue(BlockStateProperties.OPEN, open);
            // Like vanilla: an opening gate swings away from the caster.
            if (open && block instanceof FenceGateBlock
                    && next.getValue(BlockStateProperties.HORIZONTAL_FACING) == caster.getDirection().getOpposite()) {
                next = next.setValue(BlockStateProperties.HORIZONTAL_FACING, caster.getDirection());
            }
            level.setBlock(pos, next, Block.UPDATE_CLIENTS);
            if (next.hasProperty(BlockStateProperties.WATERLOGGED) && next.getValue(BlockStateProperties.WATERLOGGED)) {
                level.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER,
                        net.minecraft.world.level.material.Fluids.WATER.getTickDelay(level));
            }
            net.minecraft.sounds.SoundEvent sound = block instanceof FenceGateBlock
                    ? open ? net.minecraft.sounds.SoundEvents.FENCE_GATE_OPEN : net.minecraft.sounds.SoundEvents.FENCE_GATE_CLOSE
                    : state.is(net.minecraft.world.level.block.Blocks.IRON_TRAPDOOR)
                    ? open ? net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_OPEN : net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE
                    : open ? net.minecraft.sounds.SoundEvents.WOODEN_TRAPDOOR_OPEN : net.minecraft.sounds.SoundEvents.WOODEN_TRAPDOOR_CLOSE;
            level.playSound(null, pos, sound, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(caster, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            return true;
        }
        return false;
    }
}
