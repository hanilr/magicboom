package com.magicboom.mixin;

import com.magicboom.spell.effect.ArcaneEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Nota ({@code mark}): a marked creature takes more damage from every source
 * ({@link ArcaneEffects#markedDamage}). The amount is raised as the hit arrives, before armor,
 * shields, and invulnerability decide what is left of it.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float magicboom$markedDamage(float amount, DamageSource source) {
        return ArcaneEffects.markedDamage((LivingEntity) (Object) this, amount);
    }
}
