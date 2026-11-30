package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * How spells find what they affect ({@code docs/balance.md} section 1, target types), and the one
 * rule every effect follows before touching another player ({@code docs/world.md} section 10).
 */
public final class Targets {
    // How far around the look line an entity may be and still count as aimed at.
    private static final float AIM_MARGIN = 0.3F;

    private Targets() {
    }

    /**
     * Whether a spell may affect this entity. Another player only when the caster may harm them
     * (PvP on, not on the same team); the caster is never refused for themselves.
     */
    public static boolean mayAffect(ServerPlayer caster, Entity target) {
        if (target instanceof Player player && player != caster) {
            return !player.isSpectator() && caster.canHarmPlayer(player);
        }
        return true;
    }

    /**
     * The living entity the caster looks at within range, stopping at the first block in the way.
     */
    public static Optional<LivingEntity> entityInSight(ServerPlayer caster, double range) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult block = caster.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB search = caster.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(caster.level(), caster, eye, end, search,
                entity -> entity instanceof LivingEntity living && living.isAlive() && !entity.isSpectator() && entity != caster,
                AIM_MARGIN);
        return hit == null ? Optional.empty() : Optional.of((LivingEntity) hit.getEntity());
    }

    /**
     * Living entities in front of the caster within range and within the given half angle of the
     * look direction, that the caster can see. Never the caster.
     */
    public static List<LivingEntity> inCone(ServerPlayer caster, double range, double halfAngleDegrees) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        double minCos = Math.cos(Math.toRadians(halfAngleDegrees));
        return caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(range), entity -> {
            if (entity == caster || !entity.isAlive() || entity.isSpectator()) {
                return false;
            }
            Vec3 toTarget = entity.getBoundingBox().getCenter().subtract(eye);
            double distance = toTarget.length();
            return distance <= range && distance > 0.0 && toTarget.normalize().dot(look) >= minCos && caster.hasLineOfSight(entity);
        });
    }

    /**
     * Living entities within the radius around the caster that match the filter. Never the caster.
     */
    public static List<LivingEntity> inRadius(ServerPlayer caster, double radius, Predicate<LivingEntity> filter) {
        return caster.level().getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(radius),
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator()
                        && entity.distanceTo(caster) <= radius && filter.test(entity));
    }
}
