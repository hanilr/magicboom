package com.magicboom.spell.effect;

import com.magicboom.spell.SpellSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code magicboom:teleport}: moves the caster up to {@code range} blocks along the look direction,
 * stopping in front of the first block in the way. The whole body is checked at every step, so a
 * gap the eyes could see through but the body could not pass (a hole in a wall) stops the blink
 * too. The caster is never placed inside a block; when there is less than one block of room the
 * spell fails and costs nothing.
 */
public final class TeleportEffect implements SpellEffect {
    // Distance between the spots that are tried, walking out from the caster.
    private static final double STEP = 0.25;
    // A blink shorter than this is not worth its mana, so it counts as finding no room.
    private static final double MIN_DISTANCE = 1.0;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ServerLevel level = context.level();
        // A rider is snapped straight back to the mount.
        if (caster.isPassenger()) {
            return false;
        }
        Vec3 look = caster.getLookAngle();
        double range = context.scaled(context.spell().range());

        // The free distance ends where the eye line first meets a block.
        Vec3 eye = caster.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        double free = hit.getType() == HitResult.Type.MISS ? range : hit.getLocation().distanceTo(eye);

        // Walk out step by step and keep the last spot the body fits in; the first blocked step
        // ends the walk, so nothing beyond an obstacle is ever reached.
        double reached = 0.0;
        for (double distance = STEP; distance <= free; distance += STEP) {
            if (!level.noCollision(caster, caster.getBoundingBox().move(look.scale(distance)))) {
                break;
            }
            reached = distance;
        }
        if (reached < MIN_DISTANCE) {
            return false;
        }

        Vec3 start = caster.position();
        Vec3 target = start.add(look.scale(reached));
        playSound(level, context, start);
        caster.teleportTo(target.x, target.y, target.z);
        caster.resetFallDistance();
        playSound(level, context, target);
        return true;
    }

    private static void playSound(ServerLevel level, SpellContext context, Vec3 at) {
        SpellSounds.resolve(context.spell().sound())
                .map(BuiltInRegistries.SOUND_EVENT::get)
                .ifPresent(sound -> level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, 1.0F, 1.0F));
    }
}
