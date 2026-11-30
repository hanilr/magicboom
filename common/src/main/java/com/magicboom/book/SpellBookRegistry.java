package com.magicboom.book;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Holds every loaded spell book. The contents are replaced as a whole on every datapack reload;
 * {@link #version()} changes each time, so the server can tell clients the books changed.
 */
public final class SpellBookRegistry {
    public static final SpellBookRegistry INSTANCE = new SpellBookRegistry();

    private volatile Map<ResourceLocation, SpellBook> byId = Map.of();
    private volatile int version;

    private SpellBookRegistry() {
    }

    public void replaceAll(Collection<SpellBook> books) {
        Map<ResourceLocation, SpellBook> ids = new LinkedHashMap<>();
        books.forEach(book -> ids.put(book.id(), book));
        this.byId = Map.copyOf(ids);
        this.version++;
    }

    public Optional<SpellBook> get(ResourceLocation id) {
        return Optional.ofNullable(byId.get(id));
    }

    public Collection<SpellBook> all() {
        return byId.values();
    }

    public int version() {
        return version;
    }
}
