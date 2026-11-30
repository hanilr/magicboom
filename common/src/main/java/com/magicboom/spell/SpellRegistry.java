package com.magicboom.spell;

import com.magicboom.MagicBoom;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Holds every loaded spell and answers lookups by id and by incantation. The contents are replaced
 * as a whole on every datapack reload.
 */
public final class SpellRegistry {
    public static final SpellRegistry INSTANCE = new SpellRegistry();

    private static final Logger LOGGER = LoggerFactory.getLogger(MagicBoom.MOD_ID + "/spells");

    // Verbal casting only accepts Latin letters A-Z; anything else is rejected before the lookup.
    private static final Pattern INCANTATION = Pattern.compile("[A-Za-z]+");

    private volatile Map<ResourceLocation, Spell> byId = Map.of();
    private volatile Map<String, Spell> byIncantation = Map.of();
    // Changes on every replace, so the server can tell clients that spells were reloaded.
    private volatile int version;

    private SpellRegistry() {
    }

    /**
     * Replaces the whole registry after a reload.
     */
    public void replaceAll(Collection<Spell> spells) {
        Map<ResourceLocation, Spell> ids = new LinkedHashMap<>();
        Map<String, Spell> names = new LinkedHashMap<>();

        for (Spell spell : spells) {
            ids.put(spell.id(), spell);
            spell.displayName().flatMap(SpellRegistry::normalizeIncantation).ifPresent(name -> {
                Spell previous = names.putIfAbsent(name, spell);
                if (previous != null && !previous.id().equals(spell.id())) {
                    LOGGER.warn("Spell {} reuses the incantation of {}; keeping {}.",
                            spell.id(), previous.id(), previous.id());
                }
            });
        }

        this.byId = Map.copyOf(ids);
        this.byIncantation = Map.copyOf(names);
        this.version++;
    }

    public int version() {
        return version;
    }

    public Optional<Spell> get(ResourceLocation id) {
        return Optional.ofNullable(byId.get(id));
    }

    /**
     * Looks up a spell by the word the player typed.
     */
    public Optional<Spell> byIncantation(String typed) {
        return normalizeIncantation(typed).map(byIncantation::get);
    }

    public Collection<Spell> all() {
        return byId.values();
    }

    /**
     * Trims and lowercases a typed incantation. Returns empty when the input is not plain Latin
     * letters A-Z, which is how mistyped or foreign characters are rejected.
     */
    public static Optional<String> normalizeIncantation(String typed) {
        String trimmed = typed.trim();
        if (!INCANTATION.matcher(trimmed).matches()) {
            return Optional.empty();
        }
        return Optional.of(trimmed.toLowerCase(Locale.ROOT));
    }
}
