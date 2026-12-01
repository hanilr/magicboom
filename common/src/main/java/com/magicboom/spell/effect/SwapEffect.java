package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * {@code magicboom:swap} ({@code swap}, Res): the caster and the creature they look at trade
 * places; both keep facing the way they faced. Bosses and creatures that cannot be hurt cannot be
 * moved ({@code docs/combat.md} section 2), another player only when the caster may affect them, and nobody who rides or carries
 * something. Each body is checked for room at its new place, so neither ends up inside a block.
 * Any refusal is a miss that costs nothing.
 */
public final class SwapEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        if (caster.isPassenger() || caster.isVehicle()) {
            return false;
        }
        Optional<LivingEntity> aimed = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                .filter(entity -> Targets.mayAffect(caster, entity) && !Targets.isFixed(entity)
                        && !entity.isPassenger() && !entity.isVehicle());
        if (aimed.isEmpty()) {
            return false;
        }
        LivingEntity target = aimed.get();
        Vec3 casterSpot = caster.position();
        Vec3 targetSpot = target.position();
        if (!fits(target, casterSpot.subtract(targetSpot)) || !fits(caster, targetSpot.subtract(casterSpot))) {
            return false;
        }
        moveTo(target, casterSpot);
        moveTo(caster, targetSpot);
        context.landed(target);
        return true;
    }

    /**
     * Whether the entity's body has room once moved by the offset; the other body, which will have
     * left by then, does not count.
     */
    private static boolean fits(Entity entity, Vec3 offset) {
        return entity.level().noCollision(entity, entity.getBoundingBox().move(offset));
    }

    private static void moveTo(Entity entity, Vec3 spot) {
        if (entity instanceof ServerPlayer player) {
            player.teleportTo(spot.x, spot.y, spot.z);
        } else {
            entity.teleportTo(spot.x, spot.y, spot.z);
        }
        entity.resetFallDistance();
    }
}
