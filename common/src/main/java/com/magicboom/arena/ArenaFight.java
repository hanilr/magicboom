package com.magicboom.arena;

import java.util.Optional;

/**
 * One arena's fight, as pure state ({@code docs/combat.md}, {@code docs/world.md} section 11):
 * three waves of school creatures, the elite, then the boss. The arena service feeds it the game
 * time, whether any fighter is inside, and how many of the fight's creatures are alive; it answers
 * with the next state, what to spawn, and whether the fight failed or was cleared.
 *
 * <p>A stage's creatures spawn when its pause ends; when all of them are dead the next stage waits
 * {@link #PAUSE_TICKS}. The fight fails after {@link #EMPTY_FAIL_TICKS} ticks in a row with nobody
 * inside. After a clear the arena rests: it is idle again once it stands empty, and can start
 * while someone is still inside once {@link #REST_TICKS} have passed.
 *
 * @param stage     where the fight is
 * @param wave      the current wave, 1 to 3 (kept at 3 after the waves)
 * @param spawnAt   the game time the current stage's creatures spawn at; -1 once they have
 * @param emptyTicks ticks in a row with nobody inside
 * @param clearedAt the game time of the last clear (while resting)
 */
public record ArenaFight(Stage stage, int wave, long spawnAt, int emptyTicks, long clearedAt) {
    /** Ticks between a stage's last kill and the next stage's spawn (3 s). */
    public static final int PAUSE_TICKS = com.magicboom.config.Balance.i("ArenaFight.PAUSE_TICKS", 60);
    /** Ticks in a row with nobody inside after which a fight fails (10 s). */
    public static final int EMPTY_FAIL_TICKS = com.magicboom.config.Balance.i("ArenaFight.EMPTY_FAIL_TICKS", 200);
    /** How long a cleared arena stays locked while someone is still inside (10 min). */
    public static final int REST_TICKS = com.magicboom.config.Balance.i("ArenaFight.REST_TICKS", 12_000);
    /** The number of waves before the elite. */
    public static final int WAVES = 3;

    public static final ArenaFight IDLE = new ArenaFight(Stage.IDLE, 0, -1, 0, 0);

    public enum Stage { IDLE, WAVE, ELITE, BOSS, RESTING }

    public enum Kind { WAVE, ELITE, BOSS }

    public enum Event { NONE, FAILED, CLEARED }

    /** Creatures to spawn: a wave of {@code count}, the elite, or the boss (count 1). */
    public record Spawn(Kind kind, int count) {
    }

    /** One tick's answer. */
    public record Step(ArenaFight next, Optional<Spawn> spawn, Event event) {
    }

    /** The size of a wave: 3, 4, then 5. */
    public static int waveSize(int wave) {
        return 2 + wave;
    }

    /** Whether a fight is going on (waves, elite, or boss). */
    public boolean running() {
        return stage == Stage.WAVE || stage == Stage.ELITE || stage == Stage.BOSS;
    }

    /**
     * Whether the altar may start a fight: the arena is idle, or resting and either empty or rested
     * long enough.
     */
    public boolean canStart(long now, boolean anyoneInside) {
        return stage == Stage.IDLE || (stage == Stage.RESTING && (!anyoneInside || now - clearedAt >= REST_TICKS));
    }

    /** The fight's first wave, spawning right away. */
    public ArenaFight start(long now) {
        return new ArenaFight(Stage.WAVE, 1, now, 0, clearedAt);
    }

    /**
     * A tick while the arena is not loaded (nobody near): it counts as empty and nothing advances,
     * so a fight everybody left fails after {@link #EMPTY_FAIL_TICKS} ticks.
     */
    public Step absent() {
        if (!running()) {
            return new Step(this, Optional.empty(), Event.NONE);
        }
        if (emptyTicks + 1 >= EMPTY_FAIL_TICKS) {
            return new Step(new ArenaFight(Stage.IDLE, 0, -1, 0, clearedAt), Optional.empty(), Event.FAILED);
        }
        return new Step(new ArenaFight(stage, wave, spawnAt, emptyTicks + 1, clearedAt), Optional.empty(), Event.NONE);
    }

    public Step tick(long now, boolean anyoneInside, int creaturesLeft) {
        if (stage == Stage.RESTING && !anyoneInside) {
            // A rested arena that stands empty is ready again.
            return new Step(new ArenaFight(Stage.IDLE, 0, -1, 0, clearedAt), Optional.empty(), Event.NONE);
        }
        if (!running()) {
            return new Step(this, Optional.empty(), Event.NONE);
        }
        int empty = anyoneInside ? 0 : emptyTicks + 1;
        if (empty >= EMPTY_FAIL_TICKS) {
            return new Step(new ArenaFight(Stage.IDLE, 0, -1, 0, clearedAt), Optional.empty(), Event.FAILED);
        }
        if (spawnAt >= 0) {
            if (now < spawnAt) {
                return new Step(new ArenaFight(stage, wave, spawnAt, empty, clearedAt), Optional.empty(), Event.NONE);
            }
            Spawn spawn = switch (stage) {
                case WAVE -> new Spawn(Kind.WAVE, waveSize(wave));
                case ELITE -> new Spawn(Kind.ELITE, 1);
                default -> new Spawn(Kind.BOSS, 1);
            };
            return new Step(new ArenaFight(stage, wave, -1, empty, clearedAt), Optional.of(spawn), Event.NONE);
        }
        if (creaturesLeft > 0) {
            return new Step(new ArenaFight(stage, wave, -1, empty, clearedAt), Optional.empty(), Event.NONE);
        }
        long next = now + PAUSE_TICKS;
        return switch (stage) {
            case WAVE -> wave < WAVES
                    ? new Step(new ArenaFight(Stage.WAVE, wave + 1, next, empty, clearedAt), Optional.empty(), Event.NONE)
                    : new Step(new ArenaFight(Stage.ELITE, wave, next, empty, clearedAt), Optional.empty(), Event.NONE);
            case ELITE -> new Step(new ArenaFight(Stage.BOSS, wave, next, empty, clearedAt), Optional.empty(), Event.NONE);
            default -> new Step(new ArenaFight(Stage.RESTING, wave, -1, 0, now), Optional.empty(), Event.CLEARED);
        };
    }
}
