package com.magicboom.spell;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * How a spell finds what it affects.
 */
public enum SpellTarget implements StringRepresentable {
    PROJECTILE("projectile"),
    RAYCAST("raycast"),
    TARGET("target"),
    AREA("area"),
    GROUND("ground"),
    SELF("self"),
    SUMMON("summon");

    public static final Codec<SpellTarget> CODEC = StringRepresentable.fromEnum(SpellTarget::values);

    private final String name;

    SpellTarget(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
