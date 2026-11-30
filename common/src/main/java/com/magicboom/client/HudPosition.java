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
    // Over the vanilla experience bar while the mana bar shows.
    ABOVE_HOTBAR,
    // Right of the hotbar; clear of hearts, hunger, and experience in survival.
    BESIDE_HOTBAR;

    public static final Codec<HudPosition> CODEC = StringRepresentable.fromEnum(HudPosition::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
