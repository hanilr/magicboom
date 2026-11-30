package com.magicboom.spell.cast;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.magicboom.MagicBoom;
import com.magicboom.config.ServerConfig;
import com.magicboom.data.PlayerData;
import com.magicboom.data.PlayerDataTestData;
import com.magicboom.mana.ManaPool;
import com.magicboom.spell.Spell;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellTestData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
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

    private static Optional<Spell> light() {
        return SpellRegistry.INSTANCE.get(MagicBoom.id("light"));
    }

    private static CastCheck.Outcome book(Optional<Spell> spell, PlayerData data, ManaPool mana, ServerConfig config, long now) {
        return CastCheck.book(spell, data, mana, config, now);
    }

    @Test
    void bookCastsUnlearnedSpells() {
        PlayerData nothingLearned = PlayerDataTestData.with(Set.of(), Map.of());
        CastCheck.Outcome outcome = book(light(), nothingLearned, FULL, CONFIG, 0);
        assertEquals(CastResult.SUCCESS, outcome.result());
        assertEquals(MagicBoom.id("light"), outcome.spell().orElseThrow().id());
    }

    @Test
    void bookRespectsDisabledSpells() {
        ServerConfig disabled = new ServerConfig(10.0, 1.0, 0.2, 45.0, List.of(MagicBoom.id("light")), 1.0);
        assertEquals(CastResult.DISABLED, book(light(), learnedLight(), FULL, disabled, 0).result());
    }

    @Test
    void bookRespectsCooldowns() {
        PlayerData data = PlayerDataTestData.with(Set.of(), Map.of(MagicBoom.id("light"), 1000L));
        CastCheck.Outcome outcome = book(light(), data, FULL, CONFIG, 979);
        assertEquals(CastResult.ON_COOLDOWN, outcome.result());
        assertEquals(2, outcome.cooldownSeconds());
    }

    @Test
    void bookNeedsMana() {
        assertEquals(CastResult.NO_MANA, book(light(), learnedLight(), new ManaPool(0.5, 10.0), CONFIG, 0).result());
    }

    @Test
    void missingSpellIsUnavailable() {
        assertEquals(CastResult.UNAVAILABLE, book(Optional.empty(), learnedLight(), FULL, CONFIG, 0).result());
    }

    @Test
    void verbalOnlySpellIsUnavailableFromABook() {
        JsonObject json = SpellTestData.baseJson("light", "Lux");
        json.add("allowed_sources", JsonParser.parseString("[\"verbal\"]"));
        Optional<Spell> verbalOnly = Optional.of(SpellTestData.parse(json).getOrThrow());
        assertEquals(CastResult.UNAVAILABLE, book(verbalOnly, learnedLight(), FULL, CONFIG, 0).result());
    }

    private static Optional<Spell> fireBolt() {
        JsonObject json = SpellTestData.baseJson("bolt_fire", "Unused");
        json.remove("display_name");
        json.addProperty("variant_of", "magicboom:bolt");
        com.google.gson.JsonArray sources = new com.google.gson.JsonArray();
        sources.add("wand");
        json.add("allowed_sources", sources);
        return Optional.of(SpellTestData.parse(json).getOrThrow());
    }

    @Test
    void wandRefusesAnUnlearnedVariant() {
        PlayerData nothing = PlayerDataTestData.with(Set.of(), Map.of());
        assertEquals(CastResult.NOT_LEARNED, CastCheck.wand(fireBolt(), nothing, FULL, CONFIG, 0).result());
    }

    @Test
    void wandCastsAVariantOnceItsParentIsLearned() {
        PlayerData bolt = PlayerDataTestData.with(Set.of(MagicBoom.id("bolt")), Map.of());
        assertEquals(CastResult.SUCCESS, CastCheck.wand(fireBolt(), bolt, FULL, CONFIG, 0).result());
    }

    @Test
    void wandNeedsTheWandSource() {
        JsonObject json = SpellTestData.baseJson("light", "Lux");
        com.google.gson.JsonArray sources = new com.google.gson.JsonArray();
        sources.add("verbal");
        json.add("allowed_sources", sources);
        Optional<Spell> verbalOnly = Optional.of(SpellTestData.parse(json).getOrThrow());
        assertEquals(CastResult.UNAVAILABLE, CastCheck.wand(verbalOnly, learnedLight(), FULL, CONFIG, 0).result());
        assertEquals(CastResult.UNAVAILABLE, CastCheck.wand(Optional.empty(), learnedLight(), FULL, CONFIG, 0).result());
    }

    @Test
    void wandRespectsSharedCooldownAndMana() {
        PlayerData cooling = PlayerDataTestData.with(Set.of(MagicBoom.id("bolt")), Map.of(MagicBoom.id("bolt"), 100L));
        assertEquals(CastResult.ON_COOLDOWN, CastCheck.wand(fireBolt(), cooling, FULL, CONFIG, 50).result());
        PlayerData bolt = PlayerDataTestData.with(Set.of(MagicBoom.id("bolt")), Map.of());
        assertEquals(CastResult.NO_MANA, CastCheck.wand(fireBolt(), bolt, new ManaPool(0.5, 10.0), CONFIG, 0).result());
    }

    @Test
    void variantUsesItsParentsCooldown() {
        JsonObject json = SpellTestData.baseJson("light_variant", "Luxa");
        json.addProperty("variant_of", "magicboom:light");
        Optional<Spell> variant = Optional.of(SpellTestData.parse(json).getOrThrow());
        PlayerData data = PlayerDataTestData.with(Set.of(), Map.of(MagicBoom.id("light"), 100L));
        assertEquals(CastResult.ON_COOLDOWN, book(variant, data, FULL, CONFIG, 50).result());
    }
}
