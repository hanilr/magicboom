package com.magicboom.book;

import com.magicboom.spell.Spell;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.HashMap;
import java.util.Map;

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

    // What each effect class really reads, so no slider takes mana off without weakening the spell.
    // An effect not listed (a new or a pack's own) gets whatever its numbers suggest.
    private static final Map<String, Integer> READS = reads(
            "", "cleanse dash glide recall",
            "P", "heal repair",
            "R", "disarm dispel fear pull siphon swap teleport unlock unmake",
            "D", "aegis blood_pact enchant last_stand mirror_ward pocket self_status summon_servants water_walk",
            "PR", "area_burst armor_piercing_strike beam chain lightning_strike oblivion soul_drain whirlwind",
            "PD", "thorns ward",
            "RD", "area_status barrier confuse dominate familiar levitate non_boss_status place_light plague polymorph portal sanctuary silence sleep steal_health target_status");

    private static Map<String, Integer> reads(String... groups) {
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < groups.length; i += 2) {
            int mask = (groups[i].contains("P") ? POWER : 0) | (groups[i].contains("R") ? RANGE : 0) | (groups[i].contains("D") ? DURATION : 0);
            for (String effect : groups[i + 1].split(" ")) {
                map.put(effect, mask);
            }
        }
        return map;
    }

    /** Which settings mean something for this spell, as POWER | RANGE | DURATION bits. */
    public static int knobs(Spell spell) {
        boolean power = spell.damage() > 0 || spell.heal() > 0 || spell.absorb() > 0 || spell.knockback() > 0 || spell.amount() > 0;
        boolean range = spell.radius() > 0 || spell.range() > 0;
        boolean duration = spell.durationTicks() > 0 || !spell.statusEffects().isEmpty();
        return ((power ? POWER : 0) | (range ? RANGE : 0) | (duration ? DURATION : 0))
                & READS.getOrDefault(spell.effect().getPath(), POWER | RANGE | DURATION);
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
        // Effects multiply their reach by the cast power, so divide it out: range alone sets the reach.
        return spell.withReach((double) range / power).withDuration(duration / 100.0).withManaCost(manaCost(spell.manaCost(), knobs(spell)));
    }
}
