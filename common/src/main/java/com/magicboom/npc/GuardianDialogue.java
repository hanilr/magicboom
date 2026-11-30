package com.magicboom.npc;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The Island Guardian's dialogue ({@code docs/dialogue.md} section 1b) as a pure state machine.
 * Whether the player already knows {@code Pervenire} is all it needs: a newcomer is greeted and
 * offered the spell; a player who knows it hears a short return line.
 */
public final class GuardianDialogue {
    public static final String CONTINUE = "continue";
    public static final String LEARN = "learn";
    public static final String LEAVE = "leave";

    public enum Stage {
        GREETING,
        OFFER,
        TAUGHT,
        RETURN;

        public String serializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What a choice leads to: whether to teach the spell, and the next screen (empty closes). */
    public record Outcome(boolean teach, Optional<Stage> next) {
    }

    private GuardianDialogue() {
    }

    public static List<String> options(Stage stage) {
        return switch (stage) {
            case GREETING -> List.of(CONTINUE);
            case OFFER -> List.of(LEARN, LEAVE);
            default -> List.of(LEAVE);
        };
    }

    public static Stage open(boolean knowsGlide) {
        return knowsGlide ? Stage.RETURN : Stage.GREETING;
    }

    /**
     * Applies a choice made on the screen showing {@code shown}; empty when it was not offered.
     */
    public static Optional<Outcome> choose(Stage shown, String option) {
        if (!options(shown).contains(option)) {
            return Optional.empty();
        }
        if (option.equals(LEAVE)) {
            return Optional.of(new Outcome(false, Optional.empty()));
        }
        return Optional.of(switch (shown) {
            case GREETING -> new Outcome(false, Optional.of(Stage.OFFER));
            case OFFER -> new Outcome(true, Optional.of(Stage.TAUGHT));
            default -> new Outcome(false, Optional.empty());
        });
    }
}
