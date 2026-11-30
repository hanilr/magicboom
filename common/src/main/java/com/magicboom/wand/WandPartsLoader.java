package com.magicboom.wand;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellRegistry;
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
 * Reads every {@code data/<namespace>/wand_parts/<name>.json} file into {@link WandParts}.
 * Registered after the spell loader, so a part naming a spell that is not loaded can be reported.
 * Such a part still loads: its wand slot answers "unavailable" until the spell exists.
 */
public final class WandPartsLoader extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "wand_parts";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/wands");

    public WandPartsLoader() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<String, WandPart> loaded = new LinkedHashMap<>();

        // Same rules as the other loaders: deterministic order, and a file with any error is skipped.
        files.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                .forEach(entry -> WandPart.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                        .ifError(error -> LOGGER.error("Skipping wand part file {}: {}", entry.getKey(), error.message()))
                        .result()
                        .ifPresent(part -> {
                            if (SpellRegistry.INSTANCE.get(part.spell()).isEmpty()) {
                                LOGGER.warn("Wand part {} names spell {}, which is not loaded.", part.key(), part.spell());
                            }
                            if (loaded.put(part.key(), part) != null) {
                                LOGGER.warn("Duplicate wand part {}; the last definition wins.", part.key());
                            }
                        }));

        for (WandPart.Kind kind : WandPart.Kind.values()) {
            for (String name : kind.names()) {
                if (!loaded.containsKey(WandPart.key(kind, name))) {
                    LOGGER.warn("No wand part for {}; wands with it cannot cast that slot or be crafted.", WandPart.key(kind, name));
                }
            }
        }
        WandParts.INSTANCE.replaceAll(loaded.values());
        LOGGER.info("Loaded {} wand parts.", loaded.size());
    }
}
