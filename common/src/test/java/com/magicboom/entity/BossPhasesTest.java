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
    void ignisAbilityRotation() {
        assertEquals(BossPhases.IgnisAbility.FIRE_NOVA, BossPhases.ignisAbilityFor(1, 0));
        assertEquals(BossPhases.IgnisAbility.FIRE_NOVA, BossPhases.ignisAbilityFor(1, 4));
        assertEquals(BossPhases.IgnisAbility.FIRE_NOVA, BossPhases.ignisAbilityFor(2, 0));
        assertEquals(BossPhases.IgnisAbility.FLAME_TRAIL, BossPhases.ignisAbilityFor(2, 1));
        assertEquals(BossPhases.IgnisAbility.FIRE_NOVA, BossPhases.ignisAbilityFor(2, 2));
        assertEquals(BossPhases.IgnisAbility.FIRE_NOVA, BossPhases.ignisAbilityFor(3, 0));
        assertEquals(BossPhases.IgnisAbility.FLAME_TRAIL, BossPhases.ignisAbilityFor(3, 1));
        assertEquals(BossPhases.IgnisAbility.METEOR_RAIN, BossPhases.ignisAbilityFor(3, 2));
        assertEquals(BossPhases.IgnisAbility.FIRE_NOVA, BossPhases.ignisAbilityFor(3, 3));
    }

    @Test
    void terraAbilityRotation() {
        assertEquals(BossPhases.TerraAbility.GROUND_SLAM, BossPhases.terraAbilityFor(1, 0));
        assertEquals(BossPhases.TerraAbility.GROUND_SLAM, BossPhases.terraAbilityFor(1, 3));
        assertEquals(BossPhases.TerraAbility.GROUND_SLAM, BossPhases.terraAbilityFor(2, 0));
        assertEquals(BossPhases.TerraAbility.ROCK_ARMOR, BossPhases.terraAbilityFor(2, 1));
        assertEquals(BossPhases.TerraAbility.ROOT_PRISON, BossPhases.terraAbilityFor(3, 2));
    }

    @Test
    void aerAbilityRotation() {
        assertEquals(BossPhases.AerAbility.TORNADO_PULL, BossPhases.aerAbilityFor(1, 5));
        assertEquals(BossPhases.AerAbility.TORNADO_PULL, BossPhases.aerAbilityFor(2, 0));
        assertEquals(BossPhases.AerAbility.LIGHTNING_DASH, BossPhases.aerAbilityFor(2, 1));
        assertEquals(BossPhases.AerAbility.WIND_WALL, BossPhases.aerAbilityFor(3, 2));
    }

    @Test
    void lumenAbilityRotation() {
        assertEquals(BossPhases.LumenAbility.LIGHT_SPEARS, BossPhases.lumenAbilityFor(1, 4));
        assertEquals(BossPhases.LumenAbility.HEALING_PULSE, BossPhases.lumenAbilityFor(2, 1));
        assertEquals(BossPhases.LumenAbility.BLINDING_FLASH, BossPhases.lumenAbilityFor(3, 2));
    }

    @Test
    void umbraAbilityRotation() {
        assertEquals(BossPhases.UmbraAbility.SHADOW_STEP, BossPhases.umbraAbilityFor(1, 4));
        assertEquals(BossPhases.UmbraAbility.FEAR_AURA, BossPhases.umbraAbilityFor(2, 1));
        assertEquals(BossPhases.UmbraAbility.LIFE_DRAIN, BossPhases.umbraAbilityFor(3, 2));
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
