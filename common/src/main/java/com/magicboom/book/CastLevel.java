package com.magicboom.book;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Which end of a book's power range an entry casts at ({@code docs/books.md} section 1). Written
 * in upper case in JSON, as in {@code docs/tech.md} section 1.2.
 */
public enum CastLevel implements StringRepresentable {
    LOWEST,
    MAX;

    public static final Codec<CastLevel> CODEC = StringRepresentable.fromEnum(CastLevel::values);

    @Override
    public String getSerializedName() {
        return name();
    }
}
