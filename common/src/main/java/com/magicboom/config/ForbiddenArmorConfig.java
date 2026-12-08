package com.magicboom.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Mana per second of each ability of the forbidden armor at its default setting ({@code forbidden_armor} in the server config). */
public record ForbiddenArmorConfig(double sightMana, double flightMana, double leapMana, double swiftMana, double hoverMana) {
    // All four at their default settings take 2 a second, flight the most, then running, jumping and sight.
    public static final ForbiddenArmorConfig DEFAULTS = new ForbiddenArmorConfig(0.2, 0.85, 0.4, 0.55, 0.05);

    public static final Codec<ForbiddenArmorConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.optionalFieldOf("sight_mana", DEFAULTS.sightMana()).forGetter(ForbiddenArmorConfig::sightMana),
            Codec.DOUBLE.optionalFieldOf("flight_mana", DEFAULTS.flightMana()).forGetter(ForbiddenArmorConfig::flightMana),
            Codec.DOUBLE.optionalFieldOf("leap_mana", DEFAULTS.leapMana()).forGetter(ForbiddenArmorConfig::leapMana),
            Codec.DOUBLE.optionalFieldOf("swift_mana", DEFAULTS.swiftMana()).forGetter(ForbiddenArmorConfig::swiftMana),
            Codec.DOUBLE.optionalFieldOf("hover_mana", DEFAULTS.hoverMana()).forGetter(ForbiddenArmorConfig::hoverMana)
    ).apply(instance, ForbiddenArmorConfig::new));
}
