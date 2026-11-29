package com.magicboom.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Flight settings for a projectile spell.
 */
public record ProjectileSpec(double speed, double gravity, boolean homing) {
    public static final Codec<ProjectileSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("speed", 1.0).forGetter(ProjectileSpec::speed),
            Codec.DOUBLE.optionalFieldOf("gravity", 0.0).forGetter(ProjectileSpec::gravity),
            Codec.BOOL.optionalFieldOf("homing", false).forGetter(ProjectileSpec::homing)
    ).apply(instance, ProjectileSpec::new));
}
