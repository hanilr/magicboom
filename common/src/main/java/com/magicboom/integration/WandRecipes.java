package com.magicboom.integration;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.magicboom.MagicBoom;
import com.magicboom.wand.WandColor;
import com.magicboom.wand.WandItem;
import com.magicboom.wand.WandSize;
import com.magicboom.wand.WandTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Every wand the crafting table can make, for recipe viewers.
 * shortcut: read from the mod's own wand part files, so a datapack that changes them is not shown;
 * sync the ingredients to the client if packs start doing that.
 */
public final class WandRecipes {
    public record Entry(ItemStack size, ItemStack texture, ItemStack color, ItemStack wand) {
    }

    private WandRecipes() {
    }

    public static List<Entry> all() {
        List<Entry> recipes = new ArrayList<>();
        for (WandSize size : WandSize.values()) {
            for (WandTexture texture : WandTexture.values()) {
                for (WandColor color : WandColor.values()) {
                    ResourceLocation wand = MagicBoom.id(WandItem.path(size, texture, color));
                    recipes.add(new Entry(ingredient("size_" + size.getSerializedName()),
                            ingredient("texture_" + texture.getSerializedName()),
                            ingredient("color_" + color.getSerializedName()),
                            new ItemStack(BuiltInRegistries.ITEM.get(wand))));
                }
            }
        }
        return recipes;
    }

    private static ItemStack ingredient(String part) {
        try (InputStream file = WandRecipes.class.getResourceAsStream("/data/magicboom/wand_parts/" + part + ".json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
            return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(json.get("ingredient").getAsString())));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
