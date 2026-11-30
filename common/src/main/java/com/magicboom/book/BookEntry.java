package com.magicboom.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

/**
 * One spell written in a book, and the power level the book casts it at.
 */
public record BookEntry(ResourceLocation spell, CastLevel castLevel) {
    public static final Codec<BookEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("spell").forGetter(BookEntry::spell),
            CastLevel.CODEC.fieldOf("cast_level").forGetter(BookEntry::castLevel)
    ).apply(instance, BookEntry::new));
}
