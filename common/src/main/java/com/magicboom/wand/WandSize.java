package com.magicboom.wand;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * A wand's size; it decides the first spell, the power, and the cooldown multiplier
 * ({@code docs/design.md} section 4). What each size means is datapack data
 * ({@code data/magicboom/wand_parts/size_<name>.json}); only the names are fixed, because every
 * combination is a registered item.
 */
public enum WandSize implements StringRepresentable {
    MINI,
    SMALL,
    MEDIUM,
    LARGE;

    public static final Codec<WandSize> CODEC = StringRepresentable.fromEnum(WandSize::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
