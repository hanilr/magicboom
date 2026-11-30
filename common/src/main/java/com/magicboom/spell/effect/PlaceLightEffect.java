package com.magicboom.spell.effect;

import com.magicboom.block.ModBlocks;
import com.magicboom.world.BlockPermissions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code magicboom:place_light}: puts a {@code magic_light} against the block face the caster aims
 * at, within {@code range}. It is placed only into air, only where the caster may build: not in
 * adventure mode, outside spawn protection, and where claim mods allow it ({@link BlockPermissions}).
 * It removes itself after {@code duration_ticks} ({@code docs/balance.md} section 6).
 */
public final class PlaceLightEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(context.scaled(context.spell().range())));

        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() == HitResult.Type.MISS) {
            return false;
        }
        BlockPos target = hit.getBlockPos().relative(hit.getDirection());
        if (!level.isEmptyBlock(target)) {
            return false;
        }

        Block light = ModBlocks.MAGIC_LIGHT.get();
        boolean placed = BlockPermissions.place(caster, hit, target, () -> level.setBlockAndUpdate(target, light.defaultBlockState()));
        if (placed) {
            level.scheduleTick(target, light, Math.max(1, context.spell().durationTicks()));
        }
        return placed;
    }
}
