package com.magicboom.spell.effect;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * {@code magicboom:beam} ({@code beam}, Trabs): an instant line from the caster's eyes along the
 * look direction, up to {@code range} or the first block. Every creature on the line takes the
 * spell's damage (the beam pierces them all). A beam that hits nobody costs nothing.
 */
public final class BeamEffect implements SpellEffect {
    // How far around the line a creature's box may be and still be hit.
    private static final double LINE_MARGIN = 0.3;
    // Distance between the particles drawn along the beam.
    private static final double PARTICLE_STEP = 0.5;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        Vec3 eye = caster.getEyePosition();
        Vec3 end = eye.add(caster.getLookAngle().scale(context.scaled(context.spell().range())));
        BlockHitResult block = context.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        Vec3 lineEnd = end;
        List<LivingEntity> targets = context.level().getEntitiesOfClass(LivingEntity.class, new AABB(eye, lineEnd).inflate(1.0),
                        entity -> entity != caster && entity.isAlive() && !entity.isSpectator()
                                && entity.getBoundingBox().inflate(LINE_MARGIN).clip(eye, lineEnd).isPresent()
                                && Targets.mayAffect(caster, entity))
                .stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(eye)))
                .toList();
        drawLine(context, eye, lineEnd);
        if (targets.isEmpty()) {
            return false;
        }
        DamageSource source = SpellDamage.spell(context.level(), caster, caster);
        for (LivingEntity target : targets) {
            SpellDamage.deal(target, source, (float) context.scaled(context.spell().damage()));
            context.landed(target);
        }
        return true;
    }

    private static void drawLine(SpellContext context, Vec3 from, Vec3 to) {
        context.spell().particle()
                .map(BuiltInRegistries.PARTICLE_TYPE::get)
                .filter(SimpleParticleType.class::isInstance)
                .map(type -> (ParticleOptions) type)
                .ifPresent(particle -> {
                    Vec3 step = to.subtract(from);
                    double length = step.length();
                    if (length == 0.0) {
                        return;
                    }
                    Vec3 unit = step.scale(1.0 / length);
                    for (double distance = 0.0; distance <= length; distance += PARTICLE_STEP) {
                        Vec3 at = from.add(unit.scale(distance));
                        context.level().sendParticles(particle, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
                    }
                });
    }
}
