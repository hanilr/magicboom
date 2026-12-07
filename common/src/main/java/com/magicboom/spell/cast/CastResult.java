package com.magicboom.spell.cast;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * The outcome of one cast attempt. The server sends it back to the caster as feedback; every value
 * except {@link #SUCCESS} has a message under {@code message.magicboom.cast.<name>}.
 */
public enum CastResult implements StringRepresentable {
    SUCCESS,
    // The text contains something other than Latin letters A-Z; no mana and no damage.
    INVALID_INPUT,
    // A well-formed word that is no known incantation; costs health, not mana.
    MISTYPE,
    DISABLED,
    NOT_LEARNED,
    ON_COOLDOWN,
    NO_MANA,
    // The spell was allowed but found nothing to act on, so it cost nothing.
    NO_TARGET,
    // The spell a book or wand was asked to cast is not loaded or cannot be cast from it.
    UNAVAILABLE,
    // The wand has no durability left; it must be repaired before it casts again.
    WAND_BROKEN,
    // Blink is showing where it leads; casting again jumps. Nothing is paid.
    AIMING;

    public static final Codec<CastResult> CODEC = StringRepresentable.fromEnum(CastResult::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String translationKey() {
        return "message.magicboom.cast." + getSerializedName();
    }
}
