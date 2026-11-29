package com.magicboom.spell;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * The six schools of magic. A spell belongs to exactly one school.
 */
public enum SpellSchool implements StringRepresentable {
    IGNIS("ignis"),
    TERRA("terra"),
    AER("aer"),
    LUMEN("lumen"),
    ARCANUM("arcanum"),
    UMBRA("umbra");

    public static final Codec<SpellSchool> CODEC = StringRepresentable.fromEnum(SpellSchool::values);

    private final String name;

    SpellSchool(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
