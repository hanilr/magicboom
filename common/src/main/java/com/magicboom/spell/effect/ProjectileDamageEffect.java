package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import com.magicboom.entity.ModEntities;
import com.magicboom.entity.SpellProjectile;
import com.magicboom.spell.ProjectileSpec;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code magicboom:projectile_damage}: fires a {@link SpellProjectile} from the caster's eyes with
 * the spell's flight settings; it deals {@code damage} to the first entity it hits, and also applies
 * the spell's status effects, fire ({@code ignite_ticks}), and armor pierce (the bolt variants).
 */
public final class ProjectileDamageEffect implements SpellEffect {
    // Flight defaults for a projectile spell whose JSON leaves out the projectile block.
    private static final ProjectileSpec DEFAULT_FLIGHT = new ProjectileSpec(1.0, 0.0, false, 0);

    @Override
    public boolean apply(SpellContext context) {
        ServerPlayer caster = context.caster();
        ProjectileSpec flight = context.spell().projectile().orElse(DEFAULT_FLIGHT);

        SpellProjectile projectile = new SpellProjectile(ModEntities.SPELL_PROJECTILE.get(), context.level());
        projectile.setOwner(caster);
        projectile.setPos(caster.getX(), caster.getEyeY() - 0.1, caster.getZ());
        projectile.configure(context.scaled(context.spell().damage()), context.scaled(context.spell().range()),
                flight.gravity(), context.spell().particle().orElse(MagicBoom.id("arcane")),
                context.spell().statusEffects(), flight.igniteTicks(), context.spell().armorPierce());
        projectile.shootFromRotation(caster, caster.getXRot(), caster.getYRot(), 0.0F, (float) flight.speed(), 0.0F);
        context.level().addFreshEntity(projectile);
        return true;
    }
}
