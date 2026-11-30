package com.magicboom.client;

import com.magicboom.network.CastSpellPayload;

import java.util.regex.Pattern;

/**
 * What the cast box lets the player type. Only Latin letters A-Z fit an incantation
 * ({@code docs/design.md} section 2), so everything else is filtered out while typing; the server
 * still checks again.
 */
public final class CastInput {
    private static final Pattern LETTERS = Pattern.compile("[A-Za-z]*");

    private CastInput() {
    }

    /**
     * Returns whether the box may hold this text.
     */
    public static boolean accepts(String text) {
        return text.length() <= CastSpellPayload.MAX_LENGTH && LETTERS.matcher(text).matches();
    }

    /**
     * Returns whether pressing Enter should send the text; an empty box just closes.
     */
    public static boolean shouldSend(String text) {
        return !text.isEmpty();
    }
}
