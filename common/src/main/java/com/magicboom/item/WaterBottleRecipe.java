package com.magicboom.item;

import com.magicboom.MagicBoom;
import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/**
 * A shapeless recipe whose bottle must hold water: a plain ingredient would eat any potion.
 */
public final class WaterBottleRecipe extends ShapelessRecipe {
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(MagicBoom.MOD_ID, Registries.RECIPE_SERIALIZER);

    private static final RegistrySupplier<RecipeSerializer<ShapelessRecipe>> SERIALIZER =
            SERIALIZERS.register("water_bottle", Serializer::new);

    private WaterBottleRecipe(ShapelessRecipe base) {
        super(base.getGroup(), base.category(), base.getResultItem(null), base.getIngredients());
    }

    public static void init() {
        SERIALIZERS.register();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        for (ItemStack stack : input.items()) {
            if (stack.is(Items.POTION)
                    && !stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
                return false;
            }
        }
        return super.matches(input, level);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    private static final class Serializer implements RecipeSerializer<ShapelessRecipe> {
        @Override
        public MapCodec<ShapelessRecipe> codec() {
            return RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(WaterBottleRecipe::new, recipe -> recipe);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ShapelessRecipe> streamCodec() {
            return RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(WaterBottleRecipe::new, recipe -> recipe);
        }
    }
}
