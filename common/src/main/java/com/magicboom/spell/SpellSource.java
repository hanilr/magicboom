package com.magicboom.spell;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * A casting path that is allowed to cast a spell.
 */
public enum SpellSource implements StringRepresentable {
    VERBAL("verbal"),
    BOOK("book"),
    WAND("wand");

    public static final Codec<SpellSource> CODEC = StringRepresentable.fromEnum(SpellSource::values);

    private final String name;

    SpellSource(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
