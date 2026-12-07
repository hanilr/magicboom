package com.magicboom.integration;

import com.magicboom.wand.WandColor;
import com.magicboom.wand.WandSize;
import com.magicboom.wand.WandTexture;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WandRecipesTest {
    @Test
    void everyPartTheViewerReadsIsBundled() {
        List<String> parts = new ArrayList<>();
        for (WandSize size : WandSize.values()) {
            parts.add("size_" + size.getSerializedName());
        }
        for (WandTexture texture : WandTexture.values()) {
            parts.add("texture_" + texture.getSerializedName());
        }
        for (WandColor color : WandColor.values()) {
            parts.add("color_" + color.getSerializedName());
        }
        assertEquals(List.of(), parts.stream()
                .filter(part -> getClass().getResource("/data/magicboom/wand_parts/" + part + ".json") == null).toList());
    }
}
