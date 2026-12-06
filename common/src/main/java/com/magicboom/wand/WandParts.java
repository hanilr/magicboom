package com.magicboom.wand;

import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Holds every loaded wand part, keyed like {@code size_mini}. Replaced as a whole on every
 * datapack reload; {@link #version()} changes each time so clients can be told.
 */
public final class WandParts {
    public static final WandParts INSTANCE = new WandParts();

    private volatile Map<String, WandPart> byKey = Map.of();
    private volatile int version;

    private WandParts() {
    }

    public void replaceAll(Collection<WandPart> parts) {
        Map<String, WandPart> keys = new LinkedHashMap<>();
        parts.forEach(part -> keys.put(part.key(), part));
        ForbiddenWandItem.parts().forEach(part -> keys.put(part.key(), part));
        this.byKey = Map.copyOf(keys);
        this.version++;
    }

    public Optional<WandPart> get(WandPart.Kind kind, String name) {
        return Optional.ofNullable(byKey.get(WandPart.key(kind, name)));
    }

    public Optional<WandPart> size(WandSize size) {
        return get(WandPart.Kind.SIZE, size.getSerializedName());
    }

    public Optional<WandPart> texture(WandTexture texture) {
        return get(WandPart.Kind.TEXTURE, texture.getSerializedName());
    }

    public Optional<WandPart> color(WandColor color) {
        return get(WandPart.Kind.COLOR, color.getSerializedName());
    }

    /**
     * The wand's three parts in spell order (size, texture, color); empty where a part is missing.
     */
    public List<Optional<WandPart>> parts(WandItem wand) {
        return List.of(get(WandPart.Kind.SIZE, wand.partName(WandPart.Kind.SIZE)),
                get(WandPart.Kind.TEXTURE, wand.partName(WandPart.Kind.TEXTURE)),
                get(WandPart.Kind.COLOR, wand.partName(WandPart.Kind.COLOR)));
    }

    /**
     * The wand's three spells in slot order; empty where the part file is missing.
     */
    public List<Optional<ResourceLocation>> spells(WandItem wand) {
        return parts(wand).stream().map(part -> part.map(WandPart::spell)).toList();
    }

    public Collection<WandPart> all() {
        return byKey.values();
    }

    public int version() {
        return version;
    }
}
