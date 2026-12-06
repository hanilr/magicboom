package com.magicboom.wand;

import com.magicboom.MagicBoom;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * The forbidden wand (M8, builder call; not one of the 112): it casts {@code soul_drain},
 * {@code curse} and {@code oblivion}, and each cast adds forbidden points like any forbidden spell.
 * Its three parts are built here, not read from the wand part files, and ride in {@link WandParts}
 * under the name {@code forbidden}, so they reach clients and the radial menu like the others.
 */
public class ForbiddenWandItem extends WandItem {
    public static final String NAME = "forbidden";
    private static final WandPart.IngredientRef NONE = new WandPart.IngredientRef(false, MagicBoom.id("none"));

    public ForbiddenWandItem(Properties properties) {
        super(properties, WandSize.LARGE, WandTexture.THICK, WandColor.BLACK);
    }

    @Override
    public String partName(WandPart.Kind kind) {
        return NAME;
    }

    /** The three parts, in slot order. */
    public static List<WandPart> parts() {
        return List.of(
                new WandPart(WandPart.Kind.SIZE, NAME, spell("soul_drain"), NONE, 1.2, 1.2),
                new WandPart(WandPart.Kind.TEXTURE, NAME, spell("curse"), NONE, 1.0, 1.0),
                new WandPart(WandPart.Kind.COLOR, NAME, spell("oblivion"), NONE, 1.0, 1.0));
    }

    private static ResourceLocation spell(String id) {
        return MagicBoom.id(id);
    }
}
