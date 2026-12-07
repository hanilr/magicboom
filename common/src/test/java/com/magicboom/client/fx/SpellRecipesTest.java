package com.magicboom.client.fx;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpellRecipesTest {
    @Test
    void everyBundledSpellHasItsOwnLook() throws URISyntaxException {
        File folder = new File(SpellRecipesTest.class.getResource("/data/magicboom/spells").toURI());
        List<String> missing = Arrays.stream(folder.list())
                .map(name -> name.replace(".json", ""))
                .filter(name -> !SpellRecipes.spells().contains(name))
                .sorted()
                .toList();
        assertEquals(List.of(), missing);
    }
}
