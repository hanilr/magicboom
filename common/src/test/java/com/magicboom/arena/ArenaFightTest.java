package com.magicboom.arena;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArenaFightTest {
    private static final ArenaFight.Spawn WAVE_1 = new ArenaFight.Spawn(ArenaFight.Kind.WAVE, 3);

    @Test
    void startsFirstWaveOfThree() {
        ArenaFight fight = ArenaFight.IDLE.start(100);
        ArenaFight.Step step = fight.tick(100, true, 0);
        assertEquals(Optional.of(WAVE_1), step.spawn());
        assertEquals(ArenaFight.Stage.WAVE, step.next().stage());
        assertEquals(1, step.next().wave());
    }

    @Test
    void nextWaveAfterPause() {
        ArenaFight fight = ArenaFight.IDLE.start(0).tick(0, true, 0).next();
        ArenaFight.Step creaturesAlive = fight.tick(10, true, 3);
        assertTrue(creaturesAlive.spawn().isEmpty());
        ArenaFight waiting = creaturesAlive.next().tick(20, true, 0).next();
        assertEquals(2, waiting.wave());
        assertTrue(waiting.tick(20 + ArenaFight.PAUSE_TICKS - 1, true, 0).spawn().isEmpty());
        assertEquals(Optional.of(new ArenaFight.Spawn(ArenaFight.Kind.WAVE, 4)),
                waiting.tick(20 + ArenaFight.PAUSE_TICKS, true, 0).spawn());
    }

    @Test
    void eliteAfterThirdWaveThenBoss() {
        ArenaFight fight = ArenaFight.IDLE.start(0);
        long now = 0;
        java.util.List<ArenaFight.Spawn> spawns = new java.util.ArrayList<>();
        for (int i = 0; i < 1000 && spawns.size() < 5; i++, now++) {
            ArenaFight.Step step = fight.tick(now, true, 0);
            step.spawn().ifPresent(spawns::add);
            fight = step.next();
        }
        assertEquals(java.util.List.of(WAVE_1, new ArenaFight.Spawn(ArenaFight.Kind.WAVE, 4),
                new ArenaFight.Spawn(ArenaFight.Kind.WAVE, 5), new ArenaFight.Spawn(ArenaFight.Kind.ELITE, 1),
                new ArenaFight.Spawn(ArenaFight.Kind.BOSS, 1)), spawns);
        assertEquals(ArenaFight.Stage.BOSS, fight.stage());
    }

    @Test
    void bossDeathClearsAndRests() {
        ArenaFight boss = new ArenaFight(ArenaFight.Stage.BOSS, 3, -1, 0, 0);
        ArenaFight.Step alive = boss.tick(500, true, 1);
        assertEquals(ArenaFight.Event.NONE, alive.event());
        ArenaFight.Step dead = boss.tick(500, true, 0);
        assertEquals(ArenaFight.Event.CLEARED, dead.event());
        assertEquals(ArenaFight.Stage.RESTING, dead.next().stage());
        assertEquals(500, dead.next().clearedAt());
    }

    @Test
    void failsWhenEmptyLongEnough() {
        ArenaFight fight = ArenaFight.IDLE.start(0).tick(0, true, 0).next();
        ArenaFight.Step step = null;
        for (int t = 1; t <= ArenaFight.EMPTY_FAIL_TICKS; t++) {
            step = fight.tick(t, false, 2);
            fight = step.next();
        }
        assertEquals(ArenaFight.Event.FAILED, step.event());
        assertEquals(ArenaFight.Stage.IDLE, fight.stage());
    }

    @Test
    void briefAbsenceDoesNotFail() {
        ArenaFight fight = ArenaFight.IDLE.start(0).tick(0, true, 0).next();
        for (int t = 1; t < ArenaFight.EMPTY_FAIL_TICKS; t++) {
            fight = fight.tick(t, false, 2).next();
        }
        fight = fight.tick(ArenaFight.EMPTY_FAIL_TICKS, true, 2).next();
        for (int t = 1; t < ArenaFight.EMPTY_FAIL_TICKS; t++) {
            ArenaFight.Step step = fight.tick(ArenaFight.EMPTY_FAIL_TICKS + t, false, 2);
            assertEquals(ArenaFight.Event.NONE, step.event());
            fight = step.next();
        }
        assertEquals(ArenaFight.Stage.WAVE, fight.stage());
    }

    @Test
    void restLocksUntilEmptyOrTenMinutes() {
        ArenaFight resting = new ArenaFight(ArenaFight.Stage.RESTING, 3, -1, 0, 1000);
        assertFalse(resting.canStart(1000 + ArenaFight.REST_TICKS - 1, true));
        assertTrue(resting.canStart(1001, false));
        assertTrue(resting.canStart(1000 + ArenaFight.REST_TICKS, true));
        assertTrue(ArenaFight.IDLE.canStart(0, true));
        assertFalse(ArenaFight.IDLE.start(0).canStart(5, true));
    }

    @Test
    void numbersMatchTheDesign() {
        assertEquals(60, ArenaFight.PAUSE_TICKS);
        assertEquals(200, ArenaFight.EMPTY_FAIL_TICKS);
        assertEquals(12000, ArenaFight.REST_TICKS);
        assertTrue(ArenaFight.IDLE.start(0).running());
        assertFalse(ArenaFight.IDLE.running());
    }

    @Test
    void restingTurnsIdleOnceTheArenaIsEmpty() {
        ArenaFight resting = new ArenaFight(ArenaFight.Stage.RESTING, 3, -1, 0, 1000);
        assertEquals(ArenaFight.Stage.RESTING, resting.tick(1001, true, 0).next().stage());
        assertEquals(ArenaFight.Stage.IDLE, resting.tick(1001, false, 0).next().stage());
    }

    @Test
    void absentTicksFailARunningFight() {
        ArenaFight fight = ArenaFight.IDLE.start(0).tick(0, true, 0).next();
        ArenaFight.Step step = null;
        for (int t = 1; t <= ArenaFight.EMPTY_FAIL_TICKS; t++) {
            step = fight.absent();
            fight = step.next();
            assertTrue(step.spawn().isEmpty());
        }
        assertEquals(ArenaFight.Event.FAILED, step.event());
        assertEquals(ArenaFight.Stage.IDLE, fight.stage());
        assertEquals(ArenaFight.Event.NONE, ArenaFight.IDLE.absent().event());
    }
}
