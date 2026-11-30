package com.magicboom.wand;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WandPartTest {
    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    private static DataResult<WandPart> parse(JsonObject json) {
        return WandPart.CODEC.parse(JsonOps.INSTANCE, json);
    }

    private static JsonObject texture() {
        return json("""
                {"kind": "texture", "name": "thin", "spell": "magicboom:light", "ingredient": "minecraft:flint"}
                """);
    }

    @Test
    void multipliersDefaultToOne() {
        WandPart part = parse(texture()).getOrThrow();
        assertEquals(WandPart.Kind.TEXTURE, part.kind());
        assertEquals("texture_thin", part.key());
        assertEquals(1.0, part.power());
        assertEquals(1.0, part.cooldownMultiplier());
        assertEquals("minecraft:flint", part.ingredient().id().toString());
        assertTrue(!part.ingredient().tag());
    }

    @Test
    void tagIngredientIsRead() {
        JsonObject json = texture();
        json.addProperty("ingredient", "#minecraft:planks");
        WandPart.IngredientRef ingredient = parse(json).getOrThrow().ingredient();
        assertTrue(ingredient.tag());
        assertEquals("minecraft:planks", ingredient.id().toString());
    }

    @Test
    void powerMustBePositive() {
        JsonObject json = texture();
        json.addProperty("power", 0.0);
        assertTrue(parse(json).error().orElseThrow().message().contains("power"));
    }

    @Test
    void cooldownMultiplierMustBePositive() {
        JsonObject json = texture();
        json.addProperty("cooldown_multiplier", -1.0);
        assertTrue(parse(json).error().orElseThrow().message().contains("cooldown_multiplier"));
    }

    @Test
    void nameMustBelongToItsKind() {
        JsonObject json = texture();
        json.addProperty("name", "large");
        assertTrue(parse(json).error().orElseThrow().message().contains("name"));
    }

    @Test
    void bundledLargeSizeMatchesTheDesign() throws IOException {
        WandPart large = parse(bundled("size_large")).getOrThrow();
        assertEquals("magicboom:thunder", large.spell().toString());
        assertEquals(1.4, large.power());
        assertEquals(1.8, large.cooldownMultiplier());
        assertEquals("minecraft:stripped_oak_log", large.ingredient().id().toString());
    }

    @Test
    void everyAttributeHasABundledPart() throws IOException {
        for (WandSize size : WandSize.values()) {
            assertEquals(WandPart.Kind.SIZE, parse(bundled("size_" + size.getSerializedName())).getOrThrow().kind());
        }
        for (WandTexture texture : WandTexture.values()) {
            assertEquals(WandPart.Kind.TEXTURE, parse(bundled("texture_" + texture.getSerializedName())).getOrThrow().kind());
        }
        for (WandColor color : WandColor.values()) {
            WandPart part = parse(bundled("color_" + color.getSerializedName())).getOrThrow();
            assertTrue(part.spell().getPath().startsWith("bolt_"), part.spell().toString());
        }
    }

    static JsonObject bundled(String path) throws IOException {
        String resource = "/data/magicboom/wand_parts/" + path + ".json";
        try (InputStream stream = WandPartTest.class.getResourceAsStream(resource)) {
            if (stream == null) {
                throw new IOException("Missing bundled wand part " + resource);
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }
}
