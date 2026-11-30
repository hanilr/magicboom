package com.magicboom.spell;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Builds spell JSON for tests from a small valid base, so each test only states what it changes.
 */
public final class SpellTestData {
    private SpellTestData() {
    }

    /**
     * A minimal valid self-target spell that every casting path may cast.
     */
    public static JsonObject baseJson(String path, String incantation) {
        JsonObject json = JsonParser.parseString("""
                {
                  "effect": "magicboom:heal",
                  "school": "lumen",
                  "target": "self",
                  "mana_cost": 1,
                  "cooldown_ticks": 20,
                  "sound": "heal_cast",
                  "allowed_sources": ["verbal", "book", "wand"]
                }
                """).getAsJsonObject();
        json.addProperty("id", "magicboom:" + path);
        json.addProperty("display_name", incantation);
        return json;
    }

    public static DataResult<Spell> parse(JsonObject json) {
        return Spell.CODEC.parse(JsonOps.INSTANCE, json);
    }

    /**
     * Parses the base spell after applying one change to its JSON.
     */
    public static DataResult<Spell> parseWith(Consumer<JsonObject> change) {
        JsonObject json = baseJson("test", "Testum");
        change.accept(json);
        return parse(json);
    }

    public static Spell spell(String path, String incantation) {
        return parse(baseJson(path, incantation)).getOrThrow();
    }

    /**
     * Reads one of the spell files bundled in the mod jar.
     */
    public static JsonObject bundled(String path) throws IOException {
        String resource = "/data/magicboom/spells/" + path + ".json";
        try (InputStream stream = SpellTestData.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IOException("Missing bundled spell " + resource);
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }
}
