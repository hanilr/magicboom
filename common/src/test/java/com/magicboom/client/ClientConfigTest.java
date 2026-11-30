package com.magicboom.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientConfigTest {
    @Test
    void defaultIsBesideTheHotbar() {
        assertEquals(HudPosition.BESIDE_HOTBAR, ClientConfig.DEFAULTS.hudPosition());
    }

    @Test
    void defaultsSurviveEncodingAndDecoding() {
        JsonElement json = ClientConfig.CODEC.encodeStart(JsonOps.INSTANCE, ClientConfig.DEFAULTS).getOrThrow();
        assertTrue(json.getAsJsonObject().has("hud_position"));
        assertEquals("beside_hotbar", json.getAsJsonObject().get("hud_position").getAsString());
        assertEquals(ClientConfig.DEFAULTS, ClientConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void everyDocumentedPositionIsRead() {
        for (String name : new String[]{"top_left", "top_center", "bottom_left", "bottom_center", "above_hotbar", "beside_hotbar"}) {
            JsonElement json = JsonParser.parseString("{\"hud_position\": \"" + name + "\"}");
            assertEquals(name, ClientConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().hudPosition().getSerializedName());
        }
    }

    @Test
    void unknownPositionFallsBackToTheDefault() {
        JsonElement json = JsonParser.parseString("{\"hud_position\": \"middle\"}");
        assertEquals(ClientConfig.DEFAULTS, ClientConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void missingFieldFallsBackToTheDefault() {
        assertEquals(ClientConfig.DEFAULTS, ClientConfig.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
    }
}
