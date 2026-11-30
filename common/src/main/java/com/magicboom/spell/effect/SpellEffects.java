package com.magicboom.spell.effect;

import com.magicboom.MagicBoom;
import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Maps the {@code effect} id in spell JSON to the class that runs it. A spell whose effect id is
 * not listed here is rejected when the spell data loads.
 */
public final class SpellEffects {
    private static final Map<ResourceLocation, SpellEffect> EFFECTS = effects();

    private SpellEffects() {
    }

    private static Map<ResourceLocation, SpellEffect> effects() {
        Map<ResourceLocation, SpellEffect> effects = new LinkedHashMap<>();
        effects.put(MagicBoom.id("heal"), new HealEffect());
        return Map.copyOf(effects);
    }

    public static Optional<SpellEffect> get(ResourceLocation id) {
        return Optional.ofNullable(EFFECTS.get(id));
    }

    public static Set<ResourceLocation> ids() {
        return EFFECTS.keySet();
    }
}
