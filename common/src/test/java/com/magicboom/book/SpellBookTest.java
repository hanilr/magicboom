package com.magicboom.book;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.magicboom.MagicBoom;
import com.magicboom.spell.SpellRegistry;
import com.magicboom.spell.SpellTestData;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellBookTest {
    // The example from docs/tech.md section 1.2.
    private static final String IRON_EXAMPLE = """
            {
              "id": "magicboom:iron_spell_book",
              "tier": 2,
              "power_range": [0.8, 1.0],
              "entries": [
                { "spell": "magicboom:bolt", "cast_level": "MAX" },
                { "spell": "magicboom:light", "cast_level": "LOWEST" },
                { "spell": "magicboom:force_push", "cast_level": "LOWEST" },
                { "spell": "magicboom:ward", "cast_level": "MAX" },
                { "spell": "magicboom:mend", "cast_level": "MAX" },
                { "spell": "magicboom:unlock", "cast_level": "LOWEST" }
              ]
            }
            """;

    @AfterEach
    void clearSpells() {
        SpellRegistry.INSTANCE.replaceAll(List.of());
    }

    private static DataResult<SpellBook> parse(String json) {
        return SpellBook.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    private static DataResult<SpellBook> parseIronWith(java.util.function.Consumer<JsonObject> change) {
        JsonObject json = JsonParser.parseString(IRON_EXAMPLE).getAsJsonObject();
        change.accept(json);
        return SpellBook.CODEC.parse(JsonOps.INSTANCE, json);
    }

    static SpellBook bundled(String tier) throws IOException {
        String resource = "/data/magicboom/spell_books/" + tier + "_spell_book.json";
        try (InputStream stream = SpellBookTest.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IOException("Missing bundled book " + resource);
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return SpellBook.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
            }
        }
    }

    @Test
    void ironExampleSurvivesARoundTrip() {
        SpellBook book = parse(IRON_EXAMPLE).getOrThrow();
        JsonElement json = SpellBook.CODEC.encodeStart(JsonOps.INSTANCE, book).getOrThrow();
        assertEquals(book, SpellBook.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        assertEquals(6, book.entries().size());
        assertEquals(new BookEntry(MagicBoom.id("light"), CastLevel.LOWEST), book.entries().get(1));
    }

    @Test
    void castLevelPicksAnEndOfThePowerRange() {
        SpellBook book = parse(IRON_EXAMPLE).getOrThrow();
        assertEquals(0.8, book.power(CastLevel.LOWEST));
        assertEquals(1.0, book.power(CastLevel.MAX));
    }

    @Test
    void invertedPowerRangeIsRejected() {
        assertInvalid(parseIronWith(json -> json.add("power_range", JsonParser.parseString("[1.0, 0.8]"))), "power_range");
    }

    @Test
    void nonPositivePowerIsRejected() {
        assertInvalid(parseIronWith(json -> json.add("power_range", JsonParser.parseString("[0.0, 0.8]"))), "power_range");
    }

    @Test
    void tierOutsideOneToFiveIsRejected() {
        assertInvalid(parseIronWith(json -> json.addProperty("tier", 6)), "tier");
    }

    @Test
    void duplicateSpellIsRejected() {
        assertInvalid(parseIronWith(json -> json.getAsJsonArray("entries")
                .add(JsonParser.parseString("{ \"spell\": \"magicboom:bolt\", \"cast_level\": \"LOWEST\" }"))), "bolt");
    }

    @Test
    void emptyBookIsRejected() {
        assertInvalid(parseIronWith(json -> json.add("entries", JsonParser.parseString("[]"))), "entries");
    }

    @Test
    void entriesWithoutALoadedSpellAreHidden() throws IOException {
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.spell("bolt", "Pessulus"), SpellTestData.spell("light", "Lux")));
        SpellBook coal = bundled("coal");
        assertEquals(List.of(MagicBoom.id("bolt"), MagicBoom.id("light")),
                coal.visibleEntries(SpellRegistry.INSTANCE).stream().map(BookEntry::spell).toList());
    }

    @Test
    void verbalOnlySpellIsHidden() {
        JsonObject verbalOnly = SpellTestData.baseJson("mend", "Emenda");
        verbalOnly.add("allowed_sources", JsonParser.parseString("[\"verbal\"]"));
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.parse(verbalOnly).getOrThrow()));
        assertTrue(parse(IRON_EXAMPLE).getOrThrow().visibleEntries(SpellRegistry.INSTANCE).isEmpty());
    }

    @Test
    void nonBookSpellOnlyHidesItsEntry() {
        // A datapack may take the book path away from a spell; the book must still load.
        JsonObject verbalOnly = SpellTestData.baseJson("mend", "Emenda");
        verbalOnly.add("allowed_sources", JsonParser.parseString("[\"verbal\"]"));
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.parse(verbalOnly).getOrThrow(), SpellTestData.spell("bolt", "Pessulus")));
        SpellBook iron = parse(IRON_EXAMPLE).getOrThrow();

        assertTrue(iron.invalidEntries(SpellRegistry.INSTANCE).isEmpty(), "only forbidden spells invalidate a book");
        assertEquals(List.of(MagicBoom.id("bolt")), iron.visibleEntries(SpellRegistry.INSTANCE).stream().map(BookEntry::spell).toList());
    }

    @Test
    void forbiddenSpellInvalidatesTheBook() {
        JsonObject forbidden = SpellTestData.baseJson("mend", "Emenda");
        forbidden.addProperty("forbidden", true);
        SpellRegistry.INSTANCE.replaceAll(List.of(SpellTestData.parse(forbidden).getOrThrow()));

        List<String> problems = parse(IRON_EXAMPLE).getOrThrow().invalidEntries(SpellRegistry.INSTANCE);

        assertEquals(1, problems.size());
        assertTrue(problems.get(0).contains("forbidden"), problems.get(0));
    }

    // docs/books.md section 1: first, middle, and last entries of every book.
    @ParameterizedTest
    @CsvSource({
            "coal, 1, 0.6, 1.0, 3, bolt, MAX, force_push, MAX",
            "iron, 2, 1.0, 1.25, 9, bolt, MAX, disarm, MAX",
            "gold, 3, 1.25, 1.6, 22, bolt, MAX, blind, MAX",
            "diamond, 4, 1.6, 2.0, 47, bolt, MAX, siphon, MAX",
            "netherite, 5, 2.0, 2.5, 61, bolt, MAX, spectral_wolf, MAX"
    })
    void bundledBooksMatchTheDocs(String tier, int number, double min, double max, int size,
                                  String first, CastLevel firstLevel, String last, CastLevel lastLevel) throws IOException {
        SpellBook book = bundled(tier);
        assertEquals(MagicBoom.id(tier + "_spell_book"), book.id());
        assertEquals(number, book.tier());
        assertEquals(min, book.minPower());
        assertEquals(max, book.maxPower());
        assertEquals(size, book.entries().size());
        assertEquals(new BookEntry(MagicBoom.id(first), firstLevel), book.entries().get(0));
        assertEquals(new BookEntry(MagicBoom.id(last), lastLevel), book.entries().get(size - 1));
    }

    @Test
    void utilityAndStapleSpellsKeepTheirLevelInEveryBook() throws IOException {
        for (String tier : List.of("coal", "iron", "gold", "diamond", "netherite")) {
            SpellBook book = bundled(tier);
            assertEquals(CastLevel.MAX, book.entry(MagicBoom.id("bolt")).orElseThrow().castLevel(), tier);
            assertEquals(CastLevel.LOWEST, book.entry(MagicBoom.id("light")).orElseThrow().castLevel(), tier);
        }
        assertEquals(CastLevel.LOWEST, bundled("netherite").entry(MagicBoom.id("blink")).orElseThrow().castLevel());
        assertEquals(CastLevel.MAX, bundled("gold").entry(MagicBoom.id("blink")).orElseThrow().castLevel());
    }

    private static void assertInvalid(DataResult<SpellBook> result, String expected) {
        assertTrue(result.result().isEmpty(), "expected the book to be rejected");
        String message = result.error().orElseThrow().message();
        assertTrue(message.contains(expected), message);
    }
}
