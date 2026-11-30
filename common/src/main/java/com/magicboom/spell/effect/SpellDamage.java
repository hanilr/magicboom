package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

/**
 * Damage sources for spells. Vanilla's magic damage ignores armor entirely, so spells use their own
 * types: {@code magicboom:spell} is reduced by armor like a weapon hit, and
 * {@code magicboom:spell_armor_piercing} skips armor for effects that have already worked out their
 * own reduction (shatter, which ignores part of the armor).
 */
public final class SpellDamage {
    public static final ResourceKey<DamageType> SPELL = ResourceKey.create(Registries.DAMAGE_TYPE, MagicBoom.id("spell"));
    public static final ResourceKey<DamageType> SPELL_ARMOR_PIERCING =
            ResourceKey.create(Registries.DAMAGE_TYPE, MagicBoom.id("spell_armor_piercing"));

    private SpellDamage() {
    }

    /**
     * A spell hit that armor reduces.
     *
     * @param direct   what touched the target: the caster, or the spell's projectile
     * @param attacker who cast the spell, for kill credit and the PvP check
     */
    public static DamageSource spell(ServerLevel level, Entity direct, Entity attacker) {
        return source(level, SPELL, direct, attacker);
    }

    /**
     * A spell hit that armor no longer reduces, because the caller already applied it.
     */
    public static DamageSource armorPiercing(ServerLevel level, Entity direct, Entity attacker) {
        return source(level, SPELL_ARMOR_PIERCING, direct, attacker);
    }

    // DamageSources.source(key, ...) is private in vanilla, so the source is built from the holder.
    private static DamageSource source(ServerLevel level, ResourceKey<DamageType> type, Entity direct, Entity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, attacker);
    }
}
