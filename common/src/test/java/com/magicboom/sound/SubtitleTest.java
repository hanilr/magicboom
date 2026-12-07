package com.magicboom.sound;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Every mod sound has a subtitle, and every subtitle has its text. */
class SubtitleTest {
    private static JsonObject read(String path) throws IOException {
        try (var reader = new InputStreamReader(SubtitleTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void everySoundHasATranslatedSubtitle() throws IOException {
        JsonObject lang = read("/assets/magicboom/lang/en_us.json");
        List<String> missing = new ArrayList<>();
        read("/assets/magicboom/sounds.json").asMap().forEach((id, sound) -> {
            var key = sound.getAsJsonObject().get("subtitle");
            if (key == null || !lang.has(key.getAsString())) {
                missing.add(id);
            }
        });
        assertEquals(List.of(), missing);
    }
}
