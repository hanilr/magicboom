package com.magicboom.spell;

import net.minecraft.resources.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The sound palette from {@code docs/systems.md} section 4: spell JSON names a palette key, and
 * the key maps to a vanilla sound until custom sounds are added. Ids are kept as plain resource
 * locations and looked up in the sound registry only when played.
 */
public final class SpellSounds {
    /**
     * Played to the caster when a cast fails.
     */
    public static final String FAIL = "fail";

    private static final Map<String, ResourceLocation> PALETTE = palette();

    private SpellSounds() {
    }

    private static Map<String, ResourceLocation> palette() {
        Map<String, ResourceLocation> sounds = new LinkedHashMap<>();
        sounds.put("arcane_cast", vanilla("entity.evoker.cast_spell"));
        sounds.put("fire_cast", vanilla("item.firecharge.use"));
        sounds.put("ice_cast", vanilla("block.powder_snow.place"));
        sounds.put("lightning_cast", vanilla("entity.lightning_bolt.impact"));
        sounds.put("dark_cast", vanilla("entity.wither.shoot"));
        sounds.put("heal_cast", vanilla("block.beacon.activate"));
        sounds.put("shield_cast", vanilla("item.shield.block"));
        sounds.put("teleport_cast", vanilla("entity.enderman.teleport"));
        sounds.put("summon_cast", vanilla("entity.evoker.prepare_summon"));
        sounds.put("light_cast", vanilla("block.amethyst_block.chime"));
        sounds.put("wind_cast", vanilla("entity.breeze.shoot"));
        sounds.put("earth_cast", vanilla("block.deepslate.break"));
        sounds.put(FAIL, vanilla("block.note_block.bass"));
        sounds.put("mistype", vanilla("entity.player.hurt"));
        return Map.copyOf(sounds);
    }

    private static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static Optional<ResourceLocation> resolve(String key) {
        return Optional.ofNullable(PALETTE.get(key));
    }

    public static Set<String> keys() {
        return PALETTE.keySet();
    }
}
