package com.magicboom.learning;

import com.magicboom.MagicBoom;
import net.minecraft.resources.ResourceLocation;

/**
 * Where a player learned a spell from ({@code docs/design.md} section 5). Sources are plain values,
 * so a new one (the Keeper, a school master, the Wandering Mage, the dark pact) is a new constant,
 * not a change to spells or to {@link Learning}.
 *
 * @param id       names the source in logs and future statistics
 * @param grantsXp whether learning from it gives the learn XP ({@code docs/balance.md} section 2)
 */
public record LearningSource(ResourceLocation id, boolean grantsXp) {
    /**
     * An operator's {@code /magicboom learn}; an admin tool, so it gives no XP.
     */
    public static final LearningSource COMMAND = new LearningSource(MagicBoom.id("command"), false);

    /**
     * The Keeper teaching {@code Lux} at a black shrine; gives the learn XP.
     */
    public static final LearningSource KEEPER = new LearningSource(MagicBoom.id("keeper"), true);

    /**
     * The Island Guardian teaching {@code Pervenire} on the Regnum hub; gives the learn XP.
     */
    public static final LearningSource ISLAND_GUARDIAN = new LearningSource(MagicBoom.id("island_guardian"), true);
}
