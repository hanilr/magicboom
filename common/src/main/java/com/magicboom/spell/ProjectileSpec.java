package com.magicboom.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Flight settings for a projectile spell.
 *
 * @param igniteTicks how long the projectile sets what it hits on fire; 0 for none
 */
public record ProjectileSpec(double speed, double gravity, boolean homing, int igniteTicks) {
    public static final Codec<ProjectileSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("speed", 1.0).forGetter(ProjectileSpec::speed),
            Codec.DOUBLE.optionalFieldOf("gravity", 0.0).forGetter(ProjectileSpec::gravity),
            Codec.BOOL.optionalFieldOf("homing", false).forGetter(ProjectileSpec::homing),
            Codec.INT.optionalFieldOf("ignite_ticks", 0).forGetter(ProjectileSpec::igniteTicks)
    ).apply(instance, ProjectileSpec::new));
}
