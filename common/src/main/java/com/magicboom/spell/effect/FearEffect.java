package com.magicboom.spell.effect;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * {@code magicboom:fear} ({@code fear}, Timor): every non-boss creature within the radius forgets
 * its target and runs away from the caster. Nobody in range is a miss that costs nothing.
 */
public final class FearEffect implements SpellEffect {
    public static final double FLEE_DISTANCE = 14.0;

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        double radius = context.scaled(context.spell().radius());
        List<Mob> mobs = context.level().getEntitiesOfClass(Mob.class, caster.getBoundingBox().inflate(radius),
                mob -> mob.isAlive() && mob.distanceTo(caster) <= radius && Targets.mayAffect(caster, mob) && !Targets.isBoss(mob));
        if (mobs.isEmpty()) {
            return false;
        }
        for (Mob mob : mobs) {
            Vec3 away = mob.position().subtract(caster.position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
            Vec3 goal = mob.position().add(away.scale(FLEE_DISTANCE));
            mob.setTarget(null);
            mob.getNavigation().moveTo(goal.x, goal.y, goal.z, 1.4);
            context.landed(mob);
        }
        return true;
    }
}
