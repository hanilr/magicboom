package com.magicboom.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Mana per second of each ability of the forbidden armor ({@code forbidden_armor} in the server config). */
public record ForbiddenArmorConfig(double sightMana, double flightMana, double leapMana, double swiftMana, double swiftSpeed) {
    // Mana regenerates 1 per second, so every cost is above that.
    public static final ForbiddenArmorConfig DEFAULTS = new ForbiddenArmorConfig(1.5, 3.0, 2.0, 2.0, 0.6);

    public static final Codec<ForbiddenArmorConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("sight_mana", DEFAULTS.sightMana()).forGetter(ForbiddenArmorConfig::sightMana),
            Codec.DOUBLE.optionalFieldOf("flight_mana", DEFAULTS.flightMana()).forGetter(ForbiddenArmorConfig::flightMana),
            Codec.DOUBLE.optionalFieldOf("leap_mana", DEFAULTS.leapMana()).forGetter(ForbiddenArmorConfig::leapMana),
            Codec.DOUBLE.optionalFieldOf("swift_mana", DEFAULTS.swiftMana()).forGetter(ForbiddenArmorConfig::swiftMana),
            Codec.DOUBLE.optionalFieldOf("swift_speed", DEFAULTS.swiftSpeed()).forGetter(ForbiddenArmorConfig::swiftSpeed)
    ).apply(instance, ForbiddenArmorConfig::new));
}
