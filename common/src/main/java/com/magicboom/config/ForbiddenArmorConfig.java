package com.magicboom.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Mana per second of each ability of the forbidden armor ({@code forbidden_armor} in the server config). */
public record ForbiddenArmorConfig(double sightMana, double flightMana, double leapMana, double swiftMana, double swiftSpeed) {
    // All four together take 0.4 of the 1 mana that comes back each second, leaving the rest for spells.
    public static final ForbiddenArmorConfig DEFAULTS = new ForbiddenArmorConfig(0.05, 0.2, 0.05, 0.1, 0.6);

    public static final Codec<ForbiddenArmorConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("sight_mana", DEFAULTS.sightMana()).forGetter(ForbiddenArmorConfig::sightMana),
            Codec.DOUBLE.optionalFieldOf("flight_mana", DEFAULTS.flightMana()).forGetter(ForbiddenArmorConfig::flightMana),
            Codec.DOUBLE.optionalFieldOf("leap_mana", DEFAULTS.leapMana()).forGetter(ForbiddenArmorConfig::leapMana),
            Codec.DOUBLE.optionalFieldOf("swift_mana", DEFAULTS.swiftMana()).forGetter(ForbiddenArmorConfig::swiftMana),
            Codec.DOUBLE.optionalFieldOf("swift_speed", DEFAULTS.swiftSpeed()).forGetter(ForbiddenArmorConfig::swiftSpeed)
    ).apply(instance, ForbiddenArmorConfig::new));
}
