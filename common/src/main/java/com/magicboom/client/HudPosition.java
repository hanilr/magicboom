package com.magicboom.client;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * Where the mana bar is drawn ({@code docs/systems.md} section 3).
 */
public enum HudPosition implements StringRepresentable {
    TOP_LEFT,
    TOP_CENTER,
    BOTTOM_LEFT,
    BOTTOM_CENTER,
    // One row above the vanilla experience bar.
    ABOVE_HOTBAR;

    public static final Codec<HudPosition> CODEC = StringRepresentable.fromEnum(HudPosition::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
