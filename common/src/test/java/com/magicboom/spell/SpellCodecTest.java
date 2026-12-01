package com.magicboom.spell;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellCodecTest {
    @ParameterizedTest
    @ValueSource(strings = {"bolt", "light", "mend", "ward", "blink"})
    void everyBundledSpellIsValid(String path) throws IOException {
        Spell spell = SpellTestData.parse(SpellTestData.bundled(path)).getOrThrow();
        assertEquals("magicboom:" + path, spell.id().toString());
    }

    @Test
    void boltMatchesTheDocumentedNumbers() throws IOException {
        Spell bolt = SpellTestData.parse(SpellTestData.bundled("bolt")).getOrThrow();
        assertEquals(SpellTarget.PROJECTILE, bolt.target());
        assertEquals(2, bolt.manaCost());
        assertEquals(4.0, bolt.damage());
        assertEquals(1.2, bolt.projectile().orElseThrow().speed());
        assertEquals(List.of(SpellSource.VERBAL, SpellSource.BOOK, SpellSource.WAND), bolt.allowedSources());
    }

    @Test
    void wandOnlyVariantMayUseNullDisplayName() {
        Spell spell = SpellTestData.parseWith(json -> {
            json.add("display_name", JsonNull.INSTANCE);
            JsonArray sources = new JsonArray();
            sources.add("wand");
            json.add("allowed_sources", sources);
        }).getOrThrow();
        assertTrue(spell.displayName().isEmpty());
        assertTrue(spell.castableFrom(SpellSource.WAND));
    }

    @Test
    void verbalSpellNeedsAnIncantation() {
        assertInvalid(json -> json.remove("display_name"), "display_name");
    }

    @Test
    void incantationMustBePlainLetters() {
        assertInvalid(json -> json.addProperty("display_name", "Lux 2"), "display_name");
    }

    @Test
    void negativeNumbersAreRejected() {
        assertInvalid(json -> json.addProperty("mana_cost", -1), "mana_cost");
        assertInvalid(json -> json.addProperty("cooldown_ticks", -5), "cooldown_ticks");
        assertInvalid(json -> json.addProperty("damage", -1.0), "damage");
    }

    @Test
    void spellNeedsACastingPath() {
        assertInvalid(json -> json.add("allowed_sources", new JsonArray()), "allowed_sources");
    }

    @Test
    void projectileBlockNeedsProjectileTarget() {
        assertInvalid(json -> json.add("projectile", new JsonObject()), "projectile");
    }

    @Test
    void statusEffectAmplifierIsBounded() {
        assertInvalid(json -> {
            JsonObject effect = new JsonObject();
            effect.addProperty("id", "minecraft:slowness");
            effect.addProperty("amplifier", 300);
            JsonArray effects = new JsonArray();
            effects.add(effect);
            json.add("status_effects", effects);
        }, "amplifier");
    }

    @Test
    void armorPierceDefaultsToNone() {
        assertEquals(0.0, SpellTestData.parseWith(json -> { }).getOrThrow().armorPierce());
    }

    @Test
    void armorPierceIsRead() {
        assertEquals(0.5, SpellTestData.parseWith(json -> json.addProperty("armor_pierce", 0.5)).getOrThrow().armorPierce());
    }

    @Test
    void armorPierceIsAShare() {
        assertInvalid(json -> json.addProperty("armor_pierce", 1.5), "armor_pierce");
        assertInvalid(json -> json.addProperty("armor_pierce", -0.1), "armor_pierce");
    }

    @Test
    void variantOfDefaultsToNone() {
        Spell spell = SpellTestData.parseWith(json -> { }).getOrThrow();
        assertTrue(spell.variantOf().isEmpty());
        assertEquals(spell.id(), spell.baseId());
    }

    @Test
    void variantSharesItsParentsId() {
        Spell spell = SpellTestData.parseWith(json -> json.addProperty("variant_of", "magicboom:bolt")).getOrThrow();
        assertEquals("magicboom:bolt", spell.baseId().toString());
    }

    @Test
    void variantCannotNameItself() {
        assertInvalid(json -> json.addProperty("variant_of", "magicboom:test"), "variant_of");
    }

    @Test
    void igniteTicksDefaultsToZero() throws IOException {
        Spell bolt = SpellTestData.parse(SpellTestData.bundled("bolt")).getOrThrow();
        assertEquals(0, bolt.projectile().orElseThrow().igniteTicks());
    }

    @Test
    void igniteTicksMustNotBeNegative() {
        assertInvalid(json -> {
            json.addProperty("target", "projectile");
            JsonObject flight = new JsonObject();
            flight.addProperty("ignite_ticks", -1);
            json.add("projectile", flight);
        }, "ignite_ticks");
    }

    @Test
    void amountDefaultsToZeroAndIsRead() {
        assertEquals(0.0, SpellTestData.parseWith(json -> { }).getOrThrow().amount());
        assertEquals(0.3, SpellTestData.parseWith(json -> json.addProperty("amount", 0.3)).getOrThrow().amount());
        assertInvalid(json -> json.addProperty("amount", -1.0), "amount");
    }

    @Test
    void volleyFieldsDefaultToOneStraightShot() throws IOException {
        ProjectileSpec flight = SpellTestData.parse(SpellTestData.bundled("bolt")).getOrThrow().projectile().orElseThrow();
        assertEquals(1, flight.count());
        assertEquals(0.0, flight.spread());
        assertEquals(0, flight.bounces());
    }

    @Test
    void volleyFieldsAreChecked() {
        assertInvalid(json -> withFlight(json, "count", 0), "count");
        assertInvalid(json -> withFlight(json, "spread", -1), "spread");
        assertInvalid(json -> withFlight(json, "bounces", -1), "bounces");
    }

    private static void withFlight(JsonObject json, String field, int value) {
        json.addProperty("target", "projectile");
        JsonObject flight = new JsonObject();
        flight.addProperty(field, value);
        json.add("projectile", flight);
    }

    @Test
    void everyProblemIsReportedAtOnce() {
        String message = SpellTestData.parseWith(json -> {
            json.addProperty("mana_cost", -1);
            json.addProperty("range", -2.0);
        }).error().orElseThrow().message();
        assertTrue(message.contains("mana_cost"), message);
        assertTrue(message.contains("range"), message);
    }

    private static void assertInvalid(Consumer<JsonObject> change, String expectedField) {
        DataResult<Spell> result = SpellTestData.parseWith(change);
        assertTrue(result.result().isEmpty(), "expected the spell to be rejected");
        String message = result.error().orElseThrow().message();
        assertTrue(message.contains(expectedField), message);
    }
}
