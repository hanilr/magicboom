package com.magicboom.wand;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * A wand's texture; it decides the second spell ({@code docs/design.md} section 4). Its meaning is
 * datapack data ({@code data/magicboom/wand_parts/texture_<name>.json}).
 */
public enum WandTexture implements StringRepresentable {
    THIN,
    THICK,
    BRANCHY,
    SMOOTH;

    public static final Codec<WandTexture> CODEC = StringRepresentable.fromEnum(WandTexture::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
