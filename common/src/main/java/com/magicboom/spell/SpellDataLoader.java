package com.magicboom.spell;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.magicboom.MagicBoom;
import com.magicboom.spell.effect.SpellEffects;
import com.magicboom.spell.effect.StatusEffects;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads every {@code data/<namespace>/spells/<name>.json} file into the spell registry. Datapacks
 * can override or add spells by using the same directory.
 */
public final class SpellDataLoader extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "spells";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/spells");

    public SpellDataLoader() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, Spell> loaded = new LinkedHashMap<>();

        // Sorting by file name keeps duplicate handling deterministic across reloads.
        // A file with any error is skipped as a whole: result() drops the partial value that
        // resultOrPartial would keep, so a half-read spell never reaches the registry.
        files.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                .forEach(entry -> Spell.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                        .ifError(error -> LOGGER.error("Skipping spell file {}: {}", entry.getKey(), error.message()))
                        .result()
                        .filter(spell -> {
                            List<String> missing = missingReferences(spell);
                            if (!missing.isEmpty()) {
                                LOGGER.error("Skipping spell file {}: {}", entry.getKey(), String.join("; ", missing));
                            }
                            return missing.isEmpty();
                        })
                        .ifPresent(spell -> {
                            if (!spell.id().equals(entry.getKey())) {
                                LOGGER.warn("Spell file {} declares id {}; registering it under the declared id.",
                                        entry.getKey(), spell.id());
                            }
                            Spell previous = loaded.put(spell.id(), spell);
                            if (previous != null) {
                                LOGGER.warn("Duplicate spell id {}; the last definition wins.", spell.id());
                            }
                        }));

        SpellRegistry.INSTANCE.replaceAll(loaded.values());
        LOGGER.info("Loaded {} spells.", loaded.size());
    }

    /**
     * Lists the ids a spell names that do not exist in this game: its effect, its palette sound,
     * its status effects, and its particle. The codec cannot check these, because they depend on registered content.
     */
    private static List<String> missingReferences(Spell spell) {
        List<String> missing = new ArrayList<>();
        if (SpellEffects.get(spell.effect()).isEmpty()) {
            missing.add("unknown effect " + spell.effect());
        }
        if (SpellSounds.resolve(spell.sound()).isEmpty()) {
            missing.add("unknown sound palette key " + spell.sound());
        }
        spell.statusEffects().stream()
                .filter(effect -> !StatusEffects.exists(effect))
                .forEach(effect -> missing.add("unknown status effect " + effect.id()));
        spell.particle().ifPresent(id -> {
            if (!(BuiltInRegistries.PARTICLE_TYPE.get(id) instanceof SimpleParticleType)) {
                missing.add("unknown or non-simple particle " + id);
            }
        });
        return missing;
    }
}
