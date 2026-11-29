package com.magicboom.spell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

/**
 * A status effect a spell applies on hit, such as slowness or poison.
 */
public record StatusEffectSpec(ResourceLocation id, int durationTicks, int amplifier) {
    public static final Codec<StatusEffectSpec> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(StatusEffectSpec::id),
            Codec.INT.optionalFieldOf("duration_ticks", 0).forGetter(StatusEffectSpec::durationTicks),
            Codec.INT.optionalFieldOf("amplifier", 0).forGetter(StatusEffectSpec::amplifier)
    ).apply(instance, StatusEffectSpec::new));
}
