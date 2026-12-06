package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import com.magicboom.progression.SpellKills;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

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

    // The school of the spell whose effect is running on this thread (null outside a spell); the arena
    // only lets a creature be hurt by its own school's spells.
    private static com.magicboom.spell.SpellSchool current;

    private SpellDamage() {
    }

    public static com.magicboom.spell.SpellSchool currentSchool() {
        return current;
    }

    /** Runs the spell's effect with its school noted for {@link #currentSchool()}. */
    public static <T> T during(com.magicboom.spell.SpellSchool school, java.util.function.Supplier<T> run) {
        com.magicboom.spell.SpellSchool before = current;
        current = school;
        try {
            return run.get();
        } finally {
            current = before;
        }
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

    /**
     * Deals spell damage; every spell hurts through here. Returns whether the hit landed. Only a
     * hit that landed counts for the villager-type penalty, so a hit the target was immune to,
     * still invulnerable from, or that another mod cancelled costs nothing, on both loaders.
     */
    public static boolean deal(Entity target, DamageSource source, float amount) {
        boolean landed = target.hurt(source, amount);
        if (landed) {
            SpellKills.spellHitLanded(target, source);
        }
        return landed;
    }

    /**
     * Whether the damage came from a spell (either Magic Boom spell damage type).
     */
    public static boolean isSpell(DamageSource source) {
        return source.is(SPELL) || source.is(SPELL_ARMOR_PIERCING);
    }

    /**
     * What is left of the damage after the victim's armor, when only {@code 1 - pierce} of that
     * armor counts. Worked out with vanilla's armor formula; deal the result as
     * {@link #armorPiercing} damage so the armor is not applied a second time.
     */
    public static float damageAfterPartialArmor(LivingEntity victim, float damage, double pierce, DamageSource source) {
        float armor = (float) (victim.getArmorValue() * (1.0 - pierce));
        float toughness = (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        return CombatRules.getDamageAfterAbsorb(victim, damage, source, armor, toughness);
    }

    // DamageSources.source(key, ...) is private in vanilla, so the source is built from the holder.
    private static DamageSource source(ServerLevel level, ResourceKey<DamageType> type, Entity direct, Entity attacker) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, attacker);
    }
}
