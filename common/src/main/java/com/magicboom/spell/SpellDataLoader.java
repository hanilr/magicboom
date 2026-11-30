package com.magicboom.spell;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.magicboom.MagicBoom;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Comparator;
import java.util.LinkedHashMap;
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
}
