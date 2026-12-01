package com.magicboom.spell.cast;

import com.magicboom.config.ServerConfig;
import com.magicboom.data.PlayerData;
import com.magicboom.mana.ManaPool;
import com.magicboom.mana.ManaRegen;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellSource;

import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * Decides whether a verbal, book, or wand cast may go ahead, without touching the world. Every check reads plain
 * values, so the whole chain is covered by unit tests; {@code SpellCaster} applies the result.
 */
public final class CastCheck {
    private CastCheck() {
    }

    /**
     * The result of the checks, the spell they resolved to (when the word matched one), and the
     * seconds left on its cooldown (only set for {@link CastResult#ON_COOLDOWN}).
     */
    public record Outcome(CastResult result, Optional<Spell> spell, int cooldownSeconds) {
        static Outcome of(CastResult result) {
            return new Outcome(result, Optional.empty(), 0);
        }

        static Outcome of(CastResult result, Spell spell) {
            return new Outcome(result, Optional.of(spell), 0);
        }
    }

    /**
     * Runs the verbal cast checks in order; the first one that fails decides the result.
     *
     * @param now current overworld game time, the clock cooldown ends are stored in
     */
    public static Outcome verbal(String typed, SpellRegistry registry, PlayerData data, ManaPool mana,
                                 ServerConfig config, long now) {
        return verbal(typed, registry, data, mana, config, now, Spell::manaCost);
    }

    /**
     * Like {@link #verbal(String, SpellRegistry, PlayerData, ManaPool, ServerConfig, long)}, with what
     * each spell costs this caster (worn uniform discounts).
     */
    public static Outcome verbal(String typed, SpellRegistry registry, PlayerData data, ManaPool mana,
                                 ServerConfig config, long now, ToDoubleFunction<Spell> cost) {
        if (SpellRegistry.normalizeIncantation(typed).isEmpty()) {
            return Outcome.of(CastResult.INVALID_INPUT);
        }
        Optional<Spell> found = registry.byIncantation(typed);
        if (found.isEmpty()) {
            return Outcome.of(CastResult.MISTYPE);
        }
        Spell spell = found.get();
        if (config.isDisabled(spell.id())) {
            return Outcome.of(CastResult.DISABLED, spell);
        }
        // A spell without the verbal path has no incantation in valid data; treat it as unknown.
        if (!spell.castableFrom(SpellSource.VERBAL)) {
            return Outcome.of(CastResult.MISTYPE);
        }
        if (!data.hasLearned(spell.baseId())) {
            return Outcome.of(CastResult.NOT_LEARNED, spell);
        }
        long cooldownEnd = data.cooldownEnd(spell.baseId());
        if (cooldownEnd > now) {
            return new Outcome(CastResult.ON_COOLDOWN, Optional.of(spell), secondsRemaining(cooldownEnd, now));
        }
        if (!mana.canSpend(cost.applyAsDouble(spell))) {
            return Outcome.of(CastResult.NO_MANA, spell);
        }
        return Outcome.of(CastResult.SUCCESS, spell);
    }

    /**
     * Runs the book cast checks. A book speaks the spell itself, so there is no learned check
     * ({@code docs/design.md} section 3); everything else matches verbal casting.
     *
     * @param spell the spell of the selected entry, empty when it is not loaded
     */
    public static Outcome book(Optional<Spell> spell, PlayerData data, ManaPool mana, ServerConfig config, long now) {
        return book(spell, data, mana, config, now, Spell::manaCost);
    }

    /**
     * Like {@link #book(Optional, PlayerData, ManaPool, ServerConfig, long)}, with what the spell
     * costs this caster.
     */
    public static Outcome book(Optional<Spell> spell, PlayerData data, ManaPool mana, ServerConfig config, long now,
                               ToDoubleFunction<Spell> cost) {
        if (spell.isEmpty()) {
            return Outcome.of(CastResult.UNAVAILABLE);
        }
        Spell found = spell.get();
        if (config.isDisabled(found.id())) {
            return Outcome.of(CastResult.DISABLED, found);
        }
        if (!found.castableFrom(SpellSource.BOOK)) {
            return Outcome.of(CastResult.UNAVAILABLE, found);
        }
        // A variant shares its parent's cooldown timer.
        long cooldownEnd = data.cooldownEnd(found.baseId());
        if (cooldownEnd > now) {
            return new Outcome(CastResult.ON_COOLDOWN, Optional.of(found), secondsRemaining(cooldownEnd, now));
        }
        if (!mana.canSpend(cost.applyAsDouble(found))) {
            return Outcome.of(CastResult.NO_MANA, found);
        }
        return Outcome.of(CastResult.SUCCESS, found);
    }

    /**
     * Runs the wand cast checks: like a book, plus the learned check, since a wand only casts
     * learned spells ({@code docs/design.md} section 5). A variant counts as learned with its
     * parent. Durability is checked by the caller before this.
     *
     * @param spell the spell of the wand's active slot, empty when it is not loaded
     */
    public static Outcome wand(Optional<Spell> spell, PlayerData data, ManaPool mana, ServerConfig config, long now) {
        return wand(spell, data, mana, config, now, Spell::manaCost);
    }

    /**
     * Like {@link #wand(Optional, PlayerData, ManaPool, ServerConfig, long)}, with what the spell
     * costs this caster.
     */
    public static Outcome wand(Optional<Spell> spell, PlayerData data, ManaPool mana, ServerConfig config, long now,
                               ToDoubleFunction<Spell> cost) {
        if (spell.isEmpty()) {
            return Outcome.of(CastResult.UNAVAILABLE);
        }
        Spell found = spell.get();
        if (config.isDisabled(found.id())) {
            return Outcome.of(CastResult.DISABLED, found);
        }
        if (!found.castableFrom(SpellSource.WAND)) {
            return Outcome.of(CastResult.UNAVAILABLE, found);
        }
        if (!data.hasLearned(found.baseId())) {
            return Outcome.of(CastResult.NOT_LEARNED, found);
        }
        long cooldownEnd = data.cooldownEnd(found.baseId());
        if (cooldownEnd > now) {
            return new Outcome(CastResult.ON_COOLDOWN, Optional.of(found), secondsRemaining(cooldownEnd, now));
        }
        if (!mana.canSpend(cost.applyAsDouble(found))) {
            return Outcome.of(CastResult.NO_MANA, found);
        }
        return Outcome.of(CastResult.SUCCESS, found);
    }

    /**
     * Whole seconds until the cooldown ends, rounded up so "1 s" is shown until it is really over.
     */
    public static int secondsRemaining(long cooldownEnd, long now) {
        long ticks = cooldownEnd - now;
        if (ticks <= 0) {
            return 0;
        }
        return (int) ((ticks + ManaRegen.TICKS_PER_SECOND - 1) / ManaRegen.TICKS_PER_SECOND);
    }
}
