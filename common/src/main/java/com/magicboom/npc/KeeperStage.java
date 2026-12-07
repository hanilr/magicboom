package com.magicboom.npc;

import java.util.Locale;

/**
 * The stages of the Keeper's dialogue ({@code docs/dialogue.md} section 1). The stored stage is
 * the furthest point a player has reached; the names are the lowercase forms used in saves, in
 * payloads, and in language keys ({@code dialogue.magicboom.keeper.<name>}).
 */
public enum KeeperStage {
    FIRST_MEETING,
    EXPLANATION,
    JOIN_OFFER,
    REFUSE,
    ACCEPT,
    TAUGHT,
    MATERIALS_PARTIAL,
    MATERIALS_DELIVERED,
    PORTAL_BUILT,
    PORTAL_ACTIVATED,
    RETURN,
    // The Keeper's other face, once every school is mastered. Never stored (see KeeperService).
    DARK_CALL,
    DARK_PRICE,
    DARK_LESSON;

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Parses a stored name; an unknown or missing name falls back to {@link #FIRST_MEETING}, so a
     * hand-edited or newer save starts the dialogue over instead of failing.
     */
    public static KeeperStage byName(String name) {
        for (KeeperStage stage : values()) {
            if (stage.serializedName().equals(name)) {
                return stage;
            }
        }
        return FIRST_MEETING;
    }
}
