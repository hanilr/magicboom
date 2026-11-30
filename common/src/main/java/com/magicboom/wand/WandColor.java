package com.magicboom.wand;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * A wand's color; it decides the third spell, a wand-only {@code bolt} variant
 * ({@code docs/design.md} section 4). Its meaning is datapack data
 * ({@code data/magicboom/wand_parts/color_<name>.json}); the tint only colors the placeholder tip.
 */
public enum WandColor implements StringRepresentable {
    RED(0xC0392B),
    BLUE(0x2E5FC0),
    GREEN(0x2E7D32),
    YELLOW(0xF2C300),
    WHITE(0xF5F5F5),
    BLACK(0x1C1C1C),
    PURPLE(0x7B3FA0);

    public static final Codec<WandColor> CODEC = StringRepresentable.fromEnum(WandColor::values);

    private final int tint;

    WandColor(int tint) {
        this.tint = tint;
    }

    /**
     * The RGB color the wand's tip is drawn in.
     */
    public int tint() {
        return tint;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
