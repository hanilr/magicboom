package com.magicboom.spell.effect;

import com.magicboom.block.ModBlocks;
import com.magicboom.world.BlockPermissions;
import com.magicboom.world.RegnumPortals;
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
 * It removes itself after {@code duration_ticks} ({@code docs/balance.md} section 6). Aimed into a
 * black shrine's finished portal frame, it opens the portal instead.
 */
public final class PlaceLightEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(context.scaled(context.spell().range())));

        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        // Light cast into a shrine's finished frame opens the portal instead (docs/world.md
        // section 3). The ray passes through the frame's empty middle, so every cell it crosses
        // before landing counts as "into the frame".
        Vec3 landing = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        if (openPortalAlong(level, eye, landing)) {
            return true;
        }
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

    // Steps along the ray a quarter block at a time and tries each new cell as a frame interior.
    private static boolean openPortalAlong(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 step = to.subtract(from);
        int steps = (int) Math.ceil(step.length() * 4.0);
        BlockPos last = null;
        for (int i = 1; i <= steps; i++) {
            BlockPos cell = BlockPos.containing(from.add(step.scale(i / (double) steps)));
            if (!cell.equals(last)) {
                last = cell;
                if (RegnumPortals.tryOpen(level, cell)) {
                    return true;
                }
            }
        }
        return false;
    }
}
