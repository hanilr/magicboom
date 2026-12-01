package com.magicboom.quest;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A school master's dialogue ({@code docs/dialogue.md} section 2) as a pure state machine. The
 * first meeting greets the player and gives the Trial of Entry; after that the master repeats the
 * current trial, offers "turn in" once it is ready, thanks the player after a turn-in, and has one
 * line for a mastered school.
 */
public final class MasterDialogue {
    public static final String CONTINUE = "continue";
    public static final String TURN_IN = "turn_in";
    public static final String LEAVE = "leave";

    public enum Stage {
        GREETING,
        ENTRY,
        KNOWLEDGE,
        MASTERY,
        TURNED_IN,
        MASTERED;

        public String serializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * What a choice leads to: whether to turn the current trial in, and the next screen (empty
     * closes the dialogue).
     */
    public record Outcome(boolean turnIn, Optional<Stage> next) {
    }

    private MasterDialogue() {
    }

    /**
     * The screen for a quest stage: the trial's own line, or the mastered line.
     */
    public static Stage forQuest(QuestStage stage) {
        return switch (stage) {
            case NONE, ENTRY -> Stage.ENTRY;
            case KNOWLEDGE -> Stage.KNOWLEDGE;
            case MASTERY -> Stage.MASTERY;
            case MASTERED -> Stage.MASTERED;
        };
    }

    /**
     * The screen shown when the player talks to the master: the greeting on the first meeting
     * (quest not started), otherwise the current trial.
     */
    public static Stage open(QuestStage before) {
        return before == QuestStage.NONE ? Stage.GREETING : forQuest(before);
    }

    /**
     * The buttons of a screen. A trial screen offers "turn in" only when the trial is ready.
     */
    public static List<String> options(Stage stage, boolean ready) {
        return switch (stage) {
            case GREETING, TURNED_IN -> List.of(CONTINUE);
            case ENTRY, KNOWLEDGE, MASTERY -> ready ? List.of(TURN_IN, LEAVE) : List.of(LEAVE);
            case MASTERED -> List.of(LEAVE);
        };
    }

    /**
     * Applies a choice made on the screen showing {@code shown} (with "turn in" offered or not);
     * empty when that choice was not on the screen.
     */
    public static Optional<Outcome> choose(Stage shown, boolean offeredTurnIn, String option, QuestStage current) {
        if (!options(shown, offeredTurnIn).contains(option)) {
            return Optional.empty();
        }
        return Optional.of(switch (option) {
            case TURN_IN -> new Outcome(true, Optional.of(Stage.TURNED_IN));
            case CONTINUE -> new Outcome(false, Optional.of(forQuest(current)));
            default -> new Outcome(false, Optional.empty());
        });
    }
}
