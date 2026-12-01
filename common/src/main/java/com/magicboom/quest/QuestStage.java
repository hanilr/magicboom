package com.magicboom.quest;

import java.util.Locale;
import java.util.Optional;

/**
 * Where a player stands in one school's quest chain ({@code docs/world.md} section 5.3): not met the
 * master yet, working on one of the three trials, or done with all of them.
 */
public enum QuestStage {
    NONE,
    ENTRY,
    KNOWLEDGE,
    MASTERY,
    MASTERED;

    public String serializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * The stage with this saved name; an unknown name (a hand-edited save) is {@link #NONE}.
     */
    public static QuestStage byName(String name) {
        for (QuestStage stage : values()) {
            if (stage.serializedName().equals(name)) {
                return stage;
            }
        }
        return NONE;
    }

    /**
     * Whether this is one of the three trials.
     */
    public boolean isTrial() {
        return this == ENTRY || this == KNOWLEDGE || this == MASTERY;
    }

    /**
     * The stage that follows a finished trial; empty for {@link #NONE} and {@link #MASTERED}.
     */
    public Optional<QuestStage> next() {
        return switch (this) {
            case ENTRY -> Optional.of(KNOWLEDGE);
            case KNOWLEDGE -> Optional.of(MASTERY);
            case MASTERY -> Optional.of(MASTERED);
            default -> Optional.empty();
        };
    }
}
