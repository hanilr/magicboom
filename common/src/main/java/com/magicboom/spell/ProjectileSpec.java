package com.magicboom.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Flight settings for a projectile spell.
 *
 * @param igniteTicks how long the projectile sets what it hits on fire; 0 for none
 * @param homing      whether the projectile turns toward the nearest creature ahead of it
 *                    ({@code seeker})
 * @param count       how many projectiles one cast fires ({@code swarm}); at least 1
 * @param spread      how far, in degrees, each projectile of a volley may stray from the aim
 * @param bounces     how many more creatures the projectile jumps to after its first hit
 *                    ({@code ricochet})
 */
public record ProjectileSpec(double speed, double gravity, boolean homing, int igniteTicks,
                             int count, double spread, int bounces) {
    public static final Codec<ProjectileSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("speed", 1.0).forGetter(ProjectileSpec::speed),
            Codec.DOUBLE.optionalFieldOf("gravity", 0.0).forGetter(ProjectileSpec::gravity),
            Codec.BOOL.optionalFieldOf("homing", false).forGetter(ProjectileSpec::homing),
            Codec.INT.optionalFieldOf("ignite_ticks", 0).forGetter(ProjectileSpec::igniteTicks),
            Codec.INT.optionalFieldOf("count", 1).forGetter(ProjectileSpec::count),
            Codec.DOUBLE.optionalFieldOf("spread", 0.0).forGetter(ProjectileSpec::spread),
            Codec.INT.optionalFieldOf("bounces", 0).forGetter(ProjectileSpec::bounces)
    ).apply(instance, ProjectileSpec::new));
}
