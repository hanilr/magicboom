package com.magicboom.rune;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * A rune set into one learned spell at the rune table. A spell holds one; it changes every cast of
 * that spell by the player, spoken, from a wand or from a book.
 */
public enum Rune implements StringRepresentable {
    /** Stronger effect. */
    POWER,
    /** Longer range and wider area. */
    REACH,
    /** Costs less mana. */
    THRIFT,
    /** Shorter cooldown. */
    HASTE;

    public static final double POWER_MULTIPLIER = 1.25;
    public static final double REACH_MULTIPLIER = 1.35;
    public static final double THRIFT_MULTIPLIER = 0.7;
    public static final double HASTE_MULTIPLIER = 0.7;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
