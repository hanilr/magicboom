package com.magicboom.spell.effect;

/**
 * One spell behavior, shared by every spell whose JSON names it in {@code effect}. Effects are
 * small and stateless; all numbers come from the spell in the context ({@code docs/tech.md}
 * section 3.2).
 */
@FunctionalInterface
public interface SpellEffect {
    /**
     * Runs the effect. Returns false when it found nothing to act on (no target, no room); the
     * caster then reports {@code NO_TARGET} and the cast costs nothing.
     */
    boolean apply(SpellContext context);
}
