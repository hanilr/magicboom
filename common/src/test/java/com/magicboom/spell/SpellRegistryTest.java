package com.magicboom.spell;

import com.magicboom.MagicBoom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellRegistryTest {
    @AfterEach
    void clearRegistry() {
        // The registry is a process-wide singleton, so every test leaves it empty for the next one.
        SpellRegistry.INSTANCE.replaceAll(List.of());
    }

    @Test
    void normalizationIgnoresCaseAndSurroundingSpace() {
        assertEquals(Optional.of("pessulus"), SpellRegistry.normalizeIncantation("  PeSsUlUs "));
    }

    @Test
    void onlyLatinLettersAreAccepted() {
        assertTrue(SpellRegistry.normalizeIncantation("Lux2").isEmpty());
        assertTrue(SpellRegistry.normalizeIncantation("Lux Lux").isEmpty());
        assertTrue(SpellRegistry.normalizeIncantation("Lüx").isEmpty());
        assertTrue(SpellRegistry.normalizeIncantation("").isEmpty());
    }

    @Test
    void lookupByIncantationIsCaseInsensitive() {
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.spell("light", "Lux")));
        assertEquals(MagicBoom.id("light"), SpellRegistry.INSTANCE.byIncantation("lUX").orElseThrow().id());
    }

    @Test
    void unknownIncantationFindsNothing() {
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.spell("light", "Lux")));
        assertTrue(SpellRegistry.INSTANCE.byIncantation("Nox").isEmpty());
        assertTrue(SpellRegistry.INSTANCE.byIncantation("Lux!").isEmpty());
    }

    @Test
    void lookupById() {
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.spell("mend", "Emenda")));
        assertTrue(SpellRegistry.INSTANCE.get(MagicBoom.id("mend")).isPresent());
        assertTrue(SpellRegistry.INSTANCE.get(MagicBoom.id("ward")).isEmpty());
    }

    @Test
    void firstSpellKeepsADuplicatedIncantation() {
        SpellRegistry.INSTANCE.replaceAll(List.of(
                SpellTestData.spell("first", "Idem"),
                SpellTestData.spell("second", "IDEM")));
        assertEquals(MagicBoom.id("first"), SpellRegistry.INSTANCE.byIncantation("idem").orElseThrow().id());
        assertEquals(2, SpellRegistry.INSTANCE.all().size());
    }

    @Test
    void reloadReplacesEverything() {
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.spell("light", "Lux")));
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.spell("mend", "Emenda")));
        assertTrue(SpellRegistry.INSTANCE.byIncantation("lux").isEmpty());
        assertTrue(SpellRegistry.INSTANCE.byIncantation("emenda").isPresent());
    }
}
