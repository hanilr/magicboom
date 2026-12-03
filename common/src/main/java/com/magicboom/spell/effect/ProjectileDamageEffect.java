package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.SpellProjectile;
import com.magicboom.item.SchoolArtifacts;
import com.magicboom.spell.ProjectileSpec;
import com.magicboom.spell.Spell;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code magicboom:projectile_damage}: fires a {@link SpellProjectile} from the caster's eyes with
 * the spell's flight settings; it deals {@code damage} to the first entity it hits, and also applies
 * the spell's status effects, fire ({@code ignite_ticks}), and armor pierce (the bolt variants).
 *
 * <p>The flight settings also cover homing ({@code seeker}), bounces ({@code ricochet}), and
 * volleys: {@code count} projectiles, each turned by up to {@code spread} degrees at random
 * ({@code swarm}).
 */
public final class ProjectileDamageEffect implements SpellEffect {
    // Flight defaults for a projectile spell whose JSON leaves out the projectile block.
    private static final ProjectileSpec DEFAULT_FLIGHT = new ProjectileSpec(1.0, 0.0, false, 0, 1, 0.0, 0);

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ProjectileSpec flight = context.spell().projectile().orElse(DEFAULT_FLIGHT);
        for (int shot = 0; shot < flight.count(); shot++) {
            float yawOffset = randomOffset(caster, flight.spread());
            float pitchOffset = randomOffset(caster, flight.spread());
            fire(context, caster, flight, caster.getXRot() + pitchOffset, caster.getYRot() + yawOffset);
        }
        return true;
    }

    /**
     * Fires one projectile of the spell from the owner's eyes in the given direction.
     */
    private static SpellProjectile fire(SpellContext context, ServerPlayer owner, ProjectileSpec flight, float xRot, float yRot) {
        Spell spell = context.spell();
        SpellProjectile projectile = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), context.level());
        projectile.setOwner(owner);
        projectile.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        // A carried Ignis artifact makes the spell's fire last longer.
        int igniteTicks = flight.igniteTicks() + SchoolArtifacts.igniteBonus(owner);
        projectile.configure(spell.id(), context.scaled(spell.damage()), context.scaled(spell.range()),
                flight.gravity(), spell.particle().orElse(MagicBoom.id("arcane")),
                spell.statusEffects(), igniteTicks, spell.armorPierce());
        projectile.configureFlight(flight.homing(), flight.bounces());
        projectile.shootFromRotation(owner, xRot, yRot, 0.0F, (float) flight.speed(), 0.0F);
        context.level().addFreshEntity(projectile);
        return projectile;
    }

    private static float randomOffset(ServerPlayer caster, double spread) {
        if (spread <= 0.0) {
            return 0.0F;
        }
        return (float) ((caster.getRandom().nextDouble() * 2.0 - 1.0) * spread);
    }
}
