package com.magicboom.spell.effect;

import com.magicboom.entity.ModEntities;
import com.magicboom.entity.PolymorphChicken;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.Chicken;

import java.util.Optional;

/**
 * {@code magicboom:polymorph} ({@code polymorph}, Pullus): the mob the caster looks at becomes a
 * {@link PolymorphChicken} for {@code duration_ticks}, then turns back. Players are never affected
 * ({@code docs/world.md} section 10), and neither are bosses, creatures that cannot be hurt, chickens, named or tamed mobs (so
 * nobody loses a pet to a stray cast; owner decision, 2026-12-01), leashed mobs, or mobs riding or
 * carrying something. Any of those is a miss that costs nothing.
 */
public final class PolymorphEffect implements SpellEffect {
    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        Optional<Mob> target = Targets.entityInSight(caster, context.scaled(context.spell().range()))
                .filter(PolymorphEffect::canChange)
                .map(Mob.class::cast);
        if (target.isEmpty()) {
            return false;
        }
        Mob mob = target.get();
        CompoundTag saved = new CompoundTag();
        if (!mob.save(saved)) {
            return false;
        }
        PolymorphChicken chicken = ModEntities.POLYMORPH_CHICKEN.get().create(context.level());
        if (chicken == null) {
            return false;
        }
        chicken.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
        chicken.hold(saved, context.spell().durationTicks());
        context.landed(mob);
        mob.discard();
        context.level().addFreshEntity(chicken);
        context.level().sendParticles(ParticleTypes.POOF, chicken.getX(), chicken.getY() + 0.4, chicken.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
        return true;
    }

    private static boolean canChange(LivingEntity entity) {
        return entity instanceof Mob mob
                && !(mob instanceof Chicken)
                && !Targets.isFixed(mob)
                && !mob.hasCustomName()
                && !(mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null)
                && !mob.isLeashed()
                && !mob.isPassenger()
                && !mob.isVehicle();
    }
}
