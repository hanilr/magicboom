package com.magicboom.book;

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
import java.util.List;
import java.util.Map;

/**
 * Reads every {@code data/<namespace>/spell_books/<name>.json} file into the book registry.
 * Registered after the spell loader, so books can be checked against the spells just loaded.
 */
public final class SpellBookLoader extends SimpleJsonResourceReloadListener {
    public static final String DIRECTORY = "spell_books";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/books");

    public SpellBookLoader() {
        super(GSON, DIRECTORY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, SpellBook> loaded = new LinkedHashMap<>();

        // Same rules as the spell loader: deterministic order, and a file with any error is skipped.
        files.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                .forEach(entry -> SpellBook.CODEC.parse(JsonOps.INSTANCE, entry.getValue())
                        .ifError(error -> LOGGER.error("Skipping spell book file {}: {}", entry.getKey(), error.message()))
                        .result()
                        .filter(book -> {
                            List<String> problems = book.invalidEntries(SpellRegistry.INSTANCE);
                            if (!problems.isEmpty()) {
                                LOGGER.error("Skipping spell book file {}: {}", entry.getKey(), String.join("; ", problems));
                            }
                            return problems.isEmpty();
                        })
                        .ifPresent(book -> {
                            List<ResourceLocation> hidden = book.nonBookEntries(SpellRegistry.INSTANCE);
                            if (!hidden.isEmpty()) {
                                LOGGER.warn("Spell book {} lists spells that cannot be cast from a book; they are hidden: {}",
                                        book.id(), hidden);
                            }
                            if (loaded.put(book.id(), book) != null) {
                                LOGGER.warn("Duplicate spell book id {}; the last definition wins.", book.id());
                            }
                        }));

        SpellBookRegistry.INSTANCE.replaceAll(loaded.values());
        LOGGER.info("Loaded {} spell books.", loaded.size());
    }
}
