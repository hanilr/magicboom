package com.magicboom.spell;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellSoundsTest {
    // The palette from docs/systems.md section 4, copied verbatim.
    @ParameterizedTest
    @CsvSource({
            "arcane_cast, entity.evoker.cast_spell",
            "fire_cast, item.firecharge.use",
            "ice_cast, block.powder_snow.place",
            "lightning_cast, entity.lightning_bolt.impact",
            "dark_cast, entity.wither.shoot",
            "heal_cast, block.beacon.activate",
            "shield_cast, item.shield.block",
            "teleport_cast, entity.enderman.teleport",
            "summon_cast, entity.evoker.prepare_summon",
            "light_cast, block.amethyst_block.chime",
            "wind_cast, entity.breeze.shoot",
            "earth_cast, block.deepslate.break",
            "fail, block.note_block.bass",
            "mistype, entity.player.hurt"
    })
    void paletteMatchesTheDocs(String key, String vanillaSound) {
        assertEquals(Optional.of(ResourceLocation.withDefaultNamespace(vanillaSound)), SpellSounds.resolve(key));
    }

    @Test
    void paletteHasExactlyTheDocumentedKeys() {
        assertEquals(14, SpellSounds.keys().size());
    }

    @Test
    void unknownKeyResolvesToNothing() {
        assertTrue(SpellSounds.resolve("nope").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"bolt", "light", "mend", "ward", "blink"})
    void everyBundledSpellUsesAPaletteSound(String path) throws IOException {
        Spell spell = SpellTestData.parse(SpellTestData.bundled(path)).getOrThrow();
        assertTrue(SpellSounds.resolve(spell.sound()).isPresent(), spell.sound());
    }
}
