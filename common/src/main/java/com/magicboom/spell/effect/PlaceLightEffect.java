package com.magicboom.spell.effect;

import com.magicboom.block.ModBlocks;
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
 * at, within {@code range}. It is placed only into air, only by a caster who may build (not in
 * adventure mode) and outside spawn protection, and removes itself after {@code duration_ticks}
 * ({@code docs/balance.md} section 6). Claim mods are not asked yet: that needs each loader's block
 * place event.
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
        if (!caster.mayBuild() || !level.isEmptyBlock(target) || !level.mayInteract(caster, target)) {
            return false;
        }

        Block light = ModBlocks.MAGIC_LIGHT.get();
        level.setBlockAndUpdate(target, light.defaultBlockState());
        level.scheduleTick(target, light, Math.max(1, context.spell().durationTicks()));
        return true;
    }
}
