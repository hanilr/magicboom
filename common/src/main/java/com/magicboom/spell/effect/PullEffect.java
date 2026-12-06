package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * {@code magicboom:pull} ({@code telekinesis}): draws the creatures in the cone ahead of the caster,
 * and the dropped items near that line, toward the caster. Nothing in the cone is a miss that costs
 * nothing. Bosses are not pulled.
 */
public final class PullEffect implements SpellEffect {
    public static final double STRENGTH = 0.9;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        double range = context.scaled(context.spell().range());
        List<LivingEntity> targets = Targets.inCone(caster, range, ConeEffect.HALF_ANGLE_DEGREES).stream()
                .filter(target -> Targets.mayAffect(caster, target) && !Targets.isBoss(target))
                .toList();
        Vec3 eye = caster.getEyePosition();
        Vec3 look = caster.getLookAngle();
        List<ItemEntity> items = context.level().getEntitiesOfClass(ItemEntity.class, caster.getBoundingBox().inflate(range)).stream()
                .filter(item -> {
                    Vec3 offset = item.position().subtract(eye);
                    return offset.length() <= range && offset.normalize().dot(look) > 0.5;
                })
                .toList();
        if (targets.isEmpty() && items.isEmpty()) {
            return false;
        }
        for (LivingEntity target : targets) {
            drag(caster, target);
            context.landed(target);
        }
        for (ItemEntity item : items) {
            drag(caster, item);
        }
        return true;
    }

    private static void drag(ServerPlayer caster, net.minecraft.world.entity.Entity entity) {
        Vec3 toward = caster.position().add(0.0, 0.5, 0.0).subtract(entity.position()).normalize().scale(STRENGTH);
        entity.setDeltaMovement(toward);
        entity.hurtMarked = true;
    }
}
