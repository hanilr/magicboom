package com.magicboom.spell.effect;

import com.magicboom.block.ModBlocks;
import com.magicboom.world.BlockPermissions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code magicboom:barrier} ({@code barrier}, Obex): raises a 3 wide, 3 high wall of
 * {@code force_wall} blocks on the ground the caster aims at, square to the caster's view. Cells
 * that are not empty, or that the caster may not build in, are skipped; a wall with no cell placed
 * is a miss that costs nothing. Each cell removes itself after {@code duration_ticks}.
 */
public final class BarrierEffect implements SpellEffect {
    private static final int HALF_WIDTH = 1;
    private static final int HEIGHT = 3;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(context.scaled(context.spell().range())));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos base = hit.getBlockPos().relative(hit.getDirection());
        // The wall runs sideways to the caster's horizontal facing.
        Direction sideways = caster.getDirection().getClockWise();
        Block wall = ModBlocks.FORCE_WALL.get();
        int ticks = Math.max(1, context.spell().durationTicks());
        boolean placedAny = false;
        for (int side = -HALF_WIDTH; side <= HALF_WIDTH; side++) {
            for (int up = 0; up < HEIGHT; up++) {
                BlockPos cell = base.relative(sideways, side).above(up);
                if (!level.getBlockState(cell).canBeReplaced() || !level.getEntities(null, new net.minecraft.world.phys.AABB(cell)).isEmpty()) {
                    continue;
                }
                if (BlockPermissions.place(caster, hit, cell, () -> level.setBlockAndUpdate(cell, wall.defaultBlockState()))) {
                    level.scheduleTick(cell, wall, ticks);
                    placedAny = true;
                }
            }
        }
        return placedAny;
    }
}
