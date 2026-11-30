package com.magicboom.client;

import com.magicboom.mana.ManaRegen;
import net.minecraft.resources.ResourceLocation;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Number and key formatting for the book screen. Plain string work, so it is unit tested; the
 * words around the numbers come from the language file.
 */
public final class BookText {
    private BookText() {
    }

    /**
     * A power multiplier with one or two decimals, as {@code docs/books.md} writes them: 0.8, 1.0,
     * 1.25.
     */
    public static String multiplier(double value) {
        BigDecimal rounded = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros();
        return rounded.scale() < 1 ? rounded.setScale(1).toPlainString() : rounded.toPlainString();
    }

    /**
     * A cooldown in seconds without needless decimals: 1, 12, 1.5.
     */
    public static String seconds(int ticks) {
        BigDecimal seconds = BigDecimal.valueOf(ticks).divide(BigDecimal.valueOf(ManaRegen.TICKS_PER_SECOND));
        return seconds.stripTrailingZeros().toPlainString();
    }

    /**
     * The language key of a spell's description ({@code docs/tech.md} section 1.1).
     */
    public static String descriptionKey(ResourceLocation spell) {
        return "spell." + spell.getNamespace() + "." + spell.getPath() + ".desc";
    }
}
