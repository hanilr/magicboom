package com.magicboom.spell.cast;

import com.magicboom.MagicBoom;
import com.magicboom.config.ServerConfig;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataTestData;
import com.magicboom.mana.ManaPool;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellTestData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CastCheckTest {
    private static final ServerConfig CONFIG = ServerConfig.DEFAULTS;
    private static final ManaPool FULL = ManaPool.full(10.0);

    @BeforeEach
    void loadSpells() {
        // The base test spell costs 1 mana and may be cast verbally.
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.spell("light", "Lux")));
    }

    @AfterEach
    void clearSpells() {
        SpellRegistry.INSTANCE.replaceAll(List.of());
    }

    private static PlayerData learnedLight() {
        return PlayerDataTestData.with(Set.of(MagicBoom.id("light")), Map.of());
    }

    private static CastCheck.Outcome check(String typed, PlayerData data, ManaPool mana, ServerConfig config, long now) {
        return CastCheck.verbal(typed, SpellRegistry.INSTANCE, data, mana, config, now);
    }

    @Test
    void lettersOnlyOtherwiseInvalid() {
        assertEquals(CastResult.INVALID_INPUT, check("Lux!", learnedLight(), FULL, CONFIG, 0).result());
        assertEquals(CastResult.INVALID_INPUT, check("", learnedLight(), FULL, CONFIG, 0).result());
    }

    @Test
    void unknownWordIsAMistype() {
        CastCheck.Outcome outcome = check("Nox", learnedLight(), FULL, CONFIG, 0);
        assertEquals(CastResult.MISTYPE, outcome.result());
        assertTrue(outcome.spell().isEmpty());
    }

    @Test
    void disabledBeatsNotLearned() {
        ServerConfig disabled = new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(MagicBoom.id("light")), 1.0);
        PlayerData nothingLearned = PlayerDataTestData.with(Set.of(), Map.of());
        assertEquals(CastResult.DISABLED, check("Lux", nothingLearned, FULL, disabled, 0).result());
    }

    @Test
    void notLearned() {
        PlayerData nothingLearned = PlayerDataTestData.with(Set.of(), Map.of());
        CastCheck.Outcome outcome = check("lux", nothingLearned, FULL, CONFIG, 0);
        assertEquals(CastResult.NOT_LEARNED, outcome.result());
        assertEquals(MagicBoom.id("light"), outcome.spell().orElseThrow().id());
    }

    @Test
    void onCooldownReportsSecondsRoundedUp() {
        PlayerData data = PlayerDataTestData.with(Set.of(MagicBoom.id("light")), Map.of(MagicBoom.id("light"), 1000L));
        CastCheck.Outcome outcome = check("Lux", data, FULL, CONFIG, 979);
        assertEquals(CastResult.ON_COOLDOWN, outcome.result());
        assertEquals(2, outcome.cooldownSeconds());
    }

    @Test
    void cooldownEndingThisTickIsReady() {
        PlayerData data = PlayerDataTestData.with(Set.of(MagicBoom.id("light")), Map.of(MagicBoom.id("light"), 1000L));
        assertEquals(CastResult.SUCCESS, check("Lux", data, FULL, CONFIG, 1000).result());
    }

    @Test
    void notEnoughMana() {
        assertEquals(CastResult.NO_MANA, check("Lux", learnedLight(), new ManaPool(0.5, 10.0), CONFIG, 0).result());
    }

    @Test
    void success() {
        CastCheck.Outcome outcome = check("  LUX ", learnedLight(), FULL, CONFIG, 0);
        assertEquals(CastResult.SUCCESS, outcome.result());
        assertEquals(MagicBoom.id("light"), outcome.spell().orElseThrow().id());
    }

    @Test
    void learnedSpellRemovedByReloadIsAMistype() {
        PlayerData data = PlayerDataTestData.with(Set.of(MagicBoom.id("gone")), Map.of());
        assertEquals(CastResult.MISTYPE, check("Abiit", data, FULL, CONFIG, 0).result());
    }

    @Test
    void secondsRemaining() {
        assertEquals(0, CastCheck.secondsRemaining(1000, 1000));
        assertEquals(0, CastCheck.secondsRemaining(1000, 1200));
        assertEquals(1, CastCheck.secondsRemaining(1000, 999));
        assertEquals(1, CastCheck.secondsRemaining(1000, 980));
        assertEquals(2, CastCheck.secondsRemaining(1000, 979));
    }

    @Test
    void resultsHaveLowercaseLangKeys() {
        assertEquals("message.magicboom.cast.no_mana", CastResult.NO_MANA.translationKey());
    }
}
