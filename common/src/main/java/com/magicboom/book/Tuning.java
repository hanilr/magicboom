package com.magicboom.book;

import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The caster's own settings for one spell in a high tier book, each in percent of what the book
 * gives, so they can only turn a spell down. Mana falls with the average of the settings the spell
 * has; a setting a spell does not have stays at 100 and takes nothing off.
 */
public record Tuning(int power, int range, int duration) {
    public static final Tuning FULL = new Tuning(100, 100, 100);
    /** Gold (3) and up, the Forbidden Tome included. */
    public static final int MIN_TIER = 3;
    // shortcut: the floors are constants (0.6 is the coal book's lowest power), move them to the config if packs ask.
    public static final double MIN_POWER = 0.6;
    public static final int MIN_PERCENT = 50;
    public static final int POWER = 1;
    public static final int RANGE = 2;
    public static final int DURATION = 4;

    public static final Codec<Tuning> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("power").forGetter(Tuning::power),
            Codec.INT.fieldOf("range").forGetter(Tuning::range),
            Codec.INT.fieldOf("duration").forGetter(Tuning::duration)
    ).apply(instance, Tuning::new));

    public static final StreamCodec<ByteBuf, Tuning> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Tuning::power,
            ByteBufCodecs.VAR_INT, Tuning::range,
            ByteBufCodecs.VAR_INT, Tuning::duration,
            Tuning::new);

    /** Which settings mean something for this spell, as POWER | RANGE | DURATION bits. */
    public static int knobs(Spell spell) {
        boolean power = spell.damage() > 0 || spell.heal() > 0 || spell.absorb() > 0 || spell.knockback() > 0 || spell.amount() > 0;
        boolean range = spell.radius() > 0 || spell.range() > 0 && spell.target() != SpellTarget.SELF;
        boolean duration = spell.durationTicks() > 0 || !spell.statusEffects().isEmpty();
        return (power ? POWER : 0) | (range ? RANGE : 0) | (duration ? DURATION : 0);
    }

    /** The lowest power percent a book entry of this power can be turned down to. */
    public static int powerFloor(double entryPower) {
        return (int) Math.min(100, Math.ceil(MIN_POWER * 100 / entryPower));
    }

    /** These settings held inside the limits; the client's numbers are never trusted. */
    public Tuning limit(int knobs, double entryPower) {
        return new Tuning((knobs & POWER) == 0 ? 100 : Math.clamp(power, powerFloor(entryPower), 100),
                (knobs & RANGE) == 0 ? 100 : Math.clamp(range, MIN_PERCENT, 100),
                (knobs & DURATION) == 0 ? 100 : Math.clamp(duration, MIN_PERCENT, 100));
    }

    public int manaCost(int base, int knobs) {
        if (base <= 0 || knobs == 0) {
            return base;
        }
        int sum = ((knobs & POWER) == 0 ? 0 : power) + ((knobs & RANGE) == 0 ? 0 : range) + ((knobs & DURATION) == 0 ? 0 : duration);
        return Math.max(1, (int) Math.ceil(base * sum / (100.0 * Integer.bitCount(knobs))));
    }

    /** The spell with its range, duration and cost tuned; power is applied to the cast's multiplier. */
    public Spell apply(Spell spell) {
        return spell.withReach(range / 100.0).withDuration(duration / 100.0).withManaCost(manaCost(spell.manaCost(), knobs(spell)));
    }
}
