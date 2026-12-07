package com.magicboom.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.InputStreamReader;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GuideTextTest {
    @Test
    void everyChapterAndSpellHasItsText() throws URISyntaxException {
        JsonObject lang = JsonParser.parseReader(new InputStreamReader(
                GuideTextTest.class.getResourceAsStream("/assets/magicboom/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        List<String> keys = new ArrayList<>();
        for (String chapter : GuideScreen.CHAPTERS) {
            keys.add("guide.magicboom." + chapter + ".title");
            keys.add("guide.magicboom." + chapter + ".text");
        }
        for (String file : new File(GuideTextTest.class.getResource("/data/magicboom/spells").toURI()).list()) {
            keys.add("spell.magicboom." + file.replace(".json", "") + ".desc");
        }
        assertEquals(List.of(), keys.stream().filter(key -> !lang.has(key)).sorted().toList());
    }
}
