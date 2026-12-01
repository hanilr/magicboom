package com.magicboom.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BossPhasesTest {
    @Test
    void phaseThresholds() {
        assertEquals(1, BossPhases.phase(300F, 300F));
        assertEquals(1, BossPhases.phase(199F, 300F));
        assertEquals(2, BossPhases.phase(197F, 300F));
        assertEquals(2, BossPhases.phase(100F, 300F));
        assertEquals(3, BossPhases.phase(98F, 300F));
        assertEquals(3, BossPhases.phase(1F, 300F));
    }

    @Test
    void abilityRotation() {
        assertEquals(BossPhases.Ability.BARRAGE, BossPhases.abilityFor(1, 0));
        assertEquals(BossPhases.Ability.BARRAGE, BossPhases.abilityFor(1, 5));
        assertEquals(BossPhases.Ability.BARRAGE, BossPhases.abilityFor(2, 0));
        assertEquals(BossPhases.Ability.SWAP, BossPhases.abilityFor(2, 1));
        assertEquals(BossPhases.Ability.BARRAGE, BossPhases.abilityFor(2, 2));
        assertEquals(BossPhases.Ability.BARRAGE, BossPhases.abilityFor(3, 0));
        assertEquals(BossPhases.Ability.SWAP, BossPhases.abilityFor(3, 1));
        assertEquals(BossPhases.Ability.MIRROR, BossPhases.abilityFor(3, 2));
        assertEquals(BossPhases.Ability.BARRAGE, BossPhases.abilityFor(3, 3));
    }

    @Test
    void intervals() {
        assertEquals(160, BossPhases.abilityInterval(1));
        assertEquals(160, BossPhases.abilityInterval(2));
        assertEquals(100, BossPhases.abilityInterval(3));
        assertEquals(40, BossPhases.boltInterval(1));
        assertEquals(40, BossPhases.boltInterval(2));
        assertEquals(30, BossPhases.boltInterval(3));
    }
}
