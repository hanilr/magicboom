package com.magicboom.npc;

import java.util.List;
import java.util.Optional;

/**
 * The Keeper's dialogue as a pure state machine ({@code docs/dialogue.md} section 1). It decides
 * which stage a player sees and what a choice leads to; {@code KeeperService} carries out the
 * actions (teaching, collapsing, building) and sends the screens.
 *
 * <p>Two things decide the view: the stage the player has reached (stored per player) and the
 * state of this shrine's portal (shared by everyone). A player who joins at a shrine whose portal
 * already stands skips the material stages.
 */
public final class KeeperDialogue {
    public static final String CONTINUE = "continue";
    public static final String JOIN = "join";
    public static final String REFUSE = "refuse";
    public static final String GIVE = "give";
    public static final String LEAVE = "leave";

    /** The state of the shrine's portal. */
    public enum Portal {
        NONE,
        BUILT,
        OPEN
    }

    /** What the service must do after a choice. */
    public enum Action {
        NONE,
        /** Teach {@code Lux}, mark the player as joined, and give the shrine bonus once. */
        TEACH_LUX,
        /** Remember the refusal; collapse the shrine when it has no portal. */
        REFUSE,
        /** Take the portal materials and build the frame. */
        TAKE_MATERIALS_AND_BUILD
    }

    /** A screen: the stage whose lines are shown and the options offered under them. */
    public record View(KeeperStage stage, List<String> options) {
    }

    /**
     * The result of a choice: the stage to store for the player, whether the player has joined,
     * the action to run, and the next screen (empty closes the dialogue).
     */
    public record Outcome(KeeperStage stored, boolean joined, Action action, Optional<View> next) {
    }

    private KeeperDialogue() {
    }

    /**
     * The options shown under a stage's lines.
     */
    public static List<String> options(KeeperStage stage) {
        return switch (stage) {
            case FIRST_MEETING, EXPLANATION, ACCEPT, DARK_CALL -> List.of(CONTINUE);
            case DARK_PRICE -> List.of(GIVE, LEAVE);
            case JOIN_OFFER -> List.of(JOIN, REFUSE);
            case TAUGHT -> List.of(GIVE, LEAVE);
            default -> List.of(LEAVE);
        };
    }

    /**
     * The screen a player sees when they talk to the Keeper, or empty when the Keeper will not
     * speak to them (they refused him at this shrine).
     */
    public static Optional<View> open(KeeperStage stored, boolean joined, Portal portal, boolean refusedHere) {
        if (refusedHere) {
            return Optional.empty();
        }
        if (!joined) {
            KeeperStage stage = switch (stored) {
                case EXPLANATION, JOIN_OFFER -> stored;
                default -> KeeperStage.FIRST_MEETING;
            };
            return Optional.of(view(stage));
        }
        if (stored == KeeperStage.ACCEPT) {
            return Optional.of(view(KeeperStage.ACCEPT));
        }
        return Optional.of(view(joinedStage(stored, portal)));
    }

    /**
     * The stage to store when a player sees a view: the furthest stage reached so far.
     */
    public static KeeperStage storedAfterViewing(KeeperStage stored, KeeperStage shown) {
        // Never backwards: a shrine whose portal is only built does not undo an opened one.
        boolean portalStage = shown == KeeperStage.PORTAL_BUILT || shown == KeeperStage.PORTAL_ACTIVATED;
        return portalStage && shown.ordinal() > stored.ordinal() ? shown : stored;
    }

    /**
     * Applies a choice made on the screen showing {@code shown}. Returns empty when the option was
     * not offered there, so the choice is ignored.
     */
    public static Optional<Outcome> choose(KeeperStage shown, String option, KeeperStage stored, boolean joined, Portal portal,
                                           boolean hasMaterials) {
        if (!options(shown).contains(option)) {
            return Optional.empty();
        }
        if (option.equals(LEAVE)) {
            return Optional.of(new Outcome(stored, joined, Action.NONE, Optional.empty()));
        }
        return Optional.of(switch (shown) {
            case FIRST_MEETING -> show(KeeperStage.EXPLANATION, false, Action.NONE);
            case EXPLANATION -> show(KeeperStage.JOIN_OFFER, false, Action.NONE);
            case JOIN_OFFER -> option.equals(JOIN)
                    ? show(KeeperStage.ACCEPT, true, Action.TEACH_LUX)
                    : show(KeeperStage.REFUSE, false, Action.REFUSE);
            case ACCEPT -> {
                KeeperStage next = joinedStage(KeeperStage.TAUGHT, portal);
                yield new Outcome(storedAfterViewing(KeeperStage.TAUGHT, next), true, Action.NONE, Optional.of(view(next)));
            }
            case TAUGHT -> hasMaterials && portal == Portal.NONE
                    ? new Outcome(KeeperStage.PORTAL_BUILT, true, Action.TAKE_MATERIALS_AND_BUILD,
                            Optional.of(view(KeeperStage.MATERIALS_DELIVERED)))
                    : new Outcome(KeeperStage.TAUGHT, true, Action.NONE, Optional.of(view(
                            portal == Portal.NONE ? KeeperStage.MATERIALS_PARTIAL : joinedStage(KeeperStage.TAUGHT, portal))));
            default -> new Outcome(stored, joined, Action.NONE, Optional.empty());
        });
    }

    // The stage a joined player sees once Lux is taught, from how far the shrine's portal is.
    private static KeeperStage joinedStage(KeeperStage stored, Portal portal) {
        return switch (portal) {
            case NONE -> KeeperStage.TAUGHT;
            case BUILT -> KeeperStage.PORTAL_BUILT;
            case OPEN -> stored == KeeperStage.PORTAL_ACTIVATED || stored == KeeperStage.RETURN
                    ? KeeperStage.RETURN
                    : KeeperStage.PORTAL_ACTIVATED;
        };
    }

    private static Outcome show(KeeperStage stage, boolean joined, Action action) {
        return new Outcome(stage, joined, action, Optional.of(view(stage)));
    }

    private static View view(KeeperStage stage) {
        return new View(stage, options(stage));
    }
}
