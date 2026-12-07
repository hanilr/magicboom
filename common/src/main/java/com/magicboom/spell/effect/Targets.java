package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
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

    /**
     * Bosses, which spells cannot swap, polymorph, or confuse ({@code docs/combat.md} section 2).
     */
    public static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, MagicBoom.id("bosses"));
    /**
     * Elites, which spells cannot swap, polymorph, or confuse either (M7c design).
     */
    public static final TagKey<EntityType<?>> ELITES = TagKey.create(Registries.ENTITY_TYPE, MagicBoom.id("elites"));

    private Targets() {
    }

    public static boolean isBoss(Entity entity) {
        return entity.getType().is(BOSSES);
    }

    /**
     * Whether spells may change or move the entity (Pullus, Res, Porta): never a boss or an elite, and never a
     * creature that cannot be hurt, such as the Keeper and the Island Guardian, who must stay where
     * their structures put them.
     */
    public static boolean isFixed(Entity entity) {
        return isBoss(entity) || entity.getType().is(ELITES) || entity.isInvulnerable() || entity instanceof com.magicboom.npc.StillNpc;
    }

    /**
     * Whether a spell may affect this entity. Another player only when the caster may harm them
     * (PvP on, not on the same team); the caster is never refused for themselves.
     */
    public static boolean mayAffect(ServerPlayer caster, Entity target) {
        // Never what the caster rides, or what rides along with them.
        if (target != caster && target.getRootVehicle() == caster.getRootVehicle()) {
            return false;
        }
        if (target instanceof Player player && player != caster) {
            return !player.isSpectator() && caster.canHarmPlayer(player);
        }
        return true;
    }

    /**
     * The living entity the caster looks at within range, stopping at the first block in the way.
     */
    public static Optional<LivingEntity> entityInSight(ServerPlayer caster, double range) {
        return entityInSight(caster, range, entity -> mayAffect(caster, entity));
    }

    /** As above, but with the caller's own idea of what stops the look line. */
    public static Optional<LivingEntity> entityInSight(ServerPlayer caster, double range, Predicate<LivingEntity> stops) {
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult block = caster.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB search = caster.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(caster.level(), caster, eye, end, search,
                entity -> entity instanceof LivingEntity living && living.isAlive() && !entity.isSpectator() && entity != caster
                        && stops.test((LivingEntity) entity),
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

    // How far a ground spot may drop to reach the floor when the caster aims at a wall.
    private static final int MAX_GROUND_DROP = 3;

    /**
     * The spot on the ground the caster aims at within range ({@code docs/balance.md} section 1,
     * ground spells): on top of the block they look at, or in front of the wall they look at,
     * dropped to the floor below it. Empty when they look at nothing in range or a body of the
     * given size would not fit there.
     */
    public static Optional<Vec3> groundSpot(ServerPlayer caster, double range, double width, double height) {
        Vec3 eye = caster.getEyePosition();
        BlockHitResult hit = caster.level().clip(new ClipContext(eye, eye.add(caster.getLookAngle().scale(range)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK) {
            return Optional.empty();
        }
        net.minecraft.core.BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
        for (int drop = 0; drop < MAX_GROUND_DROP && caster.level().getBlockState(pos.below()).getCollisionShape(caster.level(), pos.below()).isEmpty(); drop++) {
            pos = pos.below();
        }
        Vec3 spot = Vec3.atBottomCenterOf(pos);
        AABB body = new AABB(spot.x - width / 2.0, spot.y, spot.z - width / 2.0, spot.x + width / 2.0, spot.y + height, spot.z + width / 2.0);
        if (!caster.level().noCollision(body)) {
            return Optional.empty();
        }
        return Optional.of(spot);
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
