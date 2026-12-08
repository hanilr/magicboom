package com.magicboom.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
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
 * @param armorPierce     share of the target's armor the spell ignores, 0 to 1
 * @param amount          a share or count only some effects use (repair's share of durability,
 *                        mark's extra damage share); 0 when unused
 * @param statusEffects   status effects applied on hit
 * @param sound           key of the cast sound in the vanilla sound palette
 * @param particle        id of the cast particle
 * @param projectile      flight settings; only present for projectile spells
 * @param allowedSources  casting paths that may cast the spell
 * @param variantOf       the spell this one is a variant of; a variant shares its parent's learned
 *                        state and cooldown timer (the wand-only {@code bolt} variants)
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
        double armorPierce,
        double amount,
        List<StatusEffectSpec> statusEffects,
        String sound,
        Optional<ResourceLocation> particle,
        Optional<ProjectileSpec> projectile,
        List<SpellSource> allowedSources,
        Optional<ResourceLocation> variantOf
) {
    /** The same spell with its lifetime and status effects stretched or cut. */
    public Spell withDuration(double factor) {
        List<StatusEffectSpec> statuses = statusEffects.stream()
                .map(status -> new StatusEffectSpec(status.id(), (int) Math.round(status.durationTicks() * factor), status.amplifier()))
                .toList();
        return new Spell(id, displayName, effect, school, tags, forbidden, forbiddenPoints, target, manaCost, cooldownTicks, damage, heal, absorb, range, (int) Math.round(durationTicks * factor), radius, knockback, armorPierce, amount, statuses, sound, particle, projectile, allowedSources, variantOf);
    }

    public Spell withManaCost(int cost) {
        return new Spell(id, displayName, effect, school, tags, forbidden, forbiddenPoints, target, cost, cooldownTicks, damage, heal, absorb, range, durationTicks, radius, knockback, armorPierce, amount, statusEffects, sound, particle, projectile, allowedSources, variantOf);
    }

    /** The same spell reaching further and wider (the reach rune). */
    public Spell withReach(double factor) {
        return new Spell(id, displayName, effect, school, tags, forbidden, forbiddenPoints, target, manaCost, cooldownTicks, damage, heal, absorb, range * factor, durationTicks, radius * factor, knockback, armorPierce, amount, statusEffects, sound, particle, projectile, allowedSources, variantOf);
    }

    /**
     * The nine numeric effect values, grouped only so the record codec stays inside the
     * sixteen-field limit of {@link RecordCodecBuilder}. The JSON keeps them as flat sibling
     * fields; this record never leaves the codec.
     */
    private record Numbers(double damage, double heal, double absorb, double range,
                           int durationTicks, double radius, double knockback, double armorPierce,
                           double amount) {
        private static final MapCodec<Numbers> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.DOUBLE.optionalFieldOf("damage", 0.0).forGetter(Numbers::damage),
                Codec.DOUBLE.optionalFieldOf("heal", 0.0).forGetter(Numbers::heal),
                Codec.DOUBLE.optionalFieldOf("absorb", 0.0).forGetter(Numbers::absorb),
                Codec.DOUBLE.optionalFieldOf("range", 0.0).forGetter(Numbers::range),
                Codec.INT.optionalFieldOf("duration_ticks", 0).forGetter(Numbers::durationTicks),
                Codec.DOUBLE.optionalFieldOf("radius", 0.0).forGetter(Numbers::radius),
                Codec.DOUBLE.optionalFieldOf("knockback", 0.0).forGetter(Numbers::knockback),
                Codec.DOUBLE.optionalFieldOf("armor_pierce", 0.0).forGetter(Numbers::armorPierce),
                Codec.DOUBLE.optionalFieldOf("amount", 0.0).forGetter(Numbers::amount)
        ).apply(instance, Numbers::new));
    }

    /**
     * How the spell may be cast: the casting paths and the parent spell of a variant. Grouped for
     * the same sixteen-field reason as {@link Numbers}; the JSON keeps them flat.
     */
    private record Casting(List<SpellSource> allowedSources, Optional<ResourceLocation> variantOf) {
        private static final MapCodec<Casting> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                SpellSource.CODEC.listOf().optionalFieldOf("allowed_sources", List.of()).forGetter(Casting::allowedSources),
                ResourceLocation.CODEC.optionalFieldOf("variant_of").forGetter(Casting::variantOf)
        ).apply(instance, Casting::new));
    }

    /**
     * Highest status effect amplifier vanilla stores; effect levels above it wrap around.
     */
    private static final int MAX_AMPLIFIER = 255;

    // Decodes the fields only; CODEC adds the value checks on top.
    private static final Codec<Spell> FIELDS_CODEC = RecordCodecBuilder.create(instance -> instance.group(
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
            Casting.MAP_CODEC.forGetter(spell -> new Casting(spell.allowedSources(), spell.variantOf())),
            Numbers.MAP_CODEC.forGetter(spell -> new Numbers(spell.damage(), spell.heal(), spell.absorb(),
                    spell.range(), spell.durationTicks(), spell.radius(), spell.knockback(), spell.armorPierce(),
                    spell.amount()))
    ).apply(instance, (id, displayName, effect, school, tags, forbidden, forbiddenPoints, target,
                       manaCost, cooldownTicks, statusEffects, sound, particle, projectile,
                       casting, numbers) -> new Spell(
            id, displayName, effect, school, tags, forbidden, forbiddenPoints, target, manaCost,
            cooldownTicks, numbers.damage(), numbers.heal(), numbers.absorb(), numbers.range(),
            numbers.durationTicks(), numbers.radius(), numbers.knockback(), numbers.armorPierce(), numbers.amount(),
            statusEffects, sound,
            particle, projectile, casting.allowedSources(), casting.variantOf())));

    /**
     * Reads and writes a spell. A file that decodes but breaks a rule in {@link #validate()} is
     * rejected with every problem listed, so the loader can skip it and log one clear message.
     */
    public static final Codec<Spell> CODEC = FIELDS_CODEC.validate(Spell::validate);

    /**
     * Checks the rules the field types cannot express. Returns the spell unchanged when it is valid.
     */
    public DataResult<Spell> validate() {
        List<String> problems = new ArrayList<>();

        requireNotNegative(problems, "mana_cost", manaCost);
        requireNotNegative(problems, "cooldown_ticks", cooldownTicks);
        requireNotNegative(problems, "forbidden_points", forbiddenPoints);
        requireNotNegative(problems, "damage", damage);
        requireNotNegative(problems, "heal", heal);
        requireNotNegative(problems, "absorb", absorb);
        requireNotNegative(problems, "range", range);
        requireNotNegative(problems, "duration_ticks", durationTicks);
        requireNotNegative(problems, "radius", radius);
        requireNotNegative(problems, "knockback", knockback);
        requireNotNegative(problems, "amount", amount);
        if (armorPierce < 0.0 || armorPierce > 1.0) {
            problems.add("armor_pierce must be a share from 0 to 1: " + armorPierce);
        }

        // A spell without any casting path could never be cast, which is always a data mistake.
        if (allowedSources.isEmpty()) {
            problems.add("allowed_sources must name at least one casting path");
        }
        // The incantation must survive the same normalization the verbal cast uses, or it could
        // never be typed.
        displayName.ifPresent(name -> {
            if (SpellRegistry.normalizeIncantation(name).isEmpty()) {
                problems.add("display_name must be Latin letters A-Z only: '" + name + "'");
            }
        });
        if (castableFrom(SpellSource.VERBAL) && displayName.isEmpty()) {
            problems.add("a spell with the verbal source needs a display_name");
        }

        if (projectile.isPresent() && target != SpellTarget.PROJECTILE) {
            problems.add("projectile is only allowed when target is projectile");
        }
        projectile.ifPresent(flight -> {
            if (flight.speed() <= 0.0) {
                problems.add("projectile.speed must be positive: " + flight.speed());
            }
            if (flight.igniteTicks() < 0) {
                problems.add("projectile.ignite_ticks must not be negative: " + flight.igniteTicks());
            }
            if (flight.count() < 1) {
                problems.add("projectile.count must be at least 1: " + flight.count());
            }
            if (flight.spread() < 0.0) {
                problems.add("projectile.spread must not be negative: " + flight.spread());
            }
            if (flight.bounces() < 0) {
                problems.add("projectile.bounces must not be negative: " + flight.bounces());
            }
        });

        // A spell that is its own variant would only ever share state with itself.
        if (variantOf.filter(id::equals).isPresent()) {
            problems.add("variant_of must name another spell: " + id);
        }

        for (StatusEffectSpec effectSpec : statusEffects) {
            if (effectSpec.durationTicks() < 0) {
                problems.add("status effect " + effectSpec.id() + " has a negative duration_ticks");
            }
            if (effectSpec.amplifier() < 0 || effectSpec.amplifier() > MAX_AMPLIFIER) {
                problems.add("status effect " + effectSpec.id() + " amplifier must be 0-" + MAX_AMPLIFIER);
            }
        }

        if (problems.isEmpty()) {
            return DataResult.success(this);
        }
        String message = "Invalid spell " + id + ": " + String.join("; ", problems);
        return DataResult.error(() -> message);
    }

    private static void requireNotNegative(List<String> problems, String field, double value) {
        if (value < 0.0) {
            problems.add(field + " must not be negative: " + value);
        }
    }

    /**
     * The id the learned check and the cooldown timer use: the parent of a variant, otherwise the
     * spell itself ({@code docs/design.md} section 4).
     */
    public ResourceLocation baseId() {
        return variantOf.orElse(id);
    }

    /**
     * Returns whether the given casting path may cast this spell.
     */
    public boolean castableFrom(SpellSource source) {
        return allowedSources.contains(source);
    }
}
