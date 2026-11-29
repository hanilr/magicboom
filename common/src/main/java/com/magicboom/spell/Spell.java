package com.magicboom.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

/**
 * One spell as loaded from {@code data/magicboom/spells/}. This record is the only source of
 * per-spell numbers; nothing here is duplicated in the config.
 *
 * @param id              registry id of the spell
 * @param displayName     the incantation the player types; empty for wand-only variants
 * @param effect          id of the effect class in {@code spell/effect/} that runs the spell
 * @param school          the school of magic the spell belongs to
 * @param tags            usage-area and situation tags
 * @param forbidden       whether the spell is forbidden magic
 * @param forbiddenPoints points added to the caster when the spell is cast
 * @param target          how the spell finds what it affects
 * @param manaCost        mana spent per cast
 * @param cooldownTicks   cooldown in ticks; 20 ticks = 1 second
 * @param damage          damage dealt, in health points
 * @param heal            health restored, in health points
 * @param absorb          damage absorbed by protection spells
 * @param range           maximum reach in blocks
 * @param durationTicks   effect lifetime in ticks; 0 for instant spells
 * @param radius          area radius in blocks; used by area and ground spells
 * @param knockback       knockback strength in blocks
 * @param statusEffects   status effects applied on hit
 * @param sound           key of the cast sound in the vanilla sound palette
 * @param particle        id of the cast particle
 * @param projectile      flight settings; only present for projectile spells
 * @param allowedSources  casting paths that may cast the spell
 */
public record Spell(
        ResourceLocation id,
        Optional<String> displayName,
        ResourceLocation effect,
        SpellSchool school,
        List<String> tags,
        boolean forbidden,
        int forbiddenPoints,
        SpellTarget target,
        int manaCost,
        int cooldownTicks,
        double damage,
        double heal,
        double absorb,
        double range,
        int durationTicks,
        double radius,
        double knockback,
        List<StatusEffectSpec> statusEffects,
        String sound,
        Optional<ResourceLocation> particle,
        Optional<ProjectileSpec> projectile,
        List<SpellSource> allowedSources
) {
    /**
     * The seven numeric effect values, grouped only so the record codec stays inside the
     * sixteen-field limit of {@link RecordCodecBuilder}. The JSON keeps them as flat sibling
     * fields; this record never leaves the codec.
     */
    private record Numbers(double damage, double heal, double absorb, double range,
                           int durationTicks, double radius, double knockback) {
        private static final MapCodec<Numbers> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.DOUBLE.optionalFieldOf("damage", 0.0).forGetter(Numbers::damage),
                Codec.DOUBLE.optionalFieldOf("heal", 0.0).forGetter(Numbers::heal),
                Codec.DOUBLE.optionalFieldOf("absorb", 0.0).forGetter(Numbers::absorb),
                Codec.DOUBLE.optionalFieldOf("range", 0.0).forGetter(Numbers::range),
                Codec.INT.optionalFieldOf("duration_ticks", 0).forGetter(Numbers::durationTicks),
                Codec.DOUBLE.optionalFieldOf("radius", 0.0).forGetter(Numbers::radius),
                Codec.DOUBLE.optionalFieldOf("knockback", 0.0).forGetter(Numbers::knockback)
        ).apply(instance, Numbers::new));
    }

    public static final Codec<Spell> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(Spell::id),
            Codec.STRING.optionalFieldOf("display_name").forGetter(Spell::displayName),
            ResourceLocation.CODEC.fieldOf("effect").forGetter(Spell::effect),
            SpellSchool.CODEC.fieldOf("school").forGetter(Spell::school),
            Codec.STRING.listOf().optionalFieldOf("tags", List.of()).forGetter(Spell::tags),
            Codec.BOOL.optionalFieldOf("forbidden", false).forGetter(Spell::forbidden),
            Codec.INT.optionalFieldOf("forbidden_points", 0).forGetter(Spell::forbiddenPoints),
            SpellTarget.CODEC.fieldOf("target").forGetter(Spell::target),
            Codec.INT.fieldOf("mana_cost").forGetter(Spell::manaCost),
            Codec.INT.fieldOf("cooldown_ticks").forGetter(Spell::cooldownTicks),
            StatusEffectSpec.CODEC.listOf().optionalFieldOf("status_effects", List.of()).forGetter(Spell::statusEffects),
            Codec.STRING.fieldOf("sound").forGetter(Spell::sound),
            ResourceLocation.CODEC.optionalFieldOf("particle").forGetter(Spell::particle),
            ProjectileSpec.CODEC.optionalFieldOf("projectile").forGetter(Spell::projectile),
            SpellSource.CODEC.listOf().optionalFieldOf("allowed_sources", List.of()).forGetter(Spell::allowedSources),
            Numbers.MAP_CODEC.forGetter(spell -> new Numbers(spell.damage(), spell.heal(), spell.absorb(),
                    spell.range(), spell.durationTicks(), spell.radius(), spell.knockback()))
    ).apply(instance, (id, displayName, effect, school, tags, forbidden, forbiddenPoints, target,
                       manaCost, cooldownTicks, statusEffects, sound, particle, projectile,
                       allowedSources, numbers) -> new Spell(
            id, displayName, effect, school, tags, forbidden, forbiddenPoints, target, manaCost,
            cooldownTicks, numbers.damage(), numbers.heal(), numbers.absorb(), numbers.range(),
            numbers.durationTicks(), numbers.radius(), numbers.knockback(), statusEffects, sound,
            particle, projectile, allowedSources)));

    /**
     * Returns whether the given casting path may cast this spell.
     */
    public boolean castableFrom(SpellSource source) {
        return allowedSources.contains(source);
    }
}
